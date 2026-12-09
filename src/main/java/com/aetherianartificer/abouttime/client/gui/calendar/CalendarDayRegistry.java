package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.calendar.CalendarClientStore;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.calendar.Season;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.events.CalendarMarkersClientStore;
import com.aetherianartificer.abouttime.switchboard.AboutTimeSettings;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.LunarEvents;
import com.aetherianartificer.abouttime.time.MoonPhase;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Extensible client-side UI registry for calendar day events:
 * - Category priorities, display labels, and default accent colors
 * - Custom pixel-art badges for holidays, lunar events, Townstead milestones, and seasons
 * - Automatic item-sprite rendering for custom datapack/addon marker icons
 * - Sub-season / solar-term phase resolution for seasonal calendar layouts
 */
public final class CalendarDayRegistry {

    public record CategoryMeta(String id, String langKey, String fallback, int priority, int defaultColor) {
        public Component displayName() {
            return Component.translatableWithFallback(langKey, fallback);
        }
    }

    public record RowPhase(int startRow, int endRow, String shortLabel, Component fullName, int accentColor, int rowTint) {}

    private static final ResourceLocation BADGES_TEX = DataPackLang.rl("abouttime", "textures/gui/calendar_badges.png");
    private static final int BADGE_TILE = 12;
    private static final int BADGE_SHEET_W = 192;
    private static final int BADGE_SHEET_H = 12;

    private static final int ICON_SPRING_BLOSSOM = 0;
    private static final int ICON_SUMMER_SUN = 1;
    private static final int ICON_AUTUMN_LEAF = 2;
    private static final int ICON_WINTER_SNOWFLAKE = 3;
    private static final int ICON_NEW_YEAR_STAR = 4;
    private static final int ICON_SOLSTICE_LANTERN = 5;
    private static final int ICON_BIRTHDAY_CAKE = 6;
    private static final int ICON_ANNIVERSARY_HEART = 7;
    private static final int ICON_VILLAGE_BANNER = 8;
    private static final int ICON_CHRONICLE_SCROLL = 9;
    private static final int ICON_LUNAR_BLOOD = 10;
    private static final int ICON_LUNAR_BLUE = 11;
    private static final int ICON_LUNAR_HARVEST = 12;
    private static final int ICON_LUNAR_SUPER = 13;
    private static final int ICON_WEREWOLF_MOON = 14;
    private static final int ICON_CUSTOM_SEAL = 15;

    private static final Map<String, CategoryMeta> CATEGORIES = new LinkedHashMap<>();

    static {
        registerCategory("festival",     "gui.abouttime.category.festival",     "Holidays",     10, 0xFFE6A832);
        registerCategory("holiday",      "gui.abouttime.category.holiday",      "Holidays",     10, 0xFFE6A832);
        registerCategory("lunar",        "gui.abouttime.category.lunar",        "Lunar",        20, 0xFF8AA8E0);
        registerCategory("birthday",     "gui.abouttime.category.birthday",     "Birthdays",    30, 0xFFE882A4);
        registerCategory("anniversary",  "gui.abouttime.category.anniversary",  "Anniversaries",32, 0xFFE882A4);
        registerCategory("founders_day", "gui.abouttime.category.founders_day", "Village",      35, 0xFFE6B44C);
        registerCategory("chronicle",    "gui.abouttime.category.chronicle",    "Chronicles",   40, 0xFF9FB7D4);
        registerCategory("season",       "gui.abouttime.category.season",       "Seasons",      50, 0xFF6BBF59);
        registerCategory("solar_term",   "gui.abouttime.category.solar_term",   "Solar Terms",  50, 0xFF6BBF59);
        registerCategory("custom",       "gui.abouttime.category.custom",       "Events",       60, 0xFFB89660);
    }

    private CalendarDayRegistry() {}

