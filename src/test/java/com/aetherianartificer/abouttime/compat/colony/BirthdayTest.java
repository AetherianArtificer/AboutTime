package com.aetherianartificer.abouttime.compat.colony;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BirthdayTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final BlockPos HOME = new BlockPos(100, 64, -20);

    @Test
    void survivesASave() {
        Birthday aged = new Birthday("Anna", -9000, 980, true, OVERWORLD, HOME);
        Birthday ageless = new Birthday("Ben", 12, Birthday.AGELESS, false, OVERWORLD, HOME);
        assertEquals(aged, Birthday.load(aged.save()));
        assertEquals(ageless, Birthday.load(ageless.save()));
    }

    @Test
    void onlyNeighboursLiveNear() {
        Birthday anna = new Birthday("Anna", 0, 980, false, OVERWORLD, HOME);
        assertTrue(anna.livesNear(OVERWORLD, new BlockPos(148, 70, -20)));
        assertFalse(anna.livesNear(OVERWORLD, new BlockPos(149, 70, -20)));
        assertFalse(anna.livesNear("minecraft:the_nether", HOME));
    }
}
