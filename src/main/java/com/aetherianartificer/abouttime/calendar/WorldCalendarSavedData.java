package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.compat.calendar.CalendarCompat;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class WorldCalendarSavedData extends SavedData {
    public static final String FILE_ID = "abouttime_world_calendar";
    public static final String LEGACY_TOWNSTEAD_FILE_ID = "townstead_world_calendar";
    public static final int DEFAULT_EPOCH_YEAR_OFFSET = 1000;
    private static final long MILLIS_PER_DAY = 86_400_000L;

    private long worldDayCounter = 0L;
    private long subDayResidueTicks = 0L;
    private long lastDayTimeSample = 0L;
    private boolean hasLastSample = false;
    private int epochYearOffset = DEFAULT_EPOCH_YEAR_OFFSET;
    private long lifeEpochShift = 0L;
    private boolean calendarInitialized = false;
    private int sereneCycleCount = 0;
    private int sereneLastDayOfYear = -1;
    private long lastRealMillisAtSave = 0L;
    private boolean hasLastRealMillis = false;
    private boolean realClockCatchupApplied = false;
    private boolean legacyMigrationChecked = false;
    @Nullable private String timeModeOverride = null;
    @Nullable private ResourceLocation activeProfileOverride = null;

    public WorldCalendarSavedData() {}

    public static WorldCalendarSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        //? if >=1.21 {
        WorldCalendarSavedData data = overworld.getDataStorage().computeIfAbsent(
                new Factory<>(WorldCalendarSavedData::new, WorldCalendarSavedData::load), FILE_ID);
        //?} else {
        /*WorldCalendarSavedData data = overworld.getDataStorage().computeIfAbsent(
                WorldCalendarSavedData::load, WorldCalendarSavedData::new, FILE_ID);
        *///?}
        if (!data.legacyMigrationChecked) {
            data.legacyMigrationChecked = true;
            if (!data.calendarInitialized) {
                CompoundTag legacy = LegacyCalendarMigration.readLegacyTag(overworld, LEGACY_TOWNSTEAD_FILE_ID);
                if (legacy != null) {
                    data.readFields(legacy);
                    data.activeProfileOverride = CalendarCompat.canonicalize(data.activeProfileOverride);
                    AboutTime.LOGGER.info("[Calendar] Migrated world calendar from '{}' (worldDay={}, epoch={})",
                            LEGACY_TOWNSTEAD_FILE_ID, data.worldDayCounter, data.epochYearOffset);
                }
            }
            data.setDirty();
        }
        return data;
    }

    //? if >=1.21 {
    public static WorldCalendarSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*public static WorldCalendarSavedData load(CompoundTag tag) {
    *///?}
        WorldCalendarSavedData data = new WorldCalendarSavedData();
        data.readFields(tag);
        data.legacyMigrationChecked = tag.getBoolean("legacyMigrationChecked") || data.calendarInitialized;
        return data;
    }

    private void readFields(CompoundTag tag) {
        if (tag.contains("worldDay")) worldDayCounter = tag.getLong("worldDay");
        if (tag.contains("residueTicks")) subDayResidueTicks = tag.getLong("residueTicks");
        if (tag.contains("lastSample")) lastDayTimeSample = tag.getLong("lastSample");
        if (tag.contains("hasSample")) hasLastSample = tag.getBoolean("hasSample");
        if (tag.contains("epochYearOffset")) epochYearOffset = tag.getInt("epochYearOffset");
        if (tag.contains("lifeEpochShift")) lifeEpochShift = tag.getLong("lifeEpochShift");
        if (tag.contains("calendarInitialized")) calendarInitialized = tag.getBoolean("calendarInitialized");
        if (tag.contains("sereneCycleCount")) sereneCycleCount = tag.getInt("sereneCycleCount");
        if (tag.contains("sereneLastDayOfYear")) sereneLastDayOfYear = tag.getInt("sereneLastDayOfYear");
        if (tag.contains("lastRealMillisAtSave")) lastRealMillisAtSave = tag.getLong("lastRealMillisAtSave");
        if (tag.contains("hasLastRealMillis")) hasLastRealMillis = tag.getBoolean("hasLastRealMillis");
        if (tag.contains("timeModeOverride")) {
            String s = tag.getString("timeModeOverride");
            if (!s.isBlank()) timeModeOverride = s;
        }
        if (tag.contains("profileOverride")) {
            ResourceLocation rl = DataPackLang.parseId(tag.getString("profileOverride"));
            if (rl != null) activeProfileOverride = rl;
        }
    }

    //? if >=1.21 {
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag) {
    *///?}
        tag.putLong("worldDay", worldDayCounter);
        tag.putLong("residueTicks", subDayResidueTicks);
        tag.putLong("lastSample", lastDayTimeSample);
        tag.putBoolean("hasSample", hasLastSample);
        tag.putInt("epochYearOffset", epochYearOffset);
        tag.putLong("lifeEpochShift", lifeEpochShift);
        tag.putBoolean("calendarInitialized", calendarInitialized);
        tag.putInt("sereneCycleCount", sereneCycleCount);
        tag.putInt("sereneLastDayOfYear", sereneLastDayOfYear);
        tag.putBoolean("legacyMigrationChecked", legacyMigrationChecked);
        lastRealMillisAtSave = System.currentTimeMillis();
        hasLastRealMillis = true;
        tag.putLong("lastRealMillisAtSave", lastRealMillisAtSave);
        tag.putBoolean("hasLastRealMillis", true);
        if (timeModeOverride != null) tag.putString("timeModeOverride", timeModeOverride);
        if (activeProfileOverride != null) tag.putString("profileOverride", activeProfileOverride.toString());
        return tag;
    }

    public long worldDayCounter() { return worldDayCounter; }
    public long subDayResidueTicks() { return subDayResidueTicks; }
    public boolean hasLastSample() { return hasLastSample; }
    public long lastDayTimeSample() { return lastDayTimeSample; }
    public int epochYearOffset() { return epochYearOffset; }
    public long lifeEpochShift() { return lifeEpochShift; }
    public boolean calendarInitialized() { return calendarInitialized; }
    public int sereneCycleCount() { return sereneCycleCount; }
    public int sereneLastDayOfYear() { return sereneLastDayOfYear; }
    @Nullable public ResourceLocation activeProfileOverride() { return activeProfileOverride; }
    @Nullable public String timeModeOverride() { return timeModeOverride; }
    public boolean realClockCatchupApplied() { return realClockCatchupApplied; }
    public void markRealClockCatchupApplied() { realClockCatchupApplied = true; }

    public void noteSereneDayOfYear(int dayOfYear) {
        if (dayOfYear < 0) return;
        if (sereneLastDayOfYear < 0) { sereneLastDayOfYear = dayOfYear; setDirty(); return; }
        boolean changed = false;
        if (dayOfYear < sereneLastDayOfYear) { sereneCycleCount++; changed = true; }
        if (dayOfYear != sereneLastDayOfYear) { sereneLastDayOfYear = dayOfYear; changed = true; }
        if (changed) setDirty();
    }

    public void setTimeModeOverride(@Nullable String mode) {
        if (!Objects.equals(timeModeOverride, mode)) { timeModeOverride = mode; setDirty(); }
    }

    public void markCalendarInitialized() {
        if (!calendarInitialized) { calendarInitialized = true; setDirty(); }
    }

    public void setEpochYearOffset(int offset) {
        if (epochYearOffset != offset) { epochYearOffset = offset; setDirty(); }
    }

    public void setLifeEpochShift(long shift) {
        if (lifeEpochShift != shift) { lifeEpochShift = shift; setDirty(); }
    }

    public void setActiveProfileOverride(@Nullable ResourceLocation id) {
        if (!Objects.equals(activeProfileOverride, id)) { activeProfileOverride = id; setDirty(); }
    }

    public void advance(long newSample, long deltaTicks, int daysAdvanced) {
        lastDayTimeSample = newSample;
        hasLastSample = true;
        subDayResidueTicks = Math.floorMod(subDayResidueTicks + deltaTicks, 24000L);
        if (daysAdvanced != 0) { worldDayCounter += daysAdvanced; setDirty(); }
    }

    public void primeSample(long sample) {
        if (!hasLastSample) { lastDayTimeSample = sample; hasLastSample = true; setDirty(); }
    }

    public void setWorldDayCounter(long day) {
        if (worldDayCounter != day) { worldDayCounter = day; setDirty(); }
    }

    public int applyRealClockCatchup() {
        if (!hasLastRealMillis) return 0;
        long elapsed = System.currentTimeMillis() - lastRealMillisAtSave;
        long days = elapsed > 0L ? elapsed / MILLIS_PER_DAY : 0L;
        if (days <= 0L) return 0;
        worldDayCounter += days;
        lastRealMillisAtSave += days * MILLIS_PER_DAY;
        setDirty();
        return (int) Math.min(days, Integer.MAX_VALUE);
    }
}
