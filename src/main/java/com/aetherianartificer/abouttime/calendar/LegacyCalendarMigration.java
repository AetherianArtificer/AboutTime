package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import net.minecraft.nbt.CompoundTag;
//? if >=1.21 {
import net.minecraft.nbt.NbtAccounter;
//?}
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads the files this calendar used to be saved in. They are read straight from disk because the game's
 * saved-data cache holds one object per file name, so reading through it would clash with the mod that owns the file.
 */
final class LegacyCalendarMigration {
    private LegacyCalendarMigration() {}

    /** {@code tag} is empty when the file is missing or could not be read; {@code failed} tells the two apart. */
    record Result(CompoundTag tag, boolean failed) {}

    static Path dataFolder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data");
    }

    static Result read(Path dataFolder, String fileId) {
        Path file = dataFolder.resolve(fileId + ".dat");
        if (!Files.exists(file)) return new Result(new CompoundTag(), false);
        try {
            //? if >=1.21 {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            //?} else {
            /*CompoundTag root = NbtIo.readCompressed(file.toFile());
            *///?}
            return new Result(root.getCompound("data"), false);
        } catch (Exception ex) {
            AboutTime.LOGGER.error("[Calendar] Could not read {}. It will be tried again the next time this world loads.",
                    file, ex);
            return new Result(new CompoundTag(), true);
        }
    }
}
