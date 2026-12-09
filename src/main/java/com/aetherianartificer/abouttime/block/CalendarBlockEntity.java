package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.compat.mess.BitOfAMessBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
//? if neoforge {
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
//?} else if forge {
/*import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
*///?}

public class CalendarBlockEntity extends BlockEntity {
    public static final ModelProperty<CalendarStyle> STYLE_PROPERTY = new ModelProperty<>();

    private static final String TAG_DUST = "Dust";
    private static final String TAG_LAST_DUST_DAY = "LastDustDay";
    private static final float DUST_PER_DAY = 0.08f;

    private CalendarStyle style = CalendarStyle.DEFAULT;
    private int lastMonthSignal = -1;
    private float dust = 0f;
    private long lastDustWorldDay = -1L;

    public CalendarBlockEntity(BlockPos pos, BlockState state) {
        super(AboutTimeRegistry.CALENDAR_BE.get(), pos, state);
    }

    public CalendarStyle style() {
        return style;
    }

    public ResourceLocation frameBlock() {
        return style.frame();
    }

    public void setStyle(@Nullable CalendarStyle next) {
        CalendarStyle target = next != null ? next : CalendarStyle.DEFAULT;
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

    public void setFrameBlock(@Nullable ResourceLocation frameId) {
        setStyle(style.withFrame(frameId));
    }

    public float dust() {
        return dust;
    }

    public void setDust(float amount) {
        float clamped = Math.max(0f, Math.min(1f, amount));
        if (Math.abs(clamped - this.dust) < 0.001f) return;
        this.dust = clamped;
        setChanged();
        if (level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    public void addDust(float delta) {
        if (delta <= 0f) return;
        setDust(this.dust + delta);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(STYLE_PROPERTY, style).build();
    }

    //? if >=1.21 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        style.saveToTag(tag);
        if (dust > 0.001f) tag.putFloat(TAG_DUST, dust);
        if (lastDustWorldDay >= 0L) tag.putLong(TAG_LAST_DUST_DAY, lastDustWorldDay);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.style = CalendarStyle.loadFromTag(tag);
        this.dust = tag.contains(TAG_DUST) ? Math.max(0f, Math.min(1f, tag.getFloat(TAG_DUST))) : 0f;
        this.lastDustWorldDay = tag.contains(TAG_LAST_DUST_DAY) ? tag.getLong(TAG_LAST_DUST_DAY) : -1L;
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
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        super.onDataPacket(net, pkt, registries);
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CalendarStyle comp = input.get(AboutTimeRegistry.CALENDAR_STYLE_COMPONENT.get());
        if (comp != null) {
            this.style = comp;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!style.isDefault()) {
            components.set(AboutTimeRegistry.CALENDAR_STYLE_COMPONENT.get(), style);
        }
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        style.saveToTag(tag);
        if (dust > 0.001f) tag.putFloat(TAG_DUST, dust);
        if (lastDustWorldDay >= 0L) tag.putLong(TAG_LAST_DUST_DAY, lastDustWorldDay);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.style = CalendarStyle.loadFromTag(tag);
        this.dust = tag.contains(TAG_DUST) ? Math.max(0f, Math.min(1f, tag.getFloat(TAG_DUST))) : 0f;
        this.lastDustWorldDay = tag.contains(TAG_LAST_DUST_DAY) ? tag.getLong(TAG_LAST_DUST_DAY) : -1L;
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
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        super.onDataPacket(net, pkt);
        if (level != null && level.isClientSide()) {
            requestModelDataUpdate();
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL_IMMEDIATE);
        }
    }
    *///?}

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CalendarBlockEntity be) {
        if (level.getGameTime() % 40L != 0L) return;
        MinecraftServer server = level.getServer();
        if (server == null) return;
        int signal = CalendarBlock.monthSignal(server);
        if (signal != be.lastMonthSignal) {
            be.lastMonthSignal = signal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if (BitOfAMessBridge.isLoaded()) {
            long todayDay = AboutTimeCalendar.worldDay(server);
            if (be.lastDustWorldDay < 0L) {
                be.lastDustWorldDay = todayDay;
                be.setChanged();
            } else if (todayDay > be.lastDustWorldDay) {
                long elapsed = Math.min(30L, todayDay - be.lastDustWorldDay);
                be.lastDustWorldDay = todayDay;
                if (state.getValue(CalendarBlock.WATERLOGGED) || level.isRainingAt(pos)) {
                    be.setDust(0f);
                } else {
                    be.addDust(elapsed * DUST_PER_DAY);
                }
                be.setChanged();
            } else if (be.dust > 0.01f && (state.getValue(CalendarBlock.WATERLOGGED) || level.isRainingAt(pos))) {
                be.setDust(0f);
            }
        }
    }
}
