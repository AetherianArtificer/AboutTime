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

import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CalendarStickerSavedData extends SavedData {
    public static final String FILE_ID = "abouttime_calendar_stickers";
    public static final String LEGACY_ABOUTTIME_FILE_ID = "abouttime_calendar_stamps";
    public static final String LEGACY_TOWNSTEAD_FILE_ID = "townstead_calendar_stamps";
    public static final int MAX_STICKERS = 4096;
    public static final int MAX_CAPTION_LEN = 256;

    private final Map<UUID, CalendarSticker> stickers = new LinkedHashMap<>();
    private boolean legacyMigrationChecked = false;
    private boolean legacyMigrationTried = false;

    public CalendarStickerSavedData() {}

    public static CalendarStickerSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        //? if >=1.21 {
        CalendarStickerSavedData data = overworld.getDataStorage().computeIfAbsent(
                new Factory<>(CalendarStickerSavedData::new, CalendarStickerSavedData::load), FILE_ID);
        //?} else {
        /*CalendarStickerSavedData data = overworld.getDataStorage().computeIfAbsent(
                CalendarStickerSavedData::load, CalendarStickerSavedData::new, FILE_ID);
        *///?}
        if (!data.legacyMigrationChecked && !data.legacyMigrationTried) {
            data.importLegacy(LegacyCalendarMigration.dataFolder(server));
        }
        return data;
    }

    void importLegacy(Path dataFolder) {
        legacyMigrationTried = true;
        setDirty();
        for (String legacyId : new String[]{ LEGACY_ABOUTTIME_FILE_ID, LEGACY_TOWNSTEAD_FILE_ID }) {
            LegacyCalendarMigration.Result legacy = LegacyCalendarMigration.read(dataFolder, legacyId);
            if (legacy.failed()) return;
            int before = stickers.size();
            readStickers(legacy.tag());
            if (stickers.size() > before) {
                AboutTime.LOGGER.info("[Calendar] Migrated {} stickers from '{}'", stickers.size() - before, legacyId);
                break;
            }
        }
        legacyMigrationChecked = true;
    }

    //? if >=1.21 {
    public static CalendarStickerSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*public static CalendarStickerSavedData load(CompoundTag tag) {
    *///?}
        CalendarStickerSavedData data = new CalendarStickerSavedData();
        data.readStickers(tag);
        data.legacyMigrationChecked = tag.contains("legacyMigrationChecked")
                ? tag.getBoolean("legacyMigrationChecked") : !data.stickers.isEmpty();
        return data;
    }

    private void readStickers(CompoundTag tag) {
        String key = tag.contains("stickers", Tag.TAG_LIST) ? "stickers"
                : (tag.contains("stamps", Tag.TAG_LIST) ? "stamps" : null);
        if (key == null) return;
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            try {
                UUID id = e.getUUID("id");
                stickers.put(id, new CalendarSticker(id, e.getString("tex"), e.getString("src"), e.getString("caption"),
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
        for (CalendarSticker s : stickers.values()) {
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
        tag.put("stickers", list);
        return tag;
    }

    public Collection<CalendarSticker> all() { return stickers.values(); }
    @Nullable public CalendarSticker get(UUID id) { return stickers.get(id); }

    public boolean add(CalendarSticker sticker) {
        if (stickers.size() >= MAX_STICKERS && !stickers.containsKey(sticker.id())) return false;
        stickers.put(sticker.id(), sticker);
        setDirty();
        return true;
    }

    public void replace(CalendarSticker sticker) {
        if (stickers.containsKey(sticker.id())) { stickers.put(sticker.id(), sticker); setDirty(); }
    }

    public boolean remove(UUID id) {
        if (stickers.remove(id) == null) return false;
        setDirty();
        return true;
    }
}
