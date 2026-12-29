package com.aetherianartificer.abouttime.shift;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShiftSavedData extends SavedData {
    private static final String FILE_ID = "abouttime_shifts";

    private final Map<UUID, int[]> days = new HashMap<>();
    private final ShiftBoards boards = new ShiftBoards();

    public static ShiftSavedData get(MinecraftServer server) {
        //? if >=1.21 {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(ShiftSavedData::new, ShiftSavedData::load), FILE_ID);
        //?} else {
        /*return server.overworld().getDataStorage().computeIfAbsent(ShiftSavedData::load, ShiftSavedData::new, FILE_ID);
        *///?}
    }

    //? if >=1.21 {
    private static ShiftSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
    //?} else {
    /*private static ShiftSavedData load(CompoundTag tag) {
    *///?}
        ShiftSavedData data = new ShiftSavedData();
        CompoundTag days = tag.getCompound("days");
        for (String key : days.getAllKeys()) {
            int[] hours = days.getIntArray(key);
            if (Shifts.valid(hours)) data.days.put(UUID.fromString(key), hours);
        }
        data.boards.load(tag.getCompound("boards"));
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
        days.forEach((who, hours) -> out.putIntArray(who.toString(), hours));
        tag.put("days", out);
        tag.put("boards", boards.save());
        return tag;
    }

    /** Call {@link #setDirty()} after changing them. */
    ShiftBoards boards() {
        return boards;
    }

    Map<UUID, int[]> all() {
        return Collections.unmodifiableMap(days);
    }

    @Nullable
    public int[] get(UUID who) {
        return days.get(who);
    }

    void put(UUID who, int[] hours) {
        days.put(who, hours.clone());
        setDirty();
    }

    boolean remove(UUID who) {
        if (days.remove(who) == null) return false;
        setDirty();
        return true;
    }
}
