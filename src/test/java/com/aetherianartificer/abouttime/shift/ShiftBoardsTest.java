package com.aetherianartificer.abouttime.shift;

import com.aetherianartificer.abouttime.shift.ShiftBoards.Board;
import com.aetherianartificer.abouttime.shift.ShiftBoards.Place;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShiftBoardsTest {
    private static final int LIMIT = 1000;
    private static final UUID ANNA = new UUID(1, 1), BEN = new UUID(1, 2), CARL = new UUID(1, 3), VILLAGER = new UUID(2, 1);

    private final ShiftBoards boards = new ShiftBoards();
    private Board annas;

    @BeforeEach
    void annaPutsUpABoard() {
        annas = boards.at(at(0));
        boards.sign(annas, ANNA, "Anna");
    }

    private static Place at(int x) {
        return new Place("minecraft:overworld", new BlockPos(x, 64, 0));
    }

    @Test
    void aNewerBoardCannotTakeVillagersFromAnOlderOne() {
        Board bens = boards.at(at(20));
        boards.sign(bens, BEN, "Ben");
        assertSame(annas, boards.answersTo(VILLAGER, at(10), LIMIT));
        assertSame(bens, boards.answersTo(VILLAGER, at(60), LIMIT));

        boards.answer(VILLAGER, annas);
        assertSame(annas, boards.answersTo(VILLAGER, at(60), LIMIT));
        boards.release(VILLAGER);
        assertSame(bens, boards.answersTo(VILLAGER, at(60), LIMIT));
    }

    @Test
    void takingABoardDownFreesItsVillagers() {
        boards.answer(VILLAGER, annas);
        boards.remove(at(0));
        assertNull(boards.answersTo(VILLAGER, at(0), LIMIT));
    }

    @Test
    void aBoardOpensUpOnlyAfterItsKeeperIsAwayLongEnough() {
        boards.pass(LIMIT - 1, List.of(BEN));
        assertFalse(boards.maySign(annas, BEN, LIMIT));
        boards.pass(1, List.of(BEN));
        assertTrue(boards.maySign(annas, BEN, LIMIT));
        assertFalse(boards.maySign(annas, BEN, 0));
        assertNull(boards.answersTo(VILLAGER, at(0), LIMIT));

        boards.pass(20, List.of(ANNA));
        assertFalse(boards.maySign(annas, BEN, LIMIT));
    }

    @Test
    void helpersComeBeforeStrangers() {
        boards.help(annas, BEN, "Ben");
        boards.pass(LIMIT, List.of(BEN, CARL));
        assertTrue(boards.maySign(annas, BEN, LIMIT));
        assertFalse(boards.maySign(annas, CARL, LIMIT));

        boards.sign(annas, BEN, "Ben");
        assertTrue(annas.trusts(ANNA));

        boards.pass(LIMIT, List.of(CARL));
        assertTrue(boards.maySign(annas, CARL, LIMIT));
        boards.sign(annas, CARL, "Carl");
        assertFalse(annas.trusts(ANNA));
        assertFalse(annas.trusts(BEN));
    }

    @Test
    void everythingSurvivesASave() {
        boards.help(annas, BEN, "Ben");
        boards.answer(VILLAGER, annas);
        boards.pass(LIMIT - 1, List.of());

        ShiftBoards loaded = new ShiftBoards();
        loaded.load(boards.save());
        Board board = loaded.answersTo(VILLAGER, at(500), LIMIT);
        assertEquals("Anna", board.keeperName);
        assertTrue(board.trusts(BEN));
        assertFalse(loaded.maySign(board, CARL, LIMIT));
        loaded.pass(1, List.of());
        assertTrue(loaded.maySign(board, CARL, LIMIT));
    }

    @Test
    void presetsAreWholeDays() {
        for (Shifts.Preset preset : Shifts.Preset.values()) {
            assertTrue(Shifts.valid(preset.hours()), preset.name());
            assertSame(preset, Shifts.Preset.of(preset.hours()));
        }
    }

    @Test
    void hoursSurviveBeingListed() {
        int[] night = Shifts.Preset.NIGHT.hours();
        assertArrayEquals(night, Shifts.fromList(Shifts.toList(night)));
        assertArrayEquals(night, Shifts.fromList(List.copyOf(Shifts.toList(night))));
        assertNull(Shifts.fromList(List.of(1, 2, 3)));
    }
}