    public static void registerCategory(String id, String langKey, String fallback, int priority, int defaultColor) {
        if (id == null || id.isBlank()) return;
        String key = id.trim().toLowerCase(Locale.ROOT);
        CATEGORIES.put(key, new CategoryMeta(key, langKey, fallback, priority, defaultColor));
    }

    public static CategoryMeta categoryMeta(@Nullable String rawCategory) {
        String key = normalizeCategory(rawCategory);
        CategoryMeta meta = CATEGORIES.get(key);
        if (meta != null) return meta;
        String pretty = prettify(key);
        return new CategoryMeta(key, "gui.abouttime.category." + key, pretty, 60, 0xFFB89660);
    }

    public static String normalizeCategory(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return "custom";
        String k = raw.trim().toLowerCase(Locale.ROOT);
        if ("holiday".equals(k)) return "festival";
        return k;
    }

    public static List<CalendarMarker> sortByPriority(List<CalendarMarker> input) {
        if (input == null || input.size() <= 1) return input == null ? List.of() : input;
        List<CalendarMarker> copy = new ArrayList<>(input);
        copy.sort(Comparator
                .comparingInt((CalendarMarker m) -> categoryMeta(m.category()).priority())
                .thenComparing(m -> m.titleComponent().getString(), String.CASE_INSENSITIVE_ORDER));
        return copy;
    }

    /** Returns the highest-priority lunar marker on this day, if any. */
    @Nullable
    public static CalendarMarker findLunarMarker(List<CalendarMarker> markers) {
        if (markers == null || markers.isEmpty()) return null;
        for (CalendarMarker m : markers) {
            if ("lunar".equals(normalizeCategory(m.category()))) return m;
        }
        return null;
    }

    private static volatile long cachedTodayMarkersRev = -1L;
    private static volatile int cachedTodayY, cachedTodayM, cachedTodayD;
    private static volatile @Nullable String cachedTodayLunarId;
    private static volatile List<CalendarMarker> cachedTodayMerged = List.of();

