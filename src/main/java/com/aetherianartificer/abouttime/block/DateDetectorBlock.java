package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.advancement.AboutTimeAdvancements;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarSticker;
import com.aetherianartificer.abouttime.calendar.CalendarStickerSavedData;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.events.CalendarMarkers;
import com.aetherianartificer.abouttime.time.LunarEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class DateDetectorBlock extends Block implements EntityBlock {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0);

    public enum Mode implements StringRepresentable {
        HOLIDAY, MONTH, SEASON, WEEKDAY, TIME_OF_DAY, MOON_PHASE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Mode next() {
            Mode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Component displayName() {
            return Component.translatable("block.abouttime.date_detector.mode." + getSerializedName());
        }
    }

    public DateDetectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(POWER, 0)
                .setValue(MODE, Mode.HOLIDAY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER, MODE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            int power = computeSignal(level.getServer(), state.getValue(MODE));
            if (power != state.getValue(POWER)) {
                level.setBlock(pos, state.setValue(POWER, power), 3);
            }
        }
    }

    //? if >=1.21 {
    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                            Player player, BlockHitResult hit) {
        return cycleMode(state, level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return cycleMode(state, level, pos, player);
    }
    *///?}

    private InteractionResult cycleMode(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Mode next = state.getValue(MODE).next();
        int power = computeSignal(level.getServer(), next);
        level.setBlock(pos, state.setValue(MODE, next).setValue(POWER, power), 3);
        level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.35F, 0.55F + next.ordinal() * 0.1F);
        player.displayClientMessage(Component.translatable("block.abouttime.date_detector.switched",
                next.displayName(), power), true);
        if (player instanceof ServerPlayer sp) {
            AboutTimeAdvancements.onDateDetectorUsed(sp);
        }
        return InteractionResult.CONSUME;
    }

    private static final int MODE_COUNT = Mode.values().length;
    private static @Nullable MinecraftServer cachedServer;
    private static long cachedTick = Long.MIN_VALUE;
    private static long cachedDayTime = Long.MIN_VALUE;
    private static final int[] cachedSignals = new int[MODE_COUNT];

    public static void invalidateCache() {
        cachedServer = null;
        cachedTick = Long.MIN_VALUE;
        cachedDayTime = Long.MIN_VALUE;
    }

    public static int computeSignal(@Nullable MinecraftServer server, Mode mode) {
        if (server == null || mode == null) return 0;
        var overworld = server.overworld();
        if (overworld == null) return 0;

        long tick = overworld.getGameTime();
        long dayTime = overworld.getDayTime();
        if (cachedServer != server || cachedTick != tick || cachedDayTime != dayTime) {
            cachedServer = server;
            cachedTick = tick;
            cachedDayTime = dayTime;
            java.util.Arrays.fill(cachedSignals, -1);
        }

        int ord = mode.ordinal();
        int cached = cachedSignals[ord];
        if (cached >= 0) return cached;

        CalendarDate today = AboutTimeCalendar.today(server);
        int result;
        if (today == CalendarDate.UNKNOWN) {
            result = 0;
        } else {
            result = switch (mode) {
                case HOLIDAY -> isSpecialDay(server, today) ? 15 : 0;
                case MONTH -> clampPower(today.monthIndex());
                case SEASON -> seasonPower(today.season());
                case WEEKDAY -> clampPower(today.dayOfWeek() + 1);
                case TIME_OF_DAY -> timeOfDayPower(server);
                case MOON_PHASE -> LunarEvents.redstonePower(overworld);
            };
        }
        cachedSignals[ord] = result;
        return result;
    }

    private static int timeOfDayPower(MinecraftServer server) {
        var overworld = server.overworld();
        if (overworld == null) return 0;
        long tod = Math.floorMod(overworld.getDayTime(), 24000L);
        return clampPower((int) ((tod * 16L) / 24000L));
    }

    private static boolean isSpecialDay(MinecraftServer server, CalendarDate today) {
        // Fast path: check public stickers and active lunar events before invoking full monthly marker providers.
        for (CalendarSticker sticker : CalendarStickerSavedData.get(server).all()) {
            if (sticker.isPublic()
                    && sticker.year() == today.year()
                    && sticker.monthIndex() == today.monthIndex()
                    && sticker.dayOfMonth() == today.dayOfMonth()) {
                return true;
            }
        }
        if (LunarEvents.active(server.overworld()).isPresent()) {
            return true;
        }
        return !CalendarMarkers.forDay(server, today.year(), today.monthIndex(), today.dayOfMonth()).isEmpty();
    }

    private static int seasonPower(@Nullable Season season) {
        if (season == null) return 0;
        return switch (season) {
            case SPRING -> 3;
            case SUMMER -> 6;
            case AUTUMN -> 9;
            case WINTER -> 12;
        };
    }

    private static int clampPower(int value) {
        return Math.max(0, Math.min(15, value));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DateDetectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide() || type != AboutTimeRegistry.DATE_DETECTOR_BE.get()) return null;
        return (lvl, pos, st, be) -> DateDetectorBlockEntity.serverTick(lvl, pos, st);
    }
}
