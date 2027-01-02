package com.aetherianartificer.abouttime.compat.colony;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Remembers birthdays, so calendars can show villagers who aren't loaded. */
final class BirthdaySavedData extends SavedData {
    private static final String FILE_ID = "abouttime_birthdays";

    private final Map<UUID, Birthday> birthdays = new LinkedHashMap<>();

    static BirthdaySavedData get(MinecraftServer server) {
        //? if >=1.21 {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(BirthdaySavedData::new, BirthdaySavedData::load), FILE_ID);
        //?} else {
        /*return server.overworld().getDataStorage().computeIfAbsent(BirthdaySavedData::load, BirthdaySavedData::new, FILE_ID);
        *///?}
    }

    //? if >=1.21 {
    private static BirthdaySavedData load(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*private static BirthdaySavedData load(CompoundTag tag) {
    *///?}
        BirthdaySavedData data = new BirthdaySavedData();
        CompoundTag in = tag.getCompound("birthdays");
        for (String key : in.getAllKeys()) {
            data.birthdays.put(UUID.fromString(key), Birthday.load(in.getCompound(key)));
        }
        return data;
    }

    //? if >=1.21 {
    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*@Override
    public CompoundTag save(CompoundTag tag) {
    *///?}
        CompoundTag out = new CompoundTag();
        birthdays.forEach((who, birthday) -> out.put(who.toString(), birthday.save()));
        tag.put("birthdays", out);
        return tag;
    }

    Map<UUID, Birthday> all() {
        return Collections.unmodifiableMap(birthdays);
    }

    void put(UUID who, Birthday birthday) {
        if (!birthday.equals(birthdays.put(who, birthday))) setDirty();
    }

    void remove(UUID who) {
        if (birthdays.remove(who) != null) setDirty();
    }
}
