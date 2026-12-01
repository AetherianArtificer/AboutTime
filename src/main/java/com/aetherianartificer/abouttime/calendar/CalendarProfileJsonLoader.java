package com.aetherianartificer.abouttime.calendar;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.data.AboutTimeSchema;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CalendarProfileJsonLoader extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(AboutTime.MOD_ID + "/CalendarProfileJsonLoader");
    private static final Gson GSON = new Gson();

    public CalendarProfileJsonLoader() {
        super(GSON, "calendar_profile");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> entries, ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<String, String> langIndex = DataPackLang.loadLangIndex(resourceManager,
                CalendarProfileJsonLoader::convertNamedPlaceholders);
        Map<ResourceLocation, CalendarProfile> parsed = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : entries.entrySet()) {
            ResourceLocation file = entry.getKey();
            try {
                CalendarProfile profile = parseProfile(file,
                        GsonHelper.convertToJsonObject(entry.getValue(), file.toString()), langIndex);
                if (profile != null) parsed.put(file, profile);
            } catch (Exception ex) {
                LOGGER.warn("Failed to parse calendar profile {}: {}", file, ex.getMessage());
            }
        }
        CalendarProfileRegistry.replaceAll(parsed);
        LeapEngine.clearCache();
        LOGGER.info("Loaded {} calendar profiles ({} sidecar lang entries)", parsed.size(), langIndex.size());
    }

    private static CalendarProfile parseProfile(ResourceLocation file, JsonObject obj, Map<String, String> langIndex) {
        AboutTimeSchema.validate(obj, "abouttime:calendar/v1", "townstead:calendar/v1");
        Component displayName = DataPackLang.parseComponent(obj.get("display_name"), file.toString(), langIndex);
        int daysPerWeek = GsonHelper.getAsInt(obj, "days_per_week", 7);
        if (daysPerWeek <= 0) return null;

        List<MonthDef> months = parseMonths(file, GsonHelper.getAsJsonArray(obj, "months"), langIndex);
        if (months == null || months.isEmpty()) return null;

        Component yearSuffix = obj.has("year_suffix")
                ? DataPackLang.parseComponent(obj.get("year_suffix"), file + ".year_suffix", langIndex) : null;
        List<WeekdayDef> weekdays = obj.has("weekdays")
                ? parseWeekdays(file, GsonHelper.getAsJsonArray(obj, "weekdays"), daysPerWeek, langIndex) : null;
        if (obj.has("weekdays") && weekdays == null) return null;

        List<Era> eras = obj.has("eras")
                ? parseEras(file, GsonHelper.getAsJsonArray(obj, "eras"), langIndex) : null;
        Map<CalendarDateFormatter.Style, Component> formats = obj.has("formats")
                ? parseFormats(file, GsonHelper.getAsJsonObject(obj, "formats"), langIndex) : null;
        List<LeapRule> leapRules = obj.has("leap_rules")
                ? LeapRuleJsonParser.parseList(GsonHelper.getAsJsonArray(obj, "leap_rules"), file.toString(), months.size(), langIndex)
                : null;
        if (leapRules != null && leapRules.isEmpty()) leapRules = null;

        return new CalendarProfile(file, displayName, daysPerWeek, months, yearSuffix, weekdays, eras, formats, leapRules);
    }

    private static List<MonthDef> parseMonths(ResourceLocation file, JsonArray arr, Map<String, String> langIndex) {
        List<MonthDef> months = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            JsonObject mo = GsonHelper.convertToJsonObject(arr.get(i), file + ".months[" + i + "]");
            int days = GsonHelper.getAsInt(mo, "days");
            if (days <= 0) return null;
            months.add(new MonthDef(DataPackLang.parseComponent(mo.get("common_name"), file + ".months[" + i + "]", langIndex), days));
        }
        return months;
    }

    private static List<WeekdayDef> parseWeekdays(ResourceLocation file, JsonArray arr, int dpw, Map<String, String> langIndex) {
        if (arr.size() != dpw) return null;
        List<WeekdayDef> out = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            JsonObject wo = GsonHelper.convertToJsonObject(arr.get(i), file + ".weekdays[" + i + "]");
            Component longName = DataPackLang.parseComponent(wo.get("long"), file + ".weekdays[" + i + "].long", langIndex);
            Component shortName = wo.has("short")
                    ? DataPackLang.parseComponent(wo.get("short"), file + ".weekdays[" + i + "].short", langIndex)
                    : longName;
            out.add(new WeekdayDef(longName, shortName));
        }
        return out;
    }

    private static List<Era> parseEras(ResourceLocation file, JsonArray arr, Map<String, String> langIndex) {
        List<Era> eras = new ArrayList<>(arr.size());
        for (int i = 0; i < arr.size(); i++) {
            JsonObject eo = GsonHelper.convertToJsonObject(arr.get(i), file + ".eras[" + i + "]");
            Component name = DataPackLang.parseComponent(eo.get("name"), file + ".eras[" + i + "].name", langIndex);
            int startYear = GsonHelper.getAsInt(eo, "start_year");
            int first = GsonHelper.getAsInt(eo, "first_year_displayed_as", 1);
            Era.Direction dir = "descending".equalsIgnoreCase(GsonHelper.getAsString(eo, "direction", "ascending"))
                    ? Era.Direction.DESCENDING : Era.Direction.ASCENDING;
            eras.add(new Era(name, startYear, first, dir));
        }
        return eras;
    }

    private static Map<CalendarDateFormatter.Style, Component> parseFormats(ResourceLocation file, JsonObject fmtObj,
                                                                          Map<String, String> langIndex) {
        Map<CalendarDateFormatter.Style, Component> formats = new EnumMap<>(CalendarDateFormatter.Style.class);
        for (Map.Entry<String, JsonElement> fe : fmtObj.entrySet()) {
            CalendarDateFormatter.Style style = CalendarDateFormatter.Style.byJsonKey(fe.getKey());
            if (style != null) {
                formats.put(style, DataPackLang.parseComponent(fe.getValue(), file + ".formats." + fe.getKey(), langIndex));
            }
        }
        return formats.isEmpty() ? null : formats;
    }

    static String convertNamedPlaceholders(String s) {
        if (s == null || s.indexOf('{') < 0) return s;
        return s.replace("{day}", "%1$s")
                .replace("{month}", "%2$s")
                .replace("{year}", "%3$s")
                .replace("{weekday}", "%4$s")
                .replace("{era}", "%5$s")
                .replace("{month_index}", "%6$s");
    }
}
