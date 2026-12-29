package com.aetherianartificer.abouttime.calendar;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifeClockTest {
    private static final long DAY = 24000L;

    /** A world whose clock stands at {@code dayTime}, on life day 0. */
    private static WorldCalendarSavedData world(long dayTime) {
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.lifeTicks(dayTime);
        data.primeSample(dayTime);
        return data;
    }

    /** What the server tick does when the world's time moves. */
    private static void moveTo(WorldCalendarSavedData data, long dayTime) {
        long last = data.lastDayTimeSample();
        long delta = dayTime - last;
        if (delta < 0 || delta > DAY * 7) data.advance(dayTime, 0L, 0);
        else data.advance(dayTime, delta, (int) (Math.floorDiv(dayTime, DAY) - Math.floorDiv(last, DAY)));
        assertEquals(data.lifeDay(), Math.floorDiv(data.lifeTicks(dayTime), DAY));
    }

    private static CompoundTag save(WorldCalendarSavedData data) {
        //? if >=1.21 {
        return data.save(new CompoundTag(), null);
        //?} else {
        /*return data.save(new CompoundTag());
        *///?}
    }

    private static WorldCalendarSavedData load(CompoundTag tag) {
        //? if >=1.21 {
        return WorldCalendarSavedData.load(tag, null);
        //?} else {
        /*return WorldCalendarSavedData.load(tag);
        *///?}
    }

    @Test
    void ordinaryTimeCrossesMidnightWithoutAJump() {
        WorldCalendarSavedData data = world(5000);
        for (long t = 5001; t <= 60000; t++) {
            long before = data.lifeTicks(t);
            moveTo(data, t);
            assertEquals(before + 1, data.lifeTicks(t));
        }
    }

    @Test
    void sleepCountsTheNightSkipped() {
        WorldCalendarSavedData data = world(13000);
        moveTo(data, DAY);
        assertEquals(DAY, data.lifeTicks(0));
        assertEquals(1, data.lifeDay());
    }

    @Test
    void realClockCatchupCountsWholeDays() {
        CompoundTag tag = save(world(6000));
        tag.putLong("lastRealMillisAtSave", System.currentTimeMillis() - 3 * 86_400_000L - 1000L);
        WorldCalendarSavedData data = load(tag);
        assertEquals(3, data.applyRealClockCatchup());
        assertEquals(3 * DAY + 6000, data.lifeTicks(0));
        assertEquals(3, data.lifeDay());
    }

    @Test
    void settingTheClockDoesNotMoveIt() {
        WorldCalendarSavedData data = world(0);
        moveTo(data, 2 * DAY + 18000);
        long before = data.lifeTicks(0);
        moveTo(data, 1000);
        assertEquals(before, data.lifeTicks(0));
        moveTo(data, 1000 + DAY * 8);
        assertEquals(before, data.lifeTicks(0));
    }

    @Test
    void afterTheClockIsSetItNeverGoesBackAndMatchesAgainTheNextDay() {
        for (long[] hours : new long[][]{{18000, 1000}, {1000, 18000}}) {
            WorldCalendarSavedData data = world(0);
            moveTo(data, 3 * DAY + hours[0]);
            moveTo(data, hours[1]);
            long before = data.lifeTicks(0);
            for (long t = hours[1] + 1; t <= DAY + 500; t++) {
                moveTo(data, t);
                assertTrue(data.lifeTicks(0) >= before);
                before = data.lifeTicks(0);
            }
            assertEquals(4 * DAY + 500, before);
        }
    }

    @Test
    void neitherADateNorAStartDateMovesIt() {
        WorldCalendarSavedData data = world(700);
        data.relabelWorldDay(200);
        data.advance(200 * DAY + 700, 0L, 0);
        data.setEpochYearOffset(1500);
        assertEquals(700, data.lifeTicks(0));
        data.relabelWorldDay(12);
        assertEquals(700, data.lifeTicks(0));
        assertEquals(0, data.lifeDay());
    }

    @Test
    void aReadBeforeTheFirstTickAlreadyHasTheRightValue() {
        CompoundTag old = new CompoundTag();
        old.putLong("worldDay", 500);
        old.putLong("lifeEpochShift", 30);
        old.putBoolean("hasSample", true);
        old.putLong("lastSample", 480 * DAY + 4000);
        old.putLong("lastRealMillisAtSave", System.currentTimeMillis() - 2 * 86_400_000L - 1000L);
        old.putBoolean("hasLastRealMillis", true);
        WorldCalendarSavedData saved = load(old);
        assertFalse(saved.calendarInitialized());
        assertEquals(470 * DAY + 4000, saved.lifeTicks(480 * DAY + 4000));
        assertEquals(2, saved.applyRealClockCatchup());
        assertEquals(472 * DAY + 4000, saved.lifeTicks(0));

        WorldCalendarSavedData fresh = new WorldCalendarSavedData();
        assertEquals(0, fresh.lifeTicks(0));
        fresh.relabelWorldDay(348);
        fresh.primeSample(348 * DAY);
        assertEquals(0, fresh.lifeTicks(348 * DAY));
        moveTo(fresh, 348 * DAY + 1);
        assertEquals(1, fresh.lifeTicks(0));
    }

    @Test
    void agesStayTheSameWhenTheDateMoves() {
        WorldCalendarSavedData data = world(0);
        moveTo(data, 5 * DAY);
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            long birthLifeDay = random.nextInt(2000) - 1990L;
            long age = data.lifeDay() - birthLifeDay;
            data.relabelWorldDay(random.nextInt(5000));
            assertEquals(age, data.lifeDay() - birthLifeDay);
        }
    }

    @Test
    void savingKeepsItAndTheHourItWasSeenAt() {
        WorldCalendarSavedData data = world(0);
        data.setDirty(false);
        moveTo(data, 1234);
        assertTrue(data.isDirty());
        WorldCalendarSavedData next = load(save(data));
        assertEquals(1234, next.lifeTicks(9999));
        moveTo(next, 1240);
        assertEquals(1240, next.lifeTicks(0));
    }

    @Test
    void anImportedWorldStartsFromItsLifeDay(@TempDir Path folder) throws Exception {
        CompoundTag tag = new CompoundTag();
        tag.putLong("worldDay", 500);
        tag.putLong("lifeEpochShift", 30);
        tag.putBoolean("hasSample", true);
        tag.putLong("lastSample", 480 * DAY + 4000);
        CompoundTag root = new CompoundTag();
        root.put("data", tag);
        Path file = folder.resolve(WorldCalendarSavedData.LEGACY_TOWNSTEAD_FILE_ID + ".dat");
        //? if >=1.21 {
        NbtIo.writeCompressed(root, file);
        //?} else {
        /*NbtIo.writeCompressed(root, file.toFile());
        *///?}
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.importTownstead(folder);
        assertEquals(470 * DAY + 4000, data.lifeTicks(480 * DAY + 4100));
        moveTo(data, 480 * DAY + 4100);
        assertEquals(470 * DAY + 4100, data.lifeTicks(0));
    }

    @Test
    void mcaVillagersAgeElsewhereOnlyWithTownstead() {
        String mca = "net.conczin.mca.entity.VillagerEntityMCA";
        assertTrue(AgeableCatchup.isAgedElsewhere(mca, "townstead"::equals));
        assertFalse(AgeableCatchup.isAgedElsewhere(mca, id -> false));
        assertFalse(AgeableCatchup.isAgedElsewhere("net.minecraft.world.entity.animal.Cow", id -> true));
        assertFalse(AgeableCatchup.isAgedElsewhere("net.minecraft.world.entity.npc.Villager", id -> true));
    }
}
