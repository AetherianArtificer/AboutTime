package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
//? if neoforge {
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
//?} else if forge {
/*import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
*///?}

public class HourglassBlockEntity extends BlockEntity {
    public static final ModelProperty<HourglassStyle> STYLE_PROPERTY = new ModelProperty<>();

    public static final int[] PRESET_TICKS = { 100, 300, 600, 1200, 6000, 1000 };
    private static final String[] PRESET_KEYS = { "5s", "15s", "30s", "1m", "5m", "1h_game" };
    private static final int PULSE_TICKS = 20;
    public static final int FLIP_ANIM_TICKS = 6;

    public enum RedstoneMode {
        COUNTDOWN,
        COUNTER;

        public RedstoneMode toggle() {
            return this == COUNTDOWN ? COUNTER : COUNTDOWN;
        }

        public String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static RedstoneMode byName(@Nullable String name) {
            if ("counter".equalsIgnoreCase(name)) return COUNTER;
            return COUNTDOWN;
        }

        public Component displayName() {
            return Component.translatable("block.abouttime.hourglass.mode." + serializedName());
        }
    }

    private HourglassStyle style = HourglassStyle.DEFAULT;
    private RedstoneMode redstoneMode = RedstoneMode.COUNTDOWN;
    private int presetIndex = 1; // 15s default
    private int remainingTicks = 0;
    private int pulseTicks = 0;
    private int flipCount = 0;
    private boolean lastInputPowered = false;
    private long lastFlipGameTime = -100L;

    public HourglassBlockEntity(BlockPos pos, BlockState state) {
        super(AboutTimeRegistry.HOURGLASS_BE.get(), pos, state);
    }

    public HourglassStyle style() {
        return style;
    }

