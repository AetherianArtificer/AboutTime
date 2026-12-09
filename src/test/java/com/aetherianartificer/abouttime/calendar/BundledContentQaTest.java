package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.DateDetectorBlock;
import com.aetherianartificer.abouttime.block.HourglassBlockEntity;
import com.aetherianartificer.abouttime.data.AboutTimeSchema;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.time.MoonPhase;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BundledContentQaTest {

    private static Path locateResourcesRoot() {
        Path direct = Path.of("src/main/resources");
        if (Files.isRegularFile(direct.resolve("data/abouttime/lang/en_us.json"))) return direct;
        return Path.of("../../src/main/resources");
    }

    @Test
    void allBundledCalendarProfilesParseAndSplitCleanly() throws Exception {
        Path resRoot = locateResourcesRoot();
        Path langPath = resRoot.resolve("data/abouttime/lang/en_us.json");
        JsonObject langObj = JsonParser.parseString(Files.readString(langPath, StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, String> langIndex = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : langObj.entrySet()) {
            langIndex.put(e.getKey(), e.getValue().getAsString());
        }

        Path profilesDir = resRoot.resolve("data/abouttime/calendar_profile");
        List<Path> files;
        try (var stream = Files.list(profilesDir)) {
            files = stream.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
        assertTrue(files.size() >= 20, "Expected at least 20 bundled calendar profiles, found " + files.size());

        long[] testWorldDays = { -500L, -1L, 0L, 1L, 59L, 365L, 1461L, 5000L };
        for (Path file : files) {
            String baseName = file.getFileName().toString().replace(".json", "");
            ResourceLocation id = DataPackLang.rl("abouttime", baseName);
            JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();

            CalendarProfile profile = CalendarProfileJsonLoader.parseProfile(id, obj, langIndex);
            assertNotNull(profile, "Failed parsing profile " + baseName);
            assertFalse(profile.months().isEmpty(), baseName + " has no months");
            assertTrue(profile.daysPerWeek() > 0, baseName + " has invalid daysPerWeek");
            assertTrue(profile.daysPerYear() > 0, baseName + " has invalid daysPerYear");
            if (profile.weekdays() != null) {
                assertEquals(profile.daysPerWeek(), profile.weekdays().size(), baseName + " weekday size mismatch");
            }

            // Exercise leap engine over a 25-year window and multiple worldDay values
            for (int y = 2000; y <= 2024; y++) {
                LeapEngine.YearLayout layout = LeapEngine.layoutForYear(profile.months(), profile.leapRules(), y);
                assertTrue(layout.daysPerYear() > 0, baseName + " year " + y + " daysPerYear <= 0");
                assertFalse(layout.months().isEmpty(), baseName + " year " + y + " months empty");
            }
            for (long wd : testWorldDays) {
                LeapEngine.Split split = LeapEngine.splitWorldDay(profile.months(), profile.leapRules(), wd, 1000);
                assertTrue(split.monthIndex() >= 1, baseName + " split month < 1 for wd=" + wd);
                assertTrue(split.dayOfMonth() >= 1, baseName + " split day < 1 for wd=" + wd);
            }
        }
    }

    @Test
    void noDefaultBundledHolidaysAndEventSchemaStillValidates() throws Exception {
        Path eventsDir = locateResourcesRoot().resolve("data/abouttime/calendar_event");
        if (Files.exists(eventsDir)) {
            try (var stream = Files.list(eventsDir)) {
                List<Path> files = stream.filter(p -> p.toString().endsWith(".json")).toList();
                assertTrue(files.isEmpty(), "Expected no default bundled calendar_event JSONs, found: " + files);
            }
        }
        String sampleDatapackEvent = """
                {
                  "schema": "abouttime:calendar_event/v1",
                  "title": { "literal": "Lantern Night" },
                  "description": { "literal": "Custom datapack holiday." },
                  "category": "holiday",
                  "color": "#FFB84D",
                  "notify_on_rollover": true,
                  "when": { "type": "fixed_date", "month": 1, "day": 1 }
                }
                """;
        JsonObject obj = JsonParser.parseString(sampleDatapackEvent).getAsJsonObject();
        AboutTimeSchema.validate(obj, "abouttime:calendar_event/v1");
        assertTrue(obj.has("title"));
        assertTrue(obj.has("when"));
    }

    @Test
    void moonPhaseAndRedstoneGadgetContracts() {
        assertEquals(MoonPhase.FULL_MOON, MoonPhase.forDay(0));
        assertEquals(15, MoonPhase.FULL_MOON.redstonePower());
        assertEquals(MoonPhase.NEW_MOON, MoonPhase.forDay(4));
        assertEquals(0, MoonPhase.NEW_MOON.redstonePower());
        assertEquals(MoonPhase.WAXING_GIBBOUS, MoonPhase.forDay(-1));

        DateDetectorBlock.Mode m = DateDetectorBlock.Mode.HOLIDAY;
        for (int i = 0; i < DateDetectorBlock.Mode.values().length; i++) {
            m = m.next();
        }
        assertEquals(DateDetectorBlock.Mode.HOLIDAY, m);
        assertEquals(19, CalendarFrames.CREATIVE_PRESETS.size());
        assertTrue(CalendarFrames.isDefault(CalendarFrames.DEFAULT_FRAME));
        assertEquals("brass", CalendarFrames.extractIngotMaterial("brass_ingot"));
        assertEquals("osmium", CalendarFrames.extractIngotMaterial("ingot_osmium"));
        assertEquals(null, CalendarFrames.extractIngotMaterial("oak_planks"));
        assertTrue(HourglassBlockEntity.PRESET_TICKS.length >= 6);
        assertEquals(HourglassBlockEntity.RedstoneMode.COUNTER, HourglassBlockEntity.RedstoneMode.COUNTDOWN.toggle());
        assertEquals(HourglassBlockEntity.RedstoneMode.COUNTDOWN, HourglassBlockEntity.RedstoneMode.COUNTER.toggle());
        assertEquals("bronze", com.aetherianartificer.abouttime.block.HourglassStyle.extractMetalMaterial("bronze_nugget"));
        assertEquals("netherite", com.aetherianartificer.abouttime.block.HourglassStyle.extractMetalMaterial("netherite_scrap"));
        var hgNbt = new net.minecraft.nbt.CompoundTag();
        var hgStyle = new com.aetherianartificer.abouttime.block.HourglassStyle(
                DataPackLang.rl("minecraft", "iron_block"),
                DataPackLang.rl("minecraft", "red_sand"));
        hgStyle.saveToTag(hgNbt);
        assertEquals(hgStyle, com.aetherianartificer.abouttime.block.HourglassStyle.loadFromTag(hgNbt));
    }

    @Test
    void calendarFrameTagFilesAreValid() throws Exception {
        Path tagsDir = locateResourcesRoot().resolve("data/abouttime/tags/item");
        for (String name : List.of("calendar_frame_woods.json", "calendar_frame_metals.json",
                "calendar_frame_stones.json", "calendar_frames.json",
                "hourglass_metals.json", "hourglass_sands.json", "hourglass_glass.json",
                "calendar_paper_linen.json", "calendar_paper_aged.json",
                "calendar_paper_chalkboard.json", "calendar_paper_blueprint.json",
                "calendar_paper_botanical.json", "calendar_paper_festive.json")) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(tagsDir.resolve(name), StandardCharsets.UTF_8)).getAsJsonObject();
            assertTrue(obj.has("values") && obj.getAsJsonArray("values").size() > 0, name + " empty");
        }
        assertEquals(7, com.aetherianartificer.abouttime.block.CalendarPaper.values().length);
        assertEquals(3, com.aetherianartificer.abouttime.block.CalendarDisplayLayout.values().length);
        assertEquals(com.aetherianartificer.abouttime.block.CalendarPaper.CHALKBOARD,
                com.aetherianartificer.abouttime.block.CalendarPaper.byName("chalkboard"));
        assertEquals(com.aetherianartificer.abouttime.block.CalendarPaper.FESTIVE,
                com.aetherianartificer.abouttime.block.CalendarPaper.byName("festive"));
        assertEquals(com.aetherianartificer.abouttime.block.CalendarDisplayLayout.MINIMAL,
                com.aetherianartificer.abouttime.block.CalendarDisplayLayout.byName("minimal"));
        //? if >=1.21 {
        var nbt = new net.minecraft.nbt.CompoundTag();
        var styled = com.aetherianartificer.abouttime.block.CalendarStyle.DEFAULT
                .withPaper(com.aetherianartificer.abouttime.block.CalendarPaper.CHALKBOARD)
                .withBannerColor(net.minecraft.world.item.DyeColor.PURPLE)
                .withLayout(com.aetherianartificer.abouttime.block.CalendarDisplayLayout.WITH_WEEKDAY)
                .withGlowing(true)
                .withGoldInk(true);
        styled.saveToTag(nbt);
        assertEquals(styled, com.aetherianartificer.abouttime.block.CalendarStyle.loadFromTag(nbt));
        //?}
    }
}
