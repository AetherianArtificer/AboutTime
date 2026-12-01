package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CalendarStampSavedData extends SavedData {
    public static final String FILE_ID = "abouttime_calendar_stamps";
    public static final String LEGACY_TOWNSTEAD_FILE_ID = "townstead_calendar_stamps";
    public static final int MAX_STAMPS = 4096;
    public static final int MAX_CAPTION_LEN = 256;

    private final Map<UUID, CalendarStamp> stamps = new LinkedHashMap<>();
    private boolean legacyMigrationChecked = false;

    public CalendarStampSavedData() {}

    public static CalendarStampSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        //? if >=1.21 {
        CalendarStampSavedData data = overworld.getDataStorage().computeIfAbsent(
                new Factory<>(CalendarStampSavedData::new, CalendarStampSavedData::load), FILE_ID);
        //?} else {
        /*CalendarStampSavedData data = overworld.getDataStorage().computeIfAbsent(
                CalendarStampSavedData::load, CalendarStampSavedData::new, FILE_ID);
        *///?}
        if (!data.legacyMigrationChecked) {
            data.legacyMigrationChecked = true;
            if (data.stamps.isEmpty()) {
                CompoundTag legacy = LegacyCalendarMigration.readLegacyTag(overworld, LEGACY_TOWNSTEAD_FILE_ID);
                if (legacy != null) {
                    data.readStamps(legacy);
                    if (!data.stamps.isEmpty()) {
                        AboutTime.LOGGER.info("[Calendar] Migrated {} stamps from '{}'",
                                data.stamps.size(), LEGACY_TOWNSTEAD_FILE_ID);
                    }
                }
            }
            data.setDirty();
        }
        return data;
    }

    //? if >=1.21 {
    public static CalendarStampSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*public static CalendarStampSavedData load(CompoundTag tag) {
    *///?}
        CalendarStampSavedData data = new CalendarStampSavedData();
        data.readStamps(tag);
        data.legacyMigrationChecked = tag.getBoolean("legacyMigrationChecked") || !data.stamps.isEmpty();
        return data;
    }

    private void readStamps(CompoundTag tag) {
        if (!tag.contains("stamps", Tag.TAG_LIST)) return;
        ListTag list = tag.getList("stamps", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            try {
                UUID id = e.getUUID("id");
                stamps.put(id, new CalendarStamp(id, e.getString("tex"), e.getString("src"), e.getString("caption"),
                        e.getInt("year"), e.getInt("month"), e.getInt("day"),
                        e.getFloat("offX"), e.getFloat("offY"), e.getUUID("by"), e.getBoolean("public")));
            } catch (Exception ignored) {}
        }
    }

    //? if >=1.21 {
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag) {
    *///?}
        tag.putBoolean("legacyMigrationChecked", legacyMigrationChecked);
        ListTag list = new ListTag();
        for (CalendarStamp s : stamps.values()) {
            CompoundTag e = new CompoundTag();
            e.putUUID("id", s.id());
            e.putString("tex", s.textureId());
            e.putString("src", s.sourcePack());
            e.putString("caption", s.caption());
            e.putInt("year", s.year());
            e.putInt("month", s.monthIndex());
            e.putInt("day", s.dayOfMonth());
            e.putFloat("offX", s.offX());
            e.putFloat("offY", s.offY());
            e.putUUID("by", s.placedBy());
            e.putBoolean("public", s.isPublic());
            list.add(e);
        }
        tag.put("stamps", list);
        return tag;
    }

    public Collection<CalendarStamp> all() { return stamps.values(); }
    @Nullable public CalendarStamp get(UUID id) { return stamps.get(id); }

    public boolean add(CalendarStamp stamp) {
        if (stamps.size() >= MAX_STAMPS && !stamps.containsKey(stamp.id())) return false;
        stamps.put(stamp.id(), stamp);
        setDirty();
        return true;
    }

    public void replace(CalendarStamp stamp) {
        if (stamps.containsKey(stamp.id())) { stamps.put(stamp.id(), stamp); setDirty(); }
    }

    public boolean remove(UUID id) {
        if (stamps.remove(id) == null) return false;
        setDirty();
        return true;
    }
}
