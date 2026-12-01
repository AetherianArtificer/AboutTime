package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

final class LegacyCalendarMigration {
    private LegacyCalendarMigration() {}

    // Reads legacy Townstead SavedData without marking it dirty so Townstead 0.9 can still migrate villageBirths.
    @Nullable
    static CompoundTag readLegacyTag(ServerLevel overworld, String legacyFileId) {
        try {
            //? if >=1.21 {
            ReadOnlyHolder holder = overworld.getDataStorage().get(
                    new SavedData.Factory<>(ReadOnlyHolder::new, (tag, p) -> new ReadOnlyHolder(tag.copy())),
                    legacyFileId);
            //?} else {
            /*ReadOnlyHolder holder = overworld.getDataStorage().get(
                    tag -> new ReadOnlyHolder(tag.copy()),
                    legacyFileId);
            *///?}
            return (holder == null || holder.tag == null || holder.tag.isEmpty()) ? null : holder.tag;
        } catch (Exception ex) {
            AboutTime.LOGGER.warn("[Calendar] Legacy migration check for '{}' skipped: {}", legacyFileId, ex.getMessage());
            return null;
        }
    }

    private static final class ReadOnlyHolder extends SavedData {
        final @Nullable CompoundTag tag;
        ReadOnlyHolder() { this.tag = null; }
        ReadOnlyHolder(CompoundTag tag) { this.tag = tag; }

        //? if >=1.21 {
        @Override
        public CompoundTag save(CompoundTag out, HolderLookup.Provider provider) {
            return tag != null ? tag.copy() : out;
        }
        //?} else {
        /*@Override
        public CompoundTag save(CompoundTag out) {
            return tag != null ? tag.copy() : out;
        }
        *///?}
    }
}
