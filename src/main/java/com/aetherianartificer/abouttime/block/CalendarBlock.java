package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.CalendarSyncService;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.compat.mess.BitOfAMessBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
//? if >=1.21 {
import net.minecraft.world.ItemInteractionResult;
//?}

public class CalendarBlock extends Block implements SimpleWaterloggedBlock, EntityBlock {
    public static final EnumProperty<AttachFace> ATTACH_FACE = BlockStateProperties.ATTACH_FACE;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape SHAPE_FLOOR = Block.box(0.5, 0.0, 0.5, 15.5, 1.0, 15.5);
    private static final VoxelShape SHAPE_CEILING = Block.box(0.5, 15.0, 0.5, 15.5, 16.0, 15.5);
    private static final VoxelShape SHAPE_WALL_NORTH = Block.box(0.5, 0.5, 15.0, 15.5, 15.5, 16.0);
    private static final VoxelShape SHAPE_WALL_SOUTH = Block.box(0.5, 0.5, 0.0, 15.5, 15.5, 1.0);
    private static final VoxelShape SHAPE_WALL_WEST = Block.box(15.0, 0.5, 0.5, 16.0, 15.5, 15.5);
    private static final VoxelShape SHAPE_WALL_EAST = Block.box(0.0, 0.5, 0.5, 1.0, 15.5, 15.5);

    public CalendarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(ATTACH_FACE, AttachFace.WALL)
                .setValue(FACING, Direction.NORTH)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ATTACH_FACE, FACING, WATERLOGGED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        AttachFace face = state.getValue(ATTACH_FACE);
        if (face == AttachFace.FLOOR) return SHAPE_FLOOR;
        if (face == AttachFace.CEILING) return SHAPE_CEILING;
        return switch (state.getValue(FACING)) {
            case NORTH -> SHAPE_WALL_NORTH;
            case SOUTH -> SHAPE_WALL_SOUTH;
            case WEST -> SHAPE_WALL_WEST;
            case EAST -> SHAPE_WALL_EAST;
            default -> Shapes.empty();
        };
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        if (level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe) {
            return CalendarFrames.soundType(cbe.frameBlock());
        }
        return super.getSoundType(state, level, pos, entity);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        AttachFace face = switch (clicked) {
            case UP -> AttachFace.FLOOR;
            case DOWN -> AttachFace.CEILING;
            default -> AttachFace.WALL;
        };
        Direction facing = (face == AttachFace.WALL)
                ? clicked
                : ctx.getHorizontalDirection().getOpposite();
        FluidState fluid = ctx.getLevel().getFluidState(ctx.getClickedPos());
        return defaultBlockState()
                .setValue(ATTACH_FACE, face)
                .setValue(FACING, facing)
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        AttachFace face = state.getValue(ATTACH_FACE);
        Direction supportSide = switch (face) {
            case FLOOR -> Direction.DOWN;
            case CEILING -> Direction.UP;
            default -> state.getValue(FACING).getOpposite();
        };
        BlockPos supportPos = pos.relative(supportSide);
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, supportSide.getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (!canSurvive(state, level, pos)) {
            return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return monthSignal(level.getServer());
    }

    static int monthSignal(@Nullable MinecraftServer server) {
        if (server == null) return 0;
        CalendarDate today = AboutTimeCalendar.today(server);
        if (today == CalendarDate.UNKNOWN) return 0;
        return Math.max(1, Math.min(15, today.monthIndex()));
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof CalendarBlockEntity cbe && !cbe.style().isDefault()) {
            for (ItemStack drop : drops) {
                if (drop.is(AboutTimeRegistry.CALENDAR_ITEM.get())) {
                    CalendarFrames.withStyle(drop, cbe.style());
                }
            }
        }
        return drops;
    }

    //? if >=1.21 {
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe) {
            return CalendarFrames.makeCalendarStack(cbe.style());
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }
    //?} else {
    /*@Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe) {
            return CalendarFrames.makeCalendarStack(cbe.style());
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }
    *///?}

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CalendarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide() || type != AboutTimeRegistry.CALENDAR_BE.get()) return null;
        return (lvl, pos, st, be) -> CalendarBlockEntity.serverTick(lvl, pos, st, (CalendarBlockEntity) be);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe) {
            cbe.setStyle(CalendarFrames.getStyle(stack));
        }
        if (!level.isClientSide() && placer instanceof ServerPlayer sp) {
            AboutTimeAdvancements.onCalendarPlaced(sp, state);
        }
    }

    private boolean tryWipeDust(Level level, BlockPos pos, Player player, ItemStack held) {
        if (held.isEmpty() || !BitOfAMessBridge.isCleaningTool(held)) return false;
        if (!(level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe)) return false;
        if (cbe.dust() <= 0.02f) return false;

        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            float cleared = cbe.dust();
            cbe.setDust(0f);
            BitOfAMessBridge.puffCalendarDust(sl, pos, cleared);
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.65F, 1.25F);
            player.displayClientMessage(Component.translatable("abouttime.calendar.dusted_clean"), true);
        }
        return true;
    }

    // Minecraft skips a block's own click while a sneaking player holds an item.
    //? if neoforge {
    public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (restyles(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack())) {
            event.setUseBlock(net.neoforged.neoforge.common.util.TriState.TRUE);
        }
    }
    //?} else if forge {
    /*public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (restyles(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack())) {
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
        }
    }
    *///?}

    private static boolean restyles(Level level, BlockPos pos, Player player, ItemStack held) {
        return player.isShiftKeyDown() && !held.isEmpty()
                && level.getBlockState(pos).getBlock() instanceof CalendarBlock
                && level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe
                && CalendarFrames.applyMaterial(cbe.style(), held, true).isPresent();
    }

    private boolean tryCustomizeInWorld(Level level, BlockPos pos, Player player, ItemStack held) {
        if (!player.isShiftKeyDown() || held.isEmpty()) return false;
        if (!(level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe)) return false;

        Optional<CalendarFrames.StyleChange> result = CalendarFrames.applyMaterial(cbe.style(), held, true);
        if (result.isEmpty()) return false;

        if (!level.isClientSide()) {
            CalendarFrames.StyleChange change = result.get();
            cbe.setStyle(change.style());
            level.playSound(null, pos, change.sound(), SoundSource.BLOCKS, 0.85F, 1.0F);
            if (change.consumeItem() && !player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.displayClientMessage(change.feedback(), true);
        }
        return true;
    }

    private void openScreen(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) {
            CalendarStyle style = (level.getBlockEntity(pos) instanceof CalendarBlockEntity cbe)
                    ? cbe.style()
                    : CalendarStyle.DEFAULT;
            com.aetherianartificer.abouttime.client.gui.calendar.CalendarScreenOpener.open(style);
        } else if (player instanceof ServerPlayer sp) {
            CalendarSyncService.showMarkers(sp, sp.serverLevel(), pos);
            AboutTimeAdvancements.onCalendarOpened(sp);
        }
    }

    //? if >=1.21 {
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (tryWipeDust(level, pos, player, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (tryCustomizeInWorld(level, pos, player, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        openScreen(level, pos, player);
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (tryWipeDust(level, pos, player, held)) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (tryCustomizeInWorld(level, pos, player, held)) {
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        openScreen(level, pos, player);
        return InteractionResult.SUCCESS;
    }
    *///?}
}
