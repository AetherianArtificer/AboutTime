package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.CalendarSyncService;
import com.aetherianartificer.abouttime.api.v1.model.ShiftPlan;
import com.aetherianartificer.abouttime.block.ShiftBoardBlock;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.shift.ShiftBoardPayload.Lock;
import com.aetherianartificer.abouttime.shift.ShiftBoards.Board;
import com.aetherianartificer.abouttime.shift.ShiftBoards.Place;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ShiftBoardServer {
    private static final ResourceLocation SOURCE = DataPackLang.rl(AboutTime.MOD_ID, "shift_board");
    private static final int MAX_ROWS = 256;
    private static final int GLOW_TICKS = 200;
    private static final double ARM_REACH = 8;
    private static final long TICKS_PER_REAL_DAY = 20L * 60 * 60 * 24;
    private static final int CHECK_EVERY = 20;

    private ShiftBoardServer() {}

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % CHECK_EVERY != 0) return;
        ShiftSavedData data = ShiftSavedData.get(server);
        data.boards().pass(CHECK_EVERY, server.getPlayerList().getPlayers().stream().map(Entity::getUUID).toList());
        data.setDirty();
    }

    public static void onPlaced(ServerPlayer player, BlockPos pos) {
        ShiftSavedData data = ShiftSavedData.get(player.server);
        data.boards().sign(data.boards().at(Place.of(player.level(), pos)), player.getUUID(), nameOf(player));
        data.setDirty();
    }

    public static void onRemoved(ServerLevel level, BlockPos pos) {
        ShiftSavedData data = ShiftSavedData.get(level.getServer());
        data.boards().remove(Place.of(level, pos));
        data.setDirty();
    }

    public static boolean mayBreak(Player player, ServerLevel level, BlockPos pos) {
        if (isOperator(player)) return true;
        ShiftBoards boards = ShiftSavedData.get(level.getServer()).boards();
        Board board = boards.at(Place.of(level, pos));
        if (board.trusts(player.getUUID()) || boards.maySign(board, player.getUUID(), awayLimit())) return true;
        player.displayClientMessage(Component.translatable("block.abouttime.shift_board.kept", board.keeperName), true);
        return false;
    }

    public static boolean mayChange(ServerPlayer player, Entity villager) {
        Board boss = ShiftSavedData.get(player.server).boards().answersTo(villager.getUUID(), whereIs(villager), awayLimit());
        return boss == null || trusted(player, boss);
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        show(player, pos, true);
    }

    public static void handle(ServerPlayer player, ShiftBoardActionC2SPayload action) {
        BlockPos pos = action.pos();
        ServerLevel level = player.serverLevel();
        if (player.isSpectator() || !player.position().closerThan(pos.getCenter(), ARM_REACH)
                || !(level.getBlockState(pos).getBlock() instanceof ShiftBoardBlock)) return;
        ShiftSavedData data = ShiftSavedData.get(player.server);
        ShiftBoards boards = data.boards();
        Board board = boards.at(Place.of(level, pos));
        boolean keeps = isOperator(player) || player.getUUID().equals(board.keeper);
        switch (action.action()) {
            case SIGN -> {
                if (!isOperator(player) && !boards.maySign(board, player.getUUID(), awayLimit())) return;
                boards.sign(board, player.getUUID(), nameOf(player));
            }
            case ADD_HELPER -> {
                ServerPlayer friend = player.server.getPlayerList().getPlayer(action.who());
                if (!keeps || friend == null) return;
                boards.help(board, friend.getUUID(), nameOf(friend));
            }
            case REMOVE_HELPER -> {
                if (!keeps) return;
                board.helpers.remove(action.who());
            }
            case FIND -> {
                Villager found = villager(level, board, action);
                if (found != null) {
                    found.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TICKS, 0, false, false));
                }
                return;
            }
            case SET, CLEAR -> {
                Villager villager = villager(level, board, action);
                if (villager == null || !trusted(player, board)) return;
                if (lock(player, board, villager, boards, VillagerShifts.plan(villager)) == Lock.NONE) {
                    change(villager, board, action, boards);
                }
            }
        }
        data.setDirty();
        for (ServerPlayer reader : level.players()) {
            if (reader.position().closerThan(pos.getCenter(), ARM_REACH)) show(reader, pos, false);
        }
    }

    private static void change(Villager villager, Board board, ShiftBoardActionC2SPayload action, ShiftBoards boards) {
        if (action.action() == ShiftBoardActionC2SPayload.Action.SET) {
            if (VillagerShifts.set(villager, action.hours(), SOURCE)) boards.answer(villager.getUUID(), board);
        } else if (VillagerShifts.clear(villager, SOURCE)) {
            boards.release(villager.getUUID());
        }
    }

    @Nullable
    private static Villager villager(ServerLevel level, Board board, ShiftBoardActionC2SPayload action) {
        return level.getEntity(action.who()) instanceof Villager villager && !villager.isBaby()
                && board.reaches(whereIs(villager)) ? villager : null;
    }

    private static boolean trusted(ServerPlayer player, Board board) {
        return isOperator(player) || board.trusts(player.getUUID());
    }

    private static Lock lock(ServerPlayer player, Board board, Villager villager, ShiftBoards boards, ShiftPlan plan) {
        if (!VillagerShifts.mayChange(player, villager)) return Lock.REFUSED;
        Board boss = boards.answersTo(villager.getUUID(), whereIs(villager), awayLimit());
        if (boss != null && boss != board && !boss.trusts(player.getUUID()) && !isOperator(player)) return Lock.OTHER_BOARD;
        return plan.weekly() ? Lock.WEEKLY : Lock.NONE;
    }

    private static void show(ServerPlayer player, BlockPos pos, boolean open) {
        ServerLevel level = player.serverLevel();
        ShiftBoards boards = ShiftSavedData.get(player.server).boards();
        Board board = boards.at(Place.of(level, pos));
        boolean mayShare = board.keeper != null && (isOperator(player) || player.getUUID().equals(board.keeper));

        List<ShiftBoardPayload.Person> people = new ArrayList<>();
        if (mayShare) {
            board.helpers.forEach((id, name) -> people.add(new ShiftBoardPayload.Person(id, name, true)));
            for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
                if (!board.trusts(other.getUUID())) people.add(new ShiftBoardPayload.Person(other.getUUID(), nameOf(other), false));
            }
        }

        AABB reach = new AABB(pos).inflate(ShiftBoards.REACH, ShiftBoards.REACH_UP, ShiftBoards.REACH);
        List<ShiftBoardPayload.Row> rows = level.getEntitiesOfClass(Villager.class, reach,
                        villager -> !villager.isBaby() && board.reaches(whereIs(villager))).stream()
                .sorted(Comparator.comparing((Villager villager) -> villager.getName().getString()).thenComparing(Entity::getUUID))
                .limit(MAX_ROWS)
                .map(villager -> row(player, board, villager, boards))
                .toList();

        CalendarSyncService.send(player, new ShiftBoardPayload(pos, open, board.keeperName, trusted(player, board),
                boards.maySign(board, player.getUUID(), awayLimit()), mayShare, people, rows));
    }

    private static ShiftBoardPayload.Row row(ServerPlayer player, Board board, Villager villager, ShiftBoards boards) {
        ShiftPlan plan = VillagerShifts.plan(villager);
        Lock lock = lock(player, board, villager, boards, plan);
        Board boss = lock == Lock.OTHER_BOARD ? boards.answersTo(villager.getUUID(), whereIs(villager), awayLimit()) : null;
        return new ShiftBoardPayload.Row(villager.getId(), villager.getUUID(), villager.getName().getString(),
                Shifts.fromList(plan.hours()), lock, boss == null ? "" : boss.keeperName);
    }

    private static Place whereIs(Entity entity) {
        return Place.of(entity.level(), entity.blockPosition());
    }

    private static long awayLimit() {
        return AboutTimeSettings.keeperAwayDays() * TICKS_PER_REAL_DAY;
    }

    private static boolean isOperator(Player player) {
        return player.hasPermissions(2);
    }

    private static String nameOf(ServerPlayer player) {
        return player.getGameProfile().getName();
    }
}
