package com.aetherianartificer.abouttime.compat.colony;

import com.aetherianartificer.abouttime.shift.ShiftBoards;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** {@code bornYear} is the year their apparent age counts from. {@code townsfolk} have a village that lists its residents. */
record Birthday(String name, long lifeDay, int bornYear, boolean townsfolk, String dimension, BlockPos home) {
    static final int AGELESS = Integer.MIN_VALUE;

    boolean livesNear(String dimension, BlockPos pos) {
        return dimension.equals(this.dimension)
                && Math.abs(pos.getX() - home.getX()) <= ShiftBoards.REACH
                && Math.abs(pos.getZ() - home.getZ()) <= ShiftBoards.REACH
                && Math.abs(pos.getY() - home.getY()) <= ShiftBoards.REACH_UP;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.putLong("day", lifeDay);
        if (bornYear != AGELESS) tag.putInt("year", bornYear);
        tag.putBoolean("townsfolk", townsfolk);
        tag.putString("dimension", dimension);
        tag.putLong("home", home.asLong());
        return tag;
    }

    static Birthday load(CompoundTag tag) {
        return new Birthday(tag.getString("name"), tag.getLong("day"),
                tag.contains("year") ? tag.getInt("year") : AGELESS, tag.getBoolean("townsfolk"),
                tag.getString("dimension"), BlockPos.of(tag.getLong("home")));
    }
}