    /**
     * Returns priority-sorted markers for a calendar day, automatically augmenting Today with
     * any currently active live LunarEvent (e.g. Blood Moon or Bad Moon Rising) when moon phases
     * are enabled and forecasts didn't already supply a lunar marker for Today.
     */
    public static List<CalendarMarker> resolvedMarkersForDay(@Nullable CalendarClientStore.Snapshot snap,
                                                           int year, int month, int day) {
        // CalendarMarkersClientStore.forDay() already returns an immutable priority-sorted list.
        List<CalendarMarker> base = CalendarMarkersClientStore.forDay(year, month, day);
        boolean isToday = snap != null && year == snap.year() && month == snap.monthIndex() && day == snap.dayOfMonth();
        if (isToday && AboutTimeSettings.showMoonPhases() && findLunarMarker(base) == null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
                LunarEvent active = LunarEvents.active(mc.level).orElse(null);
                if (active != null) {
                    long rev = CalendarMarkersClientStore.revision();
                    if (cachedTodayMarkersRev == rev
                            && cachedTodayY == year && cachedTodayM == month && cachedTodayD == day
                            && active.id().equals(cachedTodayLunarId)) {
                        return cachedTodayMerged;
                    }
                    List<CalendarMarker> merged = new ArrayList<>(base.size() + 1);
                    merged.addAll(base);
                    merged.add(CalendarMarker.fromComponents(
                            "lunar:active:" + active.id(),
                            "abouttime:lunar_active",
                            "lunar",
                            active.title(),
                            active.description(),
                            "",
                            active.color(),
                            year, month, day,
                            false
                    ));
                    List<CalendarMarker> sorted = List.copyOf(sortByPriority(merged));
                    cachedTodayMerged = sorted;
                    cachedTodayLunarId = active.id();
                    cachedTodayY = year;
                    cachedTodayM = month;
                    cachedTodayD = day;
                    cachedTodayMarkersRev = rev;
                    return sorted;
                }
            }
        }
        return base;
    }

    /**
     * Draws the cell's top-right moon slot: normal 8x8 moon phase on ordinary nights, or our crisp
     * 12x12 pixel-art lunar event icon (Blood/Blue/Harvest/Super Moon or Howling Wolf Moon) with a
     * subtle glow directly replacing the phase icon on special lunar nights so there is no duplication.
     */
    public static void drawMoonCellIcon(GuiGraphics g, MoonPhase phase, @Nullable CalendarMarker lunarMarker, int cellX, int cellY, int cellSize) {
        if (lunarMarker != null) {
            int bx = cellX + cellSize - 14;
            int by = cellY + 2;
            int rgb = lunarMarker.color() & 0x00FFFFFF;
            if (rgb != 0) {
                g.fill(bx + 1, by, bx + 11, by + 12, 0x30000000 | rgb);
                g.fill(bx, by + 1, bx + 12, by + 11, 0x30000000 | rgb);
            }
            drawBadge(g, lunarMarker, bx, by, 12);
            return;
        }
        if (phase != null) {
            CalendarTheme.drawMoonIcon(g, phase, cellX + cellSize - 10, cellY + 3);
        }
    }

    /**
     * Draws a crisp 12x12 (or scaled) pixel-art badge for any CalendarMarker from {@code calendar_badges.png},
     * real item sprites when a custom icon is provided, or a color-tinted faceted diamond seal fallback.
     */
    public static void drawBadge(GuiGraphics g, CalendarMarker marker, int x, int y, int size) {
        if (marker == null) return;
        String id = marker.id() == null ? "" : marker.id().toLowerCase(Locale.ROOT);
        String cat = normalizeCategory(marker.category());
        int rgb = marker.color() & 0x00FFFFFF;

        // 1. Handcrafted 12x12 pixel-art sprites from calendar_badges.png
        if ("lunar".equals(cat)) {
            if (id.contains("werewolf") || id.contains("howling")) {
                blitBadge(g, ICON_WEREWOLF_MOON, x, y, size);
            } else if (id.contains("blood") || id.contains("crimson")) {
                blitBadge(g, ICON_LUNAR_BLOOD, x, y, size);
            } else if (id.contains("blue")) {
                blitBadge(g, ICON_LUNAR_BLUE, x, y, size);
            } else if (id.contains("harvest")) {
                blitBadge(g, ICON_LUNAR_HARVEST, x, y, size);
            } else if (id.contains("super")) {
                blitBadge(g, ICON_LUNAR_SUPER, x, y, size);
            } else {
                blitTintedBadge(g, ICON_LUNAR_SUPER, x, y, size, rgb != 0 ? rgb : 0xD4B8FF);
            }
            return;
        }
        if (id.contains("new_year")) {
            blitBadge(g, ICON_NEW_YEAR_STAR, x, y, size);
            return;
        }
        if (id.contains("spring_equinox")) {
            blitBadge(g, ICON_SPRING_BLOSSOM, x, y, size);
            return;
        }
        if (id.contains("midsummer") || id.contains("summer_solstice")) {
            blitBadge(g, ICON_SUMMER_SUN, x, y, size);
            return;
        }
        if (id.contains("harvest")) {
            blitBadge(g, ICON_AUTUMN_LEAF, x, y, size);
            return;
        }
        if (id.contains("midwinter") || id.contains("winter_solstice") || id.contains("lantern")) {
            blitBadge(g, ICON_SOLSTICE_LANTERN, x, y, size);
            return;
        }
        if ("birthday".equals(cat) || id.contains("birthday")) {
            blitBadge(g, ICON_BIRTHDAY_CAKE, x, y, size);
            return;
        }
        if ("anniversary".equals(cat) || id.contains("wedding") || id.contains("anniversary")) {
            blitBadge(g, ICON_ANNIVERSARY_HEART, x, y, size);
            return;
        }
        if ("founders_day".equals(cat) || id.contains("founder")) {
            blitBadge(g, ICON_VILLAGE_BANNER, x, y, size);
            return;
        }
        if ("chronicle".equals(cat)) {
            blitBadge(g, ICON_CHRONICLE_SCROLL, x, y, size);
            return;
        }
        if ("season".equals(cat) || "solar_term".equals(cat)) {
            Season s = inferSeasonFromId(id);
            if (s != null) {
                drawSeasonEmblem(g, s, x, y, size);
                return;
            }
        }

        // 2. Real item icon from datapack/addon marker ("icon": "mod:item")
        ItemStack iconStack = resolveMarkerItem(marker.icon());
        if (!iconStack.isEmpty()) {
            float scale = size / 16.0f;
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(scale, scale, 1f);
            g.renderFakeItem(iconStack, 0, 0);
            g.pose().popPose();
            return;
        }

        // 3. Tinted faceted diamond seal fallback for any custom category/addon color
        int sealRgb = rgb != 0 ? rgb : (categoryMeta(cat).defaultColor() & 0x00FFFFFF);
        blitTintedBadge(g, ICON_CUSTOM_SEAL, x, y, size, sealRgb);
    }

    /** Handcrafted 12x12 pixel-art seasonal emblem for headers and seasonal markers. */
    public static void drawSeasonEmblem(GuiGraphics g, Season season, int x, int y, int size) {
        int index = switch (season) {
            case SPRING -> ICON_SPRING_BLOSSOM;
            case SUMMER -> ICON_SUMMER_SUN;
            case AUTUMN -> ICON_AUTUMN_LEAF;
            case WINTER -> ICON_WINTER_SNOWFLAKE;
        };
        blitBadge(g, index, x, y, size);
    }

    private static void blitBadge(GuiGraphics g, int index, int x, int y, int size) {
        g.blit(BADGES_TEX, x, y, size, size,
                index * (float) BADGE_TILE, 0f, BADGE_TILE, BADGE_TILE, BADGE_SHEET_W, BADGE_SHEET_H);
    }

    private static void blitTintedBadge(GuiGraphics g, int index, int x, int y, int size, int rgb) {
        float r = Math.min(1f, ((rgb >>> 16) & 0xFF) / 255f * 0.9f + 0.12f);
        float gr = Math.min(1f, ((rgb >>> 8) & 0xFF) / 255f * 0.9f + 0.12f);
        float b = Math.min(1f, (rgb & 0xFF) / 255f * 0.9f + 0.12f);
        RenderSystem.setShaderColor(r, gr, b, 1f);
        blitBadge(g, index, x, y, size);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** Infers the Season of the currently viewed month (for headers, divider tinting, and seasonal emblems). */
    @Nullable
    public static Season seasonForViewedMonth(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth) {
        if (snap == null) return null;
        if (viewYear == snap.year() && viewMonth == snap.monthIndex() && snap.hasSeason()) {
            Season fromKey = seasonFromKey(snap.seasonKey());
            if (fromKey != null) return fromKey;
        }
        List<MonthDef> months = snap.monthsForYear(viewYear);
        if (months.isEmpty() || viewMonth < 1 || viewMonth > months.size()) return null;
        String name = months.get(viewMonth - 1).commonName().getString().toLowerCase(Locale.ROOT);
        if (name.contains("spring")) return Season.SPRING;
        if (name.contains("summer")) return Season.SUMMER;
        if (name.contains("autumn") || name.contains("fall")) return Season.AUTUMN;
        if (name.contains("winter")) return Season.WINTER;

        // 4-season profiles (Serene, Ecliptic, Four Seasons)
        if (months.size() == 4) {
            return switch (viewMonth) {
                case 1 -> Season.SPRING;
                case 2 -> Season.SUMMER;
                case 3 -> Season.AUTUMN;
                default -> Season.WINTER;
            };
        }
        // 24-term split Ecliptic profile (6 solar terms per season)
        if (months.size() == 24 && snap.profileKey() != null && snap.profileKey().toLowerCase(Locale.ROOT).contains("ecliptic")) {
            return Season.values()[Math.min(3, (viewMonth - 1) / 6)];
        }
        // Standard 12-month Gregorian / Folk profiles when seasons are enabled
        if (snap.hasSeason() && months.size() == 12) {
            return switch (viewMonth) {
                case 3, 4, 5 -> Season.SPRING;
                case 6, 7, 8 -> Season.SUMMER;
                case 9, 10, 11 -> Season.AUTUMN;
                default -> Season.WINTER;
            };
        }
        return null;
    }

    public static int seasonAccentColor(@Nullable Season season) {
        if (season == null) return 0xFF9A7B52;
        return switch (season) {
            case SPRING -> 0xFF66B856;
            case SUMMER -> 0xFFE0A82E;
            case AUTUMN -> 0xFFCC6828;
            case WINTER -> 0xFF5DA4CF;
        };
    }

    /**
     * Computes aligned row-phase metadata (e.g. Early/Mid/Late for Serene Seasons 3x8, or the 6 Solar Terms
     * for Ecliptic Seasons 6x7) when a seasonal profile's rows map cleanly to sub-phases.
     */
    public static List<RowPhase> rowPhasesForMonth(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth,
                                                   int rows, int dpw, int startDow) {
        if (snap == null || startDow != 0 || viewMonth < 1 || viewMonth > 4) return List.of();
        List<MonthDef> months = snap.monthsForYear(viewYear);
        if (months.size() != 4) return List.of();
        String prof = snap.profileKey() == null ? "" : snap.profileKey().toLowerCase(Locale.ROOT);
        int days = months.get(viewMonth - 1).days();
        int seasonIdx = viewMonth - 1;

        if (prof.contains("serene") && days % 3 == 0) {
            int subDays = days / 3;
            if (subDays % dpw == 0 && rows == days / dpw) {
                int rowsPerPhase = subDays / dpw;
                String[] shortLabels = { "Early", "Mid", "Late" };
                String[] subKeys = {
                        "early_spring", "mid_spring", "late_spring",
                        "early_summer", "mid_summer", "late_summer",
                        "early_autumn", "mid_autumn", "late_autumn",
                        "early_winter", "mid_winter", "late_winter"
                };
                String[] subFallbacks = {
                        "Early Spring", "Mid Spring", "Late Spring",
                        "Early Summer", "Mid Summer", "Late Summer",
                        "Early Autumn", "Mid Autumn", "Late Autumn",
                        "Early Winter", "Mid Winter", "Late Winter"
                };
                int accent = seasonAccentColor(Season.values()[seasonIdx]);
                int[] tints = phaseTintsForSeason(Season.values()[seasonIdx], 3);
                List<RowPhase> out = new ArrayList<>(3);
                for (int p = 0; p < 3; p++) {
                    int idx = seasonIdx * 3 + p;
                    out.add(new RowPhase(
                            p * rowsPerPhase, (p + 1) * rowsPerPhase - 1,
                            shortLabels[p],
                            Component.translatableWithFallback("calendar_profile.abouttime.serene.month." + subKeys[idx], subFallbacks[idx]),
                            accent, tints[p]));
                }
                return out;
            }
        }

        if (prof.contains("ecliptic") && days % 6 == 0) {
            int termDays = days / 6;
            if (termDays == dpw && rows == 6) {
                String[] keys = {
                        "beginning_of_spring", "rain_water", "insects_awakening", "spring_equinox", "fresh_green", "grain_rain",
                        "beginning_of_summer", "lesser_fullness", "grain_in_ear", "summer_solstice", "lesser_heat", "greater_heat",
                        "beginning_of_autumn", "end_of_heat", "white_dew", "autumnal_equinox", "cold_dew", "first_frost",
                        "beginning_of_winter", "light_snow", "heavy_snow", "winter_solstice", "lesser_cold", "greater_cold"
                };
                String[] shortNames = {
                        "Beg. Spring", "Rain Water", "Awakening", "Equinox", "Fresh Green", "Grain Rain",
                        "Beg. Summer", "Fullness", "Grain Ear", "Solstice", "Lesser Heat", "Great Heat",
                        "Beg. Autumn", "End Heat", "White Dew", "Equinox", "Cold Dew", "First Frost",
                        "Beg. Winter", "Light Snow", "Heavy Snow", "Solstice", "Lesser Cold", "Great Cold"
                };
                String[] fallbacks = {
                        "Beginning of Spring", "Rain Water", "Insects Awakening", "Spring Equinox", "Fresh Green", "Grain Rain",
                        "Beginning of Summer", "Lesser Fullness", "Grain in Ear", "Summer Solstice", "Lesser Heat", "Greater Heat",
                        "Beginning of Autumn", "End of Heat", "White Dew", "Autumnal Equinox", "Cold Dew", "First Frost",
                        "Beginning of Winter", "Light Snow", "Heavy Snow", "Winter Solstice", "Lesser Cold", "Greater Cold"
                };
                int accent = seasonAccentColor(Season.values()[seasonIdx]);
                int[] tints = phaseTintsForSeason(Season.values()[seasonIdx], 6);
                List<RowPhase> out = new ArrayList<>(6);
                for (int t = 0; t < 6; t++) {
                    int idx = seasonIdx * 6 + t;
                    out.add(new RowPhase(
                            t, t,
                            shortNames[idx],
                            Component.translatableWithFallback("info.eclipticseasons.environment.solar_term." + keys[idx], fallbacks[idx]),
                            accent, tints[t]));
                }
                return out;
            }
        }
        return List.of();
    }

    /** Resolves the sub-season or solar term name for ANY individual day of a 4-season Serene or Ecliptic calendar. */
    @Nullable
    public static Component phaseForDay(CalendarClientStore.Snapshot snap, int viewYear, int viewMonth, int dayOfMonth) {
        if (snap == null || viewMonth < 1 || viewMonth > 4 || dayOfMonth < 1) return null;
        List<MonthDef> months = snap.monthsForYear(viewYear);
        if (months.size() != 4) return null;
        int days = months.get(viewMonth - 1).days();
        if (dayOfMonth > days) return null;
        String prof = snap.profileKey() == null ? "" : snap.profileKey().toLowerCase(Locale.ROOT);
        int seasonIdx = viewMonth - 1;

        if (prof.contains("serene") && days % 3 == 0) {
            int subDays = days / 3;
            int part = Math.min(2, (dayOfMonth - 1) / subDays);
            int idx = seasonIdx * 3 + part;
            String[] subKeys = {
                    "early_spring", "mid_spring", "late_spring",
                    "early_summer", "mid_summer", "late_summer",
                    "early_autumn", "mid_autumn", "late_autumn",
                    "early_winter", "mid_winter", "late_winter"
            };
            String[] subFallbacks = {
                    "Early Spring", "Mid Spring", "Late Spring",
                    "Early Summer", "Mid Summer", "Late Summer",
                    "Early Autumn", "Mid Autumn", "Late Autumn",
                    "Early Winter", "Mid Winter", "Late Winter"
            };
            return Component.translatableWithFallback("calendar_profile.abouttime.serene.month." + subKeys[idx], subFallbacks[idx]);
        }

        if (prof.contains("ecliptic") && days % 6 == 0) {
            int termDays = days / 6;
            int term = Math.min(5, (dayOfMonth - 1) / termDays);
            int idx = seasonIdx * 6 + term;
            String[] keys = {
                    "beginning_of_spring", "rain_water", "insects_awakening", "spring_equinox", "fresh_green", "grain_rain",
                    "beginning_of_summer", "lesser_fullness", "grain_in_ear", "summer_solstice", "lesser_heat", "greater_heat",
                    "beginning_of_autumn", "end_of_heat", "white_dew", "autumnal_equinox", "cold_dew", "first_frost",
                    "beginning_of_winter", "light_snow", "heavy_snow", "winter_solstice", "lesser_cold", "greater_cold"
            };
            String[] fallbacks = {
                    "Beginning of Spring", "Rain Water", "Insects Awakening", "Spring Equinox", "Fresh Green", "Grain Rain",
                    "Beginning of Summer", "Lesser Fullness", "Grain in Ear", "Summer Solstice", "Lesser Heat", "Greater Heat",
                    "Beginning of Autumn", "End of Heat", "White Dew", "Autumnal Equinox", "Cold Dew", "First Frost",
                    "Beginning of Winter", "Light Snow", "Heavy Snow", "Winter Solstice", "Lesser Cold", "Greater Cold"
            };
            return Component.translatableWithFallback("info.eclipticseasons.environment.solar_term." + keys[idx], fallbacks[idx]);
        }
        return null;
    }

    /** Formats a crisp relative countdown string ("Today", "Tomorrow", "In 5 days", "3 days ago"). */
    public static Component relativeDayLabel(long dayDelta) {
        if (dayDelta == 0L) return Component.translatableWithFallback("gui.abouttime.relative.today", "Today");
        if (dayDelta == 1L) return Component.translatableWithFallback("gui.abouttime.relative.tomorrow", "Tomorrow");
        if (dayDelta == -1L) return Component.translatableWithFallback("gui.abouttime.relative.yesterday", "Yesterday");
        if (dayDelta > 1L) return Component.translatableWithFallback("gui.abouttime.relative.in_days", "In %s days", dayDelta);
        return Component.translatableWithFallback("gui.abouttime.relative.days_ago", "%s days ago", -dayDelta);
    }

    private static int[] phaseTintsForSeason(Season s, int steps) {
        int baseRgb = switch (s) {
            case SPRING -> 0x66B856;
            case SUMMER -> 0xE8B430;
            case AUTUMN -> 0xD46B2A;
            case WINTER -> 0x5EA8D6;
        };
        int[] out = new int[steps];
        for (int i = 0; i < steps; i++) {
            // Subtle progressive wash from early -> mid -> late
            int alpha = 0x0A + (i * 0x10) / Math.max(1, steps - 1);
            out[i] = (alpha << 24) | baseRgb;
        }
        return out;
    }

    @Nullable
    private static Season seasonFromKey(@Nullable String key) {
        if (key == null || key.isEmpty()) return null;
        if (key.endsWith(".spring")) return Season.SPRING;
        if (key.endsWith(".summer")) return Season.SUMMER;
        if (key.endsWith(".autumn") || key.endsWith(".fall")) return Season.AUTUMN;
        if (key.endsWith(".winter")) return Season.WINTER;
        return null;
    }

    @Nullable
    private static Season inferSeasonFromId(String id) {
        if (id.contains("end_of_heat") || id.contains("autumn") || id.contains("dew") || id.contains("frost")) return Season.AUTUMN;
        if (id.contains("spring") || id.contains("rain_water") || id.contains("insects") || id.contains("fresh_green") || id.contains("grain_rain")) return Season.SPRING;
        if (id.contains("summer") || id.contains("fullness") || id.contains("grain_in_ear") || id.contains("heat")) return Season.SUMMER;
        if (id.contains("winter") || id.contains("snow") || id.contains("cold")) return Season.WINTER;
        return null;
    }

    private static ItemStack resolveMarkerItem(@Nullable String iconId) {
        if (iconId == null || iconId.isBlank() || "minecraft:clock".equals(iconId)) return ItemStack.EMPTY;
        ResourceLocation rl = DataPackLang.parseId(iconId);
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item);
    }

    private static String prettify(String raw) {
        String[] parts = raw.replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.isEmpty() ? "Events" : sb.toString();
    }
}
