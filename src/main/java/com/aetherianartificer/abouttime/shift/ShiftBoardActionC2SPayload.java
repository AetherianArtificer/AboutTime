package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
//? if neoforge {
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** {@code who} is a villager, or a player for {@code ADD_HELPER} and {@code REMOVE_HELPER}. */
//? if neoforge {
public record ShiftBoardActionC2SPayload(BlockPos pos, Action action, UUID who, int[] hours) implements CustomPacketPayload {
//?} else {
/*public record ShiftBoardActionC2SPayload(BlockPos pos, Action action, UUID who, int[] hours) {
*///?}
    public enum Action { SET, CLEAR, FIND, SIGN, ADD_HELPER, REMOVE_HELPER }

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "shift_board_action");

    //? if neoforge {
    public static final Type<ShiftBoardActionC2SPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, ShiftBoardActionC2SPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), ShiftBoardActionC2SPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(action);
        buf.writeUUID(who);
        buf.writeVarIntArray(hours);
    }

    public static ShiftBoardActionC2SPayload read(FriendlyByteBuf buf) {
        return new ShiftBoardActionC2SPayload(buf.readBlockPos(), buf.readEnum(Action.class), buf.readUUID(),
                buf.readVarIntArray(Shifts.HOURS));
    }
}