    public void setStyle(@Nullable HourglassStyle next) {
        HourglassStyle target = next != null ? next : HourglassStyle.DEFAULT;
        if (target.equals(this.style)) return;
        this.style = target;
        setChanged();
        if (level != null) {
            if (level.isClientSide()) {
                requestModelDataUpdate();
            }
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    public RedstoneMode redstoneMode() {
        return redstoneMode;
    }

    public int flipCount() {
        return flipCount;
    }

    public int durationTicks() {
        return PRESET_TICKS[Math.max(0, Math.min(presetIndex, PRESET_TICKS.length - 1))];
    }

    public int remainingTicks() {
        return remainingTicks;
    }

    public int pulseTicks() {
        return pulseTicks;
    }

    public long lastFlipGameTime() {
        return lastFlipGameTime;
    }

    /**
     * Smooth 0..1 drain progress for client-side 60fps rendering.
     * 0.0 = just flipped (all sand in top bulb), 1.0 = finished / idle (all sand in bottom bulb).
     */
    public float smoothProgress(float partialTick) {
        BlockState state = getBlockState();
        if (!state.hasProperty(HourglassBlock.RUNNING) || !state.getValue(HourglassBlock.RUNNING)) {
            return 1.0f;
        }
        int dur = Math.max(1, durationTicks());
        float rem = Math.max(0.0f, remainingTicks - Math.max(0.0f, partialTick));
        return Math.max(0.0f, Math.min(1.0f, 1.0f - (rem / dur)));
    }

    public Component presetLabel() {
        int idx = Math.max(0, Math.min(presetIndex, PRESET_KEYS.length - 1));
        return Component.translatable("block.abouttime.hourglass.duration." + PRESET_KEYS[idx]);
    }

    public int comparatorSignal() {
        if (redstoneMode == RedstoneMode.COUNTER) {
            return Math.max(0, Math.min(15, flipCount));
        }
        if (remainingTicks <= 0) return 0;
        int dur = Math.max(1, durationTicks());
        return Math.max(1, Math.min(15, (int) Math.ceil((remainingTicks * 15.0) / dur)));
    }

    public void cyclePreset(Level level, BlockPos pos, BlockState state) {
        presetIndex = (presetIndex + 1) % PRESET_TICKS.length;
        remainingTicks = 0;
        pulseTicks = 0;
        flipCount = 0;
        setChanged();
        syncStateAndClient(level, pos, state, false, false);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }

    public RedstoneMode toggleRedstoneMode(Level level, BlockPos pos, BlockState state) {
        redstoneMode = redstoneMode.toggle();
        flipCount = 0;
        setChanged();
        syncToClient(level, pos);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
        return redstoneMode;
    }

    public void flip(Level level, BlockPos pos, BlockState state) {
        remainingTicks = durationTicks();
        pulseTicks = 0;
        lastFlipGameTime = level.getGameTime();
        setChanged();
        syncStateAndClient(level, pos, state, true, false);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }

    public void onNeighborSignal(Level level, BlockPos pos, BlockState state, boolean powered) {
        boolean rising = powered && !lastInputPowered;
        lastInputPowered = powered;
        if (rising && remainingTicks <= 0 && pulseTicks <= 0) {
            flip(level, pos, state);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, HourglassBlockEntity be) {
        if (be.pulseTicks > 0) {
            be.pulseTicks--;
            return;
        }
        if (state.hasProperty(HourglassBlock.RUNNING) && state.getValue(HourglassBlock.RUNNING) && be.remainingTicks > 0) {
            be.remainingTicks--;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HourglassBlockEntity be) {
        if (be.pulseTicks > 0) {
            be.pulseTicks--;
            if (be.pulseTicks == 0) {
                if (be.redstoneMode == RedstoneMode.COUNTER && level.hasNeighborSignal(pos)) {
                    be.flip(level, pos, state);
                    level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.35F, 1.25F);
                } else {
                    be.syncStateAndClient(level, pos, state, false, false);
                    be.setChanged();
                }
            }
            return;
        }
        if (be.remainingTicks <= 0) return;

        int prevComp = be.comparatorSignal();
        be.remainingTicks--;
        if (be.remainingTicks <= 0) {
            be.remainingTicks = 0;
            be.pulseTicks = PULSE_TICKS;
            if (be.redstoneMode == RedstoneMode.COUNTER) {
                be.flipCount = (be.flipCount + 1) % 16;
            }
            be.setChanged();
            be.syncStateAndClient(level, pos, state, false, true);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 1.3F);
            return;
        }
        if (be.comparatorSignal() != prevComp) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if (be.remainingTicks % 20 == 0) {
            be.setChanged();
        }
    }

    private void syncStateAndClient(Level level, BlockPos pos, BlockState state, boolean running, boolean powered) {
        BlockState next = state;
        if (state.getValue(HourglassBlock.RUNNING) != running || state.getValue(HourglassBlock.POWERED) != powered) {
            next = state.setValue(HourglassBlock.RUNNING, running).setValue(HourglassBlock.POWERED, powered);
            level.setBlock(pos, next, Block.UPDATE_ALL);
        }
        level.sendBlockUpdated(pos, next, next, Block.UPDATE_CLIENTS);
    }

    private void syncToClient(Level level, BlockPos pos) {
        BlockState state = getBlockState();
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(STYLE_PROPERTY, style).build();
    }

    //? if >=1.21 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeData(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readData(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        super.handleUpdateTag(tag, lookupProvider);
        onClientSynced();
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
        onClientSynced();
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        HourglassStyle comp = input.get(AboutTimeRegistry.HOURGLASS_STYLE_COMPONENT.get());
        if (comp != null) {
            this.style = comp;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!style.isDefault()) {
            components.set(AboutTimeRegistry.HOURGLASS_STYLE_COMPONENT.get(), style);
        }
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeData(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readData(tag);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        onClientSynced();
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        super.onDataPacket(net, pkt);
        onClientSynced();
    }
    *///?}

    private void onClientSynced() {
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void writeData(CompoundTag tag) {
        style.saveToTag(tag);
        tag.putString("mode", redstoneMode.serializedName());
        tag.putInt("preset", presetIndex);
        tag.putInt("remaining", remainingTicks);
        tag.putInt("pulse", pulseTicks);
        tag.putInt("flips", flipCount);
        tag.putBoolean("lastIn", lastInputPowered);
        tag.putLong("lastFlip", lastFlipGameTime);
    }

    private void readData(CompoundTag tag) {
        style = HourglassStyle.loadFromTag(tag);
        redstoneMode = tag.contains("mode") ? RedstoneMode.byName(tag.getString("mode")) : RedstoneMode.COUNTDOWN;
        presetIndex = Math.max(0, Math.min(tag.getInt("preset"), PRESET_TICKS.length - 1));
        remainingTicks = Math.max(0, tag.getInt("remaining"));
        pulseTicks = Math.max(0, tag.getInt("pulse"));
        flipCount = Math.max(0, Math.min(15, tag.getInt("flips")));
        lastInputPowered = tag.getBoolean("lastIn");
        lastFlipGameTime = tag.contains("lastFlip") ? tag.getLong("lastFlip") : -100L;
    }
}
