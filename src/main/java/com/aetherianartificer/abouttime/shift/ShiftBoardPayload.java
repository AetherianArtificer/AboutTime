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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What a Shift Board shows one player. Without {@code open} it only updates a screen that is already up. */
//? if neoforge {
public record ShiftBoardPayload(BlockPos pos, boolean open, String keeper, boolean mayChange, boolean maySign, boolean mayShare,
                                List<Person> people, List<Row> rows) implements CustomPacketPayload {
//?} else {
/*public record ShiftBoardPayload(BlockPos pos, boolean open, String keeper, boolean mayChange, boolean maySign, boolean mayShare,
                                List<Person> people, List<Row> rows) {
*///?}
    public record Person(UUID id, String name, boolean helps) {}

    public enum Lock { NONE, WEEKLY, OTHER_BOARD, REFUSED }

    /** {@code boss} names the keeper of the other board when that is what locks the row. */
    public record Row(int entity, UUID id, String name, int[] hours, Lock lock, String boss) {}

    public static final ResourceLocation ID = DataPackLang.rl(AboutTime.MOD_ID, "shift_board");

    //? if neoforge {
    public static final Type<ShiftBoardPayload> TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, ShiftBoardPayload> STREAM_CODEC =
            StreamCodec.of((buf, p) -> p.write(buf), ShiftBoardPayload::read);
    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
    //?}

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeBoolean(open);
        buf.writeUtf(keeper);
        buf.writeBoolean(mayChange);
        buf.writeBoolean(maySign);
        buf.writeBoolean(mayShare);
        buf.writeVarInt(people.size());
        for (Person person : people) {
            buf.writeUUID(person.id());
            buf.writeUtf(person.name());
            buf.writeBoolean(person.helps());
        }
        buf.writeVarInt(rows.size());
        for (Row row : rows) {
            buf.writeVarInt(row.entity());
            buf.writeUUID(row.id());
            buf.writeUtf(row.name());
            buf.writeVarIntArray(row.hours());
            buf.writeEnum(row.lock());
            buf.writeUtf(row.boss());
        }
    }

    public static ShiftBoardPayload read(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean open = buf.readBoolean();
        String keeper = buf.readUtf();
        boolean mayChange = buf.readBoolean(), maySign = buf.readBoolean(), mayShare = buf.readBoolean();
        List<Person> people = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) people.add(new Person(buf.readUUID(), buf.readUtf(), buf.readBoolean()));
        List<Row> rows = new ArrayList<>();
        for (int i = buf.readVarInt(); i > 0; i--) {
            rows.add(new Row(buf.readVarInt(), buf.readUUID(), buf.readUtf(), buf.readVarIntArray(Shifts.HOURS),
                    buf.readEnum(Lock.class), buf.readUtf()));
        }
        return new ShiftBoardPayload(pos, open, keeper, mayChange, maySign, mayShare, people, rows);
    }
}
