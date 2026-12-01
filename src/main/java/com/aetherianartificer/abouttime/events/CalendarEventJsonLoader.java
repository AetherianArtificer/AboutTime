package com.aetherianartificer.abouttime.events;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.data.AboutTimeSchema;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class CalendarEventJsonLoader extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(AboutTime.MOD_ID + "/CalendarEventJsonLoader");
    private static final Gson GSON = new Gson();
    private static final String DIRECTORY = "calendar_event";

    public CalendarEventJsonLoader() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<String, String> langIndex = DataPackLang.loadLangIndex(resourceManager);
        Map<ResourceLocation, CalendarEventDef> parsed = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
            ResourceLocation id = entry.getKey();
            try {
                JsonObject obj = GsonHelper.convertToJsonObject(entry.getValue(), id.toString());
                AboutTimeSchema.validate(obj, "abouttime:calendar_event/v1");
                Component title = DataPackLang.parseComponent(obj.get("title"), id.toString(), langIndex);
                Component desc = obj.has("description")
                        ? DataPackLang.parseComponent(obj.get("description"), "", langIndex)
                        : Component.empty();
                String category = GsonHelper.getAsString(obj, "category", "holiday").toLowerCase(Locale.ROOT);
                String icon = GsonHelper.getAsString(obj, "icon", "");
                int color = parseColor(obj, defaultColorFor(category));
                ResourceLocation profileFilter = obj.has("profile")
                        ? DataPackLang.parseId(GsonHelper.getAsString(obj, "profile")) : null;
                boolean notify = GsonHelper.getAsBoolean(obj, "notify_on_rollover", false);
                CalendarEventDef.RecurrenceRule rule = parseRule(GsonHelper.getAsJsonObject(obj, "when"));
                parsed.put(id, new CalendarEventDef(id, title, desc, category, icon, color, profileFilter, notify, rule));
            } catch (Exception ex) {
                LOGGER.warn("Failed to parse calendar_event {}: {}", id, ex.getMessage());
            }
        }
        CalendarEventRegistry.replaceAll(parsed);
        LOGGER.info("Loaded {} data-driven calendar events", parsed.size());
    }

    private static CalendarEventDef.RecurrenceRule parseRule(JsonObject when) {
        String type = GsonHelper.getAsString(when, "type", "fixed_date").toLowerCase(Locale.ROOT);
        return switch (type) {
            case "fixed_date" -> {
                Integer year = when.has("year") ? GsonHelper.getAsInt(when, "year") : null;
                int month = GsonHelper.getAsInt(when, "month");
                int day = GsonHelper.getAsInt(when, "day");
                yield new CalendarEventDef.FixedDate(year, month, day);
            }
            case "nth_weekday" -> {
                int month = GsonHelper.getAsInt(when, "month");
                int weekday = GsonHelper.getAsInt(when, "weekday");
                int nth = GsonHelper.getAsInt(when, "nth");
                yield new CalendarEventDef.NthWeekday(month, weekday, nth);
            }
            case "intercalary" -> {
                Integer month = when.has("month") ? GsonHelper.getAsInt(when, "month") : null;
                yield new CalendarEventDef.Intercalary(month);
            }
            case "season_day" -> {
                Season season = Season.valueOf(GsonHelper.getAsString(when, "season").trim().toUpperCase(Locale.ROOT));
                String pos = when.has("position") ? GsonHelper.getAsString(when, "position") : null;
                Integer dayOfSeason = when.has("day_of_season") ? GsonHelper.getAsInt(when, "day_of_season") : null;
                yield new CalendarEventDef.SeasonDay(season, pos, dayOfSeason);
            }
            default -> throw new IllegalArgumentException("Unknown calendar_event recurrence type: " + type);
        };
    }

    private static int parseColor(JsonObject obj, int fallback) {
        if (!obj.has("color")) return fallback;
        JsonElement el = obj.get("color");
        if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
            return el.getAsInt();
        }
        String s = el.getAsString().trim();
        if (s.startsWith("#")) s = s.substring(1);
        else if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        long parsed = Long.parseLong(s, 16);
        if (s.length() <= 6) parsed |= 0xFF000000L;
        return (int) parsed;
    }

    public static int defaultColorFor(String category) {
        return switch (category) {
            case "birthday" -> 0xFFE86A92;
            case "festival" -> 0xFFE09F3E;
            case "market" -> 0xFF4EA865;
            case "colony" -> 0xFF4A90E2;
            case "anniversary" -> 0xFFD65A5A;
            case "reminder" -> 0xFF9B72CF;
            default -> 0xFFD4A017;
        };
    }
}
