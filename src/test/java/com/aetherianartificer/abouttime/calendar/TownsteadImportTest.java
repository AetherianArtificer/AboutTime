package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TownsteadImportTest {

    @TempDir
    Path folder;

    private static CompoundTag townsteadCalendar() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("worldDay", 500L);
        tag.putInt("epochYearOffset", 1200);
        tag.putLong("lifeEpochShift", 30L);
        tag.putBoolean("calendarInitialized", true);
        tag.putString("profileOverride", "townstead_calendar:serene");
        tag.put("villageBirths", new ListTag());
        return tag;
    }

    private Path write(String id, CompoundTag data) throws IOException {
        CompoundTag root = new CompoundTag();
        root.put("data", data);
        Path file = folder.resolve(id + ".dat");
        //? if >=1.21 {
        NbtIo.writeCompressed(root, file);
        //?} else {
        /*NbtIo.writeCompressed(root, file.toFile());
        *///?}
        return file;
    }

    private static WorldCalendarSavedData reload(WorldCalendarSavedData data) {
        //? if >=1.21 {
        return WorldCalendarSavedData.load(data.save(new CompoundTag(), null), null);
        //?} else {
        /*return WorldCalendarSavedData.load(data.save(new CompoundTag()));
        *///?}
    }

    private static boolean checked(WorldCalendarSavedData data) {
        //? if >=1.21 {
        return data.save(new CompoundTag(), null).getBoolean("legacyMigrationChecked");
        //?} else {
        /*return data.save(new CompoundTag()).getBoolean("legacyMigrationChecked");
        *///?}
    }

    @Test
    void importsTheDateAndLeavesTheOldFileAlone() throws IOException {
        Path file = write(WorldCalendarSavedData.LEGACY_TOWNSTEAD_FILE_ID, townsteadCalendar());
        byte[] before = Files.readAllBytes(file);

        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.importTownstead(folder);

        assertEquals(500L, data.worldDayCounter());
        assertEquals(1200, data.epochYearOffset());
        assertEquals(30L, data.lifeEpochShift());
        assertEquals(470L, data.lifeDay());
        assertEquals(CalendarCompat.sereneId(), data.activeProfileOverride());
        assertTrue(data.townsteadLayout());
        assertTrue(reload(data).townsteadLayout());
        assertTrue(checked(data));
        assertArrayEquals(before, Files.readAllBytes(file));
    }

    @Test
    void aWorldWithoutTownsteadUsesTheNewRules() {
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.importTownstead(folder);
        assertFalse(data.townsteadLayout());
        assertTrue(checked(data));
    }

    @Test
    void anUnreadableFileIsTriedAgainOnTheNextLoad() throws IOException {
        Files.write(folder.resolve(WorldCalendarSavedData.LEGACY_TOWNSTEAD_FILE_ID + ".dat"), new byte[]{1, 2, 3});
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.importTownstead(folder);
        data.markCalendarInitialized();
        assertFalse(checked(data));

        WorldCalendarSavedData next = reload(data);
        assertFalse(checked(next));
        write(WorldCalendarSavedData.LEGACY_TOWNSTEAD_FILE_ID, townsteadCalendar());
        next.importTownstead(folder);
        assertEquals(500L, next.worldDayCounter());
        assertTrue(checked(next));
    }

    @Test
    void aDateSetByHandStopsTheRetry() throws IOException {
        Files.write(folder.resolve(WorldCalendarSavedData.LEGACY_TOWNSTEAD_FILE_ID + ".dat"), new byte[]{1, 2, 3});
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.importTownstead(folder);
        data.cancelLegacyImport();
        assertTrue(checked(data));
    }

    @Test
    void importsStampsAsStickers() throws IOException {
        UUID id = UUID.randomUUID();
        CompoundTag stamp = new CompoundTag();
        stamp.putUUID("id", id);
        stamp.putUUID("by", UUID.randomUUID());
        stamp.putString("tex", "star");
        stamp.putInt("year", 1200);
        stamp.putInt("month", 3);
        stamp.putInt("day", 4);
        ListTag stamps = new ListTag();
        stamps.add(stamp);
        CompoundTag tag = new CompoundTag();
        tag.put("stamps", stamps);
        write(CalendarStickerSavedData.LEGACY_TOWNSTEAD_FILE_ID, tag);

        CalendarStickerSavedData data = new CalendarStickerSavedData();
        data.importLegacy(folder);
        assertEquals(1, data.all().size());
        assertEquals(3, data.get(id).monthIndex());
    }

    @Test
    void movingTheDateNeverAgesAnyone() {
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.relabelWorldDay(200L);
        assertEquals(200L, data.worldDayCounter());
        assertEquals(0L, data.worldDayCounter() - data.lifeEpochShift());
        data.relabelWorldDay(12L);
        assertEquals(12L, data.worldDayCounter());
        assertEquals(0L, data.worldDayCounter() - data.lifeEpochShift());
    }
}
