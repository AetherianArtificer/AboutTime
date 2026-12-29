package com.aetherianartificer.abouttime.shift;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who keeps each Shift Board, and which board each villager answers to. */
public final class ShiftBoards {
    public static final int REACH = 48;
    public static final int REACH_UP = 24;

    record Place(String dimension, BlockPos pos) {
        static Place of(Level level, BlockPos pos) {
            return new Place(level.dimension().location().toString(), pos.immutable());
        }
    }

    public static final class Board {
        final Place pos;
        final Map<UUID, String> helpers = new LinkedHashMap<>();
        @Nullable UUID keeper;
        String keeperName = "";

        private Board(Place pos) {
            this.pos = pos;
        }

        boolean trusts(UUID player) {
            return player.equals(keeper) || helpers.containsKey(player);
        }

        boolean reaches(Place other) {
            BlockPos from = pos.pos(), to = other.pos();
            return pos.dimension().equals(other.dimension())
                    && Math.abs(from.getX() - to.getX()) <= REACH
                    && Math.abs(from.getZ() - to.getZ()) <= REACH
                    && Math.abs(from.getY() - to.getY()) <= REACH_UP;
        }
    }

    // Oldest first.
    private final List<Board> boards = new ArrayList<>();
    private final Map<UUID, Place> answers = new HashMap<>();
    private final Map<UUID, Long> lastSeen = new HashMap<>();
    // Ticks the world has been running, so time spent switched off doesn't count as being away.
    private long clock;

    Board at(Place pos) {
        Board board = find(pos);
        if (board == null) {
            board = new Board(pos);
            boards.add(board);
        }
        return board;
    }

    @Nullable
    private Board find(@Nullable Place pos) {
        for (Board board : boards) {
            if (board.pos.equals(pos)) return board;
        }
        return null;
    }

    void remove(Place pos) {
        boards.removeIf(board -> board.pos.equals(pos));
        answers.values().removeIf(pos::equals);
    }

    void pass(int ticks, Iterable<UUID> online) {
        clock += ticks;
        for (UUID player : online) {
            if (boards.stream().anyMatch(board -> board.trusts(player))) lastSeen.put(player, clock);
        }
    }

    private boolean isAway(@Nullable UUID player, long limit) {
        return player == null || limit > 0 && clock - lastSeen.getOrDefault(player, 0L) >= limit;
    }

    boolean unkept(Board board, long limit) {
        return isAway(board.keeper, limit);
    }

    boolean maySign(Board board, UUID player, long limit) {
        return !player.equals(board.keeper) && unkept(board, limit)
                && (board.helpers.containsKey(player) || board.helpers.keySet().stream().allMatch(helper -> isAway(helper, limit)));
    }

    /** A helper who takes over keeps everyone on, the old keeper included. A stranger starts afresh. */
    void sign(Board board, UUID player, String name) {
        if (board.helpers.remove(player) == null) board.helpers.clear();
        else if (board.keeper != null) board.helpers.put(board.keeper, board.keeperName);
        board.keeper = player;
        board.keeperName = name;
        lastSeen.put(player, clock);
    }

    void help(Board board, UUID player, String name) {
        if (player.equals(board.keeper)) return;
        board.helpers.put(player, name);
        lastSeen.put(player, clock);
    }

    /** The board a villager takes hours from: the one that set them, or else the oldest one around that still has a keeper. */
    @Nullable
    Board answersTo(UUID villager, Place where, long limit) {
        Board board = find(answers.get(villager));
        if (board != null) return board;
        for (Board other : boards) {
            if (other.reaches(where) && !unkept(other, limit)) return other;
        }
        return null;
    }

    void answer(UUID villager, Board board) {
        answers.put(villager, board.pos);
    }

    void release(UUID villager) {
        answers.remove(villager);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("clock", clock);
        ListTag list = new ListTag();
        for (Board board : boards) {
            CompoundTag out = writePos(board.pos);
            if (board.keeper != null) {
                out.putUUID("keeper", board.keeper);
                out.putString("name", board.keeperName);
            }
            CompoundTag helpers = new CompoundTag();
            board.helpers.forEach((id, name) -> helpers.putString(id.toString(), name));
            out.put("helpers", helpers);
            list.add(out);
        }
        tag.put("boards", list);
        ListTag villagers = new ListTag();
        answers.forEach((id, pos) -> {
            CompoundTag out = writePos(pos);
            out.putUUID("villager", id);
            villagers.add(out);
        });
        tag.put("villagers", villagers);
        CompoundTag seen = new CompoundTag();
        lastSeen.forEach((id, when) -> seen.putLong(id.toString(), when));
        tag.put("seen", seen);
        return tag;
    }

    void load(CompoundTag tag) {
        clock = tag.getLong("clock");
        for (Tag entry : tag.getList("boards", Tag.TAG_COMPOUND)) {
            CompoundTag in = (CompoundTag) entry;
            Board board = new Board(readPos(in));
            if (in.hasUUID("keeper")) {
                board.keeper = in.getUUID("keeper");
                board.keeperName = in.getString("name");
            }
            CompoundTag helpers = in.getCompound("helpers");
            for (String id : helpers.getAllKeys()) board.helpers.put(UUID.fromString(id), helpers.getString(id));
            boards.add(board);
        }
        for (Tag entry : tag.getList("villagers", Tag.TAG_COMPOUND)) {
            CompoundTag in = (CompoundTag) entry;
            answers.put(in.getUUID("villager"), readPos(in));
        }
        CompoundTag seen = tag.getCompound("seen");
        for (String id : seen.getAllKeys()) lastSeen.put(UUID.fromString(id), seen.getLong(id));
    }

    private static CompoundTag writePos(Place pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("dimension", pos.dimension());
        tag.putLong("pos", pos.pos().asLong());
        return tag;
    }

    private static Place readPos(CompoundTag tag) {
        return new Place(tag.getString("dimension"), BlockPos.of(tag.getLong("pos")));
    }
}
