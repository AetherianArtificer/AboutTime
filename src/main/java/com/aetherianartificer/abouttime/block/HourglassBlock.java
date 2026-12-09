package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.compat.mess.BitOfAMessBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
//? if >=1.21 {
import net.minecraft.core.registries.Registries;
import net.minecraft.world.ItemInteractionResult;
//?}

public class HourglassBlock extends Block implements EntityBlock {
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 14.0, 12.0);

    public HourglassBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(RUNNING, false)
                .setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RUNNING, POWERED);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HourglassBlockEntity be) {
            return be.comparatorSignal();
        }
        return 0;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof HourglassBlockEntity be) {
            be.onNeighborSignal(level, pos, state, level.hasNeighborSignal(pos));
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                            @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof HourglassBlockEntity be) {
            be.setStyle(HourglassStyle.getStyle(stack));
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof HourglassBlockEntity hbe && !hbe.style().isDefault()) {
            for (ItemStack drop : drops) {
                if (drop.is(AboutTimeRegistry.HOURGLASS_ITEM.get())) {
                    HourglassStyle.withStyle(drop, hbe.style());
                }
            }
        }
        return drops;
    }

    //? if >=1.21 {
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof HourglassBlockEntity be) {
            return HourglassStyle.makeStack(be.style());
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel sl && !hasSilkTouch(sl, player.getMainHandItem())) {
            spillIfLoaded(sl, pos, state);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    //?} else {
    /*@Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof HourglassBlockEntity be) {
            return HourglassStyle.makeStack(be.style());
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel sl && !hasSilkTouch(sl, player.getMainHandItem())) {
            spillIfLoaded(sl, pos, state);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
    *///?}

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel sl) {
            spillIfLoaded(sl, pos, defaultBlockState());
        }
        super.wasExploded(level, pos, explosion);
    }

    private static void spillIfLoaded(ServerLevel level, BlockPos pos, BlockState state) {
        if (!BitOfAMessBridge.isLoaded()) return;
        HourglassStyle style = (level.getBlockEntity(pos) instanceof HourglassBlockEntity be)
                ? be.style()
                : HourglassStyle.DEFAULT;
        BitOfAMessBridge.spillBrokenHourglass(level, pos, state, style.sand());
    }

    private static boolean hasSilkTouch(ServerLevel level, ItemStack tool) {
        if (tool.isEmpty()) return false;
        //? if >=1.21 {
        var lookup = level.registryAccess().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) return false;
        var holder = lookup.get().get(Enchantments.SILK_TOUCH);
        return holder.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(holder.get(), tool) > 0;
        //?} else {
        /*return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0;
        *///?}
    }

    private static boolean isRedstoneModeToggleItem(ItemStack held) {
        return held.is(Items.REDSTONE) || held.is(Items.REDSTONE_TORCH);
    }

    //? if >=1.21 {
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (isRedstoneModeToggleItem(stack)) {
            toggleMode(state, level, pos, player);
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        return interact(state, level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (isRedstoneModeToggleItem(player.getItemInHand(hand))) {
            toggleMode(state, level, pos, player);
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return interact(state, level, pos, player);
    }
    *///?}

    private void toggleMode(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return;
        if (!(level.getBlockEntity(pos) instanceof HourglassBlockEntity be)) return;
        HourglassBlockEntity.RedstoneMode next = be.toggleRedstoneMode(level, pos, state);
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.4F,
                next == HourglassBlockEntity.RedstoneMode.COUNTER ? 0.7F : 0.55F);
        player.displayClientMessage(Component.translatable("block.abouttime.hourglass.mode_switched",
                next.displayName()), true);
    }

    private InteractionResult interact(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof HourglassBlockEntity be)) return InteractionResult.PASS;

        if (player.isShiftKeyDown()) {
            be.flip(level, pos, state);
            level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.25F);
            player.displayClientMessage(Component.translatable("block.abouttime.hourglass.started",
                    be.presetLabel()), true);
            if (player instanceof ServerPlayer sp) {
                AboutTimeAdvancements.onHourglassFlipped(sp);
            }
        } else {
            be.cyclePreset(level, pos, state);
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.35F, 1.1F);
            player.displayClientMessage(Component.translatable("block.abouttime.hourglass.preset",
                    be.presetLabel()), true);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HourglassBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (type != AboutTimeRegistry.HOURGLASS_BE.get()) return null;
        if (level.isClientSide()) {
            return (lvl, pos, st, be) -> HourglassBlockEntity.clientTick(lvl, pos, st, (HourglassBlockEntity) be);
        }
        return (lvl, pos, st, be) -> HourglassBlockEntity.serverTick(lvl, pos, st, (HourglassBlockEntity) be);
    }
}
