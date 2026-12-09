package com.aetherianartificer.abouttime.compat.moon;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.calendar.AboutTimeCalendar;
import com.aetherianartificer.abouttime.calendar.CalendarDate;
import com.aetherianartificer.abouttime.calendar.CalendarProfile;
import com.aetherianartificer.abouttime.calendar.MonthDef;
import com.aetherianartificer.abouttime.compat.ModCompat;
import com.aetherianartificer.abouttime.events.CalendarMarker;
import com.aetherianartificer.abouttime.time.LunarEvent;
import com.aetherianartificer.abouttime.time.LunarEvents;
import com.aetherianartificer.abouttime.time.MoonPhase;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class MoonCompatBridge {
    private static final String ENHANCED_CELESTIALS = "enhancedcelestials";
    private static final String ENHANCED_CELESTIALS_2 = "enhancedcelestials2core";
    private static final String WEREWOLVES = "werewolves";
    private static final String HOWLING_MOON = "howlingmoon";
    private static final String HOWLING_MOON_ALT = "howling_moon";
    private static final String BLOODMOON = "bloodmoon";
    private static final String CRIMSON_MOON = "crimsonmoon";

    private static final int COLOR_BLOOD_MOON = 0xFFD63B3B;
    private static final int COLOR_HARVEST_MOON = 0xFFE89838;
    private static final int COLOR_BLUE_MOON = 0xFF5698E8;
    private static final int COLOR_PINK_MOON = 0xFFF28AC0;
    private static final int COLOR_GREEN_MOON = 0xFF66C96E;
    private static final int COLOR_ENDER_MOON = 0xFFB06AE8;
    private static final int COLOR_WEREWOLF = 0xFFC8D4E8;
    private static final int COLOR_SPECIAL = 0xFFE6C25A;

    private MoonCompatBridge() {}

    public static void registerAll() {
        if (ModCompat.isLoaded(ENHANCED_CELESTIALS_2)) {
            LunarEvents.register(ENHANCED_CELESTIALS_2, 210, new EnhancedCelestials2Provider());
            AboutTime.LOGGER.info("[Compat] Registered Enhanced Celestials 2 lunar forecast bridge (supports Core + all addons)");
        }
        if (ModCompat.isLoaded(ENHANCED_CELESTIALS)) {
            LunarEvents.register(ENHANCED_CELESTIALS, 200, new EnhancedCelestialsProvider());
            AboutTime.LOGGER.info("[Compat] Registered Enhanced Celestials lunar forecast bridge");
        }
        if (ModCompat.isLoaded(WEREWOLVES) || ModCompat.isLoaded(HOWLING_MOON) || ModCompat.isLoaded(HOWLING_MOON_ALT)) {
            LunarEvents.register("abouttime:werewolf_moon", 100, new WerewolfFullMoonProvider());
            AboutTime.LOGGER.info("[Compat] Registered Werewolf / Howling Moon full-moon tracker");
        }
        if (ModCompat.isLoaded(BLOODMOON) || ModCompat.isLoaded(CRIMSON_MOON)) {
            LunarEvents.register("abouttime:bloodmoon", 150, new GenericBloodMoonProvider());
            AboutTime.LOGGER.info("[Compat] Registered Blood Moon lunar event bridge");
        }
    }

    private static final class EnhancedCelestialsProvider implements LunarEvents.Provider {
        private static final String[] ENTRY_CLASSES = {
                "corgitaco.enhancedcelestials.EnhancedCelestials",
                "dev.corgitaco.enhancedcelestials.EnhancedCelestials"
        };

        @Override
        public Optional<LunarEvent> activeEvent(Level level) {
            Object forecastData = fetchForecastData(level);
            if (forecastData == null) return Optional.empty();
            Object holder = invokeAny(forecastData, "currentLunarEventHolder", "getCurrentLunarEventHolder", "getCurrentEvent");
            if (holder == null) return Optional.empty();
            String id = extractEventId(holder);
            if (id == null || id.isEmpty() || id.endsWith(":default") || "default".equals(id)) {
                return Optional.empty();
            }
            Object eventVal = unwrapHolderValue(holder);
            return Optional.of(toLunarEvent(id, holder, eventVal));
        }

        @Override
        public List<CalendarMarker> forecastForMonth(MinecraftServer server, int year, int monthIndex) {
            ServerLevel overworld = server.overworld();
            if (overworld == null) return List.of();
            Object forecastData = fetchForecastData(overworld);
            if (forecastData == null) return List.of();
            Object forecast = invokeAny(forecastData, "getForecast", "forecast");
            if (!(forecast instanceof Collection<?> instances) || instances.isEmpty()) return List.of();

            Object ecDayObj = invokeAny(forecastData, "getCurrentDay", "currentDay");
            long currentMcDay = (ecDayObj instanceof Number ecDay)
                    ? ecDay.longValue()
                    : Math.floorDiv(overworld.getDayTime(), 24000L);
            long currentWorldDay = AboutTimeCalendar.worldDay(server);
            List<CalendarMarker> out = new ArrayList<>();

            for (Object inst : instances) {
                if (inst == null) continue;
                Object dayObj = invokeAny(inst, "scheduledDay", "getScheduledDay");
                if (!(dayObj instanceof Number n)) continue;
                long mcDay = n.longValue();
                long mappedWorldDay = currentWorldDay + (mcDay - currentMcDay);
                CalendarDate date = AboutTimeCalendar.dateOf(server, mappedWorldDay);
                if (date == CalendarDate.UNKNOWN || date.year() != year || date.monthIndex() != monthIndex) continue;

                Object eventRef = invokeAny(inst, "getLunarEventKey", "lunarEventKey", "getLunarEvent", "lunarEvent");
                String id = extractEventId(eventRef);
                if (id == null || id.isEmpty() || id.endsWith(":default") || "default".equals(id)) continue;

                Object eventVal = fetchEventForDay(forecastData, mcDay);
                LunarEvent ev = toLunarEvent(id, eventRef, eventVal);
                out.add(CalendarMarker.fromComponents(
                        "lunar:" + id + ":" + mcDay,
                        "abouttime:lunar",
                        "lunar",
                        ev.title(),
                        ev.description(),
                        "minecraft:clock",
                        ev.color(),
                        year, monthIndex, date.dayOfMonth(),
                        true
                ));
            }
            return out;
        }

        private static volatile boolean probed = false;
        private static volatile Method forecastDataMethod;
        private static volatile Method eventForDayMethod;

        private static Object fetchEventForDay(Object forecastData, long mcDay) {
            try {
                Method m = eventForDayMethod;
                if (m == null) {
                    m = forecastData.getClass().getMethod("getLunarEventForDay", long.class);
                    eventForDayMethod = m;
                }
                Object holder = m.invoke(forecastData, mcDay);
                return unwrapHolderValue(holder);
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static Object fetchForecastData(Level level) {
            if (!probed) {
                synchronized (EnhancedCelestialsProvider.class) {
                    if (!probed) {
                        for (String clsName : ENTRY_CLASSES) {
                            try {
                                Class<?> cls = Class.forName(clsName);
                                forecastDataMethod = cls.getMethod("lunarForecastWorldData", Level.class);
                                break;
                            } catch (Throwable ignored) {}
                        }
                        probed = true;
                    }
                }
            }
            Method m = forecastDataMethod;
            if (m == null) return null;
            try {
                Object opt = m.invoke(null, level);
                if (opt instanceof Optional<?> o) return o.orElse(null);
                return opt;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    /**
     * Bridge for Enhanced Celestials 2: Core ({@code enhancedcelestials2core}).
     * Because all EC2 addons (Default Lunar Events, Expanded Celestials, custom datapacks) register
     * and schedule their events through Core's {@code LunarForecast}, supporting Core automatically
     * surfaces active nights, multi-month forecasts, localized titles, rise messages, and real event colors
     * for every EC2 addon with zero per-addon hardcoding.
     */
    private static final class EnhancedCelestials2Provider implements LunarEvents.Provider {
        private static final String ENTRY_CLASS = "dev.corgitaco.enhancedcelestials2core.EnhancedCelestials";

        @Override
        public Optional<LunarEvent> activeEvent(Level level) {
            Object forecastData = fetchForecastData(level);
            if (forecastData == null) return Optional.empty();
            Object holder = invokeAny(forecastData, "currentLunarEventHolder", "currentLunarEventOrDefault", "currentScheduledLunarEvent");
            if (holder == null) return Optional.empty();
            String id = extractEventId(holder);
            if (isDefaultEventId(id)) return Optional.empty();
            Object eventVal = unwrapHolderValue(holder);
            return Optional.of(toLunarEvent(id, holder, eventVal));
        }

        @Override
        public List<CalendarMarker> forecastForMonth(MinecraftServer server, int year, int monthIndex) {
            ServerLevel overworld = server.overworld();
            if (overworld == null) return List.of();
            Object forecastData = fetchForecastData(overworld);
            if (forecastData == null) return List.of();

            Object ecDayObj = invokeAny(forecastData, "currentDay", "getCurrentDay");
            long currentMcDay = (ecDayObj instanceof Number n)
                    ? n.longValue()
                    : Math.floorDiv(overworld.getDayTime(), 24000L);
            long currentWorldDay = AboutTimeCalendar.worldDay(server);

            Map<Long, Object> byMcDay = collectScheduledByDay(forecastData, currentMcDay);
            if (byMcDay.isEmpty()) return List.of();

            List<CalendarMarker> out = new ArrayList<>();
            for (Map.Entry<Long, Object> entry : byMcDay.entrySet()) {
                long mcDay = entry.getKey();
                Object holder = entry.getValue();
                if (holder == null) continue;

                long mappedWorldDay = currentWorldDay + (mcDay - currentMcDay);
                CalendarDate date = AboutTimeCalendar.dateOf(server, mappedWorldDay);
                if (date == CalendarDate.UNKNOWN || date.year() != year || date.monthIndex() != monthIndex) continue;

                String id = extractEventId(holder);
                if (isDefaultEventId(id)) continue;

                Object eventVal = unwrapHolderValue(holder);
                LunarEvent ev = toLunarEvent(id, holder, eventVal);
                out.add(CalendarMarker.fromComponents(
                        "lunar:" + id + ":" + mcDay,
                        "abouttime:lunar",
                        "lunar",
                        ev.title(),
                        ev.description(),
                        "minecraft:clock",
                        ev.color(),
                        year, monthIndex, date.dayOfMonth(),
                        true
                ));
            }
            return out;
        }

        private static volatile boolean probed = false;
        private static volatile Method forecastDataMethod;
        private static volatile Method scheduledByDayMethod;

        private static Map<Long, Object> collectScheduledByDay(Object forecastData, long currentMcDay) {
            Map<Long, Object> byMcDay = new LinkedHashMap<>();

            // Primary: upcomingEventsByDaysInAdvance() (keyed by days-in-advance >= 0 across all scheduled EC years)
            Object upcomingObj = invokeAny(forecastData, "upcomingEventsByDaysInAdvance");
            if (upcomingObj instanceof Map<?, ?> map) {
                for (Map.Entry<?, ?> e : map.entrySet()) {
                    if (e.getKey() instanceof Number deltaNum && e.getValue() != null) {
                        long delta = deltaNum.longValue();
                        if (delta >= 0L) {
                            byMcDay.putIfAbsent(currentMcDay + delta, e.getValue());
                        }
                    }
                }
            }

            // Fallback: scheduledEventsByDay(year) for current and upcoming EC years (filtering out pre-today days)
            if (byMcDay.isEmpty()) {
                Object ecYearObj = invokeAny(forecastData, "currentYear");
                if (ecYearObj instanceof Number yrNum) {
                    long curYear = yrNum.longValue();
                    try {
                        Method byDayMethod = scheduledByDayMethod;
                        if (byDayMethod == null) {
                            byDayMethod = forecastData.getClass().getMethod("scheduledEventsByDay", long.class);
                            scheduledByDayMethod = byDayMethod;
                        }
                        for (long y = curYear; y <= curYear + 2L; y++) {
                            Object mapObj = byDayMethod.invoke(forecastData, y);
                            if (mapObj instanceof Map<?, ?> map) {
                                for (Map.Entry<?, ?> e : map.entrySet()) {
                                    if (e.getKey() instanceof Number dayNum && e.getValue() != null) {
                                        long day = dayNum.longValue();
                                        if (day >= currentMcDay) {
                                            byMcDay.putIfAbsent(day, e.getValue());
                                        }
                                    }
                                }
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            }
            return byMcDay;
        }

        private static Object fetchForecastData(Level level) {
            if (!probed) {
                synchronized (EnhancedCelestials2Provider.class) {
                    if (!probed) {
                        try {
                            Class<?> cls = Class.forName(ENTRY_CLASS);
                            forecastDataMethod = cls.getMethod("lunarForecastWorldData", Level.class);
                        } catch (Throwable ignored) {}
                        probed = true;
                    }
                }
            }
            Method m = forecastDataMethod;
            if (m == null) return null;
            try {
                Object opt = m.invoke(null, level);
                if (opt instanceof Optional<?> o) return o.orElse(null);
                return opt;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    private static final class WerewolfFullMoonProvider implements LunarEvents.Provider {
        @Override
        public Optional<LunarEvent> activeEvent(Level level) {
            if (MoonPhase.forLevel(level) != MoonPhase.FULL_MOON) return Optional.empty();
            return Optional.of(new LunarEvent(
                    "abouttime:werewolf_full_moon",
                    Component.translatable("abouttime.lunar.werewolf_full_moon"),
                    Component.translatable("abouttime.lunar.werewolf_full_moon.desc"),
                    COLOR_WEREWOLF,
                    true,
                    15
            ));
        }

        @Override
        public List<CalendarMarker> forecastForMonth(MinecraftServer server, int year, int monthIndex) {
            ServerLevel overworld = server.overworld();
            CalendarProfile profile = AboutTimeCalendar.activeProfile(server);
            if (overworld == null || profile == null) return List.of();
            List<MonthDef> months = profile.monthsForYear(year);
            if (monthIndex < 1 || monthIndex > months.size()) return List.of();

            int daysInMonth = months.get(monthIndex - 1).days();
            long firstWorldDay = AboutTimeCalendar.worldDayForDate(server, year, monthIndex, 1);
            long todayWorldDay = AboutTimeCalendar.worldDay(server);
            int currentPhase = overworld.getMoonPhase();
            long phaseOffset = currentPhase - Math.floorMod(todayWorldDay, 8L);

            List<CalendarMarker> out = new ArrayList<>();
            for (int d = 1; d <= daysInMonth; d++) {
                long wd = firstWorldDay + (d - 1);
                if (MoonPhase.forDay(wd + phaseOffset) == MoonPhase.FULL_MOON) {
                    out.add(CalendarMarker.fromComponents(
                            "lunar:werewolf_full_moon:" + year + ":" + monthIndex + ":" + d,
                            "abouttime:lunar",
                            "lunar",
                            Component.translatable("abouttime.lunar.werewolf_full_moon"),
                            Component.translatable("abouttime.lunar.werewolf_full_moon.desc"),
                            "minecraft:bone",
                            COLOR_WEREWOLF,
                            year, monthIndex, d,
                            true
                    ));
                }
            }
            return out;
        }
    }

    private static final class GenericBloodMoonProvider implements LunarEvents.Provider {
        private static final String[] PROBE_CLASSES = {
                "com.crimsonmoon.CrimsonMoon",
                "draylar.crimsonmoon.CrimsonMoon",
                "lumien.bloodmoon.server.BloodmoonHandler"
        };
        private static volatile boolean probed = false;
        private static volatile Method activeMethod;

        @Override
        public Optional<LunarEvent> activeEvent(Level level) {
            if (!probed) {
                synchronized (GenericBloodMoonProvider.class) {
                    if (!probed) {
                        outer:
                        for (String clsName : PROBE_CLASSES) {
                            try {
                                Class<?> cls = Class.forName(clsName);
                                for (String method : new String[]{"isBloodmoonActive", "isCrimsonMoon", "isBloodMoon"}) {
                                    try {
                                        activeMethod = cls.getMethod(method, Level.class);
                                        break outer;
                                    } catch (NoSuchMethodException ignored) {}
                                }
                            } catch (Throwable ignored) {}
                        }
                        probed = true;
                    }
                }
            }
            Method m = activeMethod;
            if (m == null) return Optional.empty();
            try {
                if (Boolean.TRUE.equals(m.invoke(null, level))) {
                    return Optional.of(toLunarEvent("blood_moon"));
                }
            } catch (Throwable ignored) {}
            return Optional.empty();
        }
    }

    private record MethodKey(Class<?> owner, String name) {}
    private static final java.util.concurrent.ConcurrentHashMap<MethodKey, Optional<Method>> NO_ARG_METHODS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private static Object invokeAny(Object target, String... names) {
        if (target == null) return null;
        Class<?> cls = target.getClass();
        for (String name : names) {
            Optional<Method> opt = NO_ARG_METHODS.computeIfAbsent(new MethodKey(cls, name), k -> {
                try {
                    return Optional.of(k.owner.getMethod(k.name));
                } catch (Throwable ignored) {
                    return Optional.empty();
                }
            });
            if (opt.isPresent()) {
                try {
                    return opt.get().invoke(target);
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private static String extractEventId(Object holderOrKey) {
        if (holderOrKey == null) return null;
        if (holderOrKey instanceof net.minecraft.resources.ResourceLocation rl) {
            return rl.toString();
        }
        if (holderOrKey instanceof net.minecraft.resources.ResourceKey<?> rk) {
            return rk.location().toString();
        }
        if (holderOrKey instanceof net.minecraft.core.Holder<?> holder) {
            var keyOpt = holder.unwrapKey();
            if (keyOpt.isPresent()) return keyOpt.get().location().toString();
        }
        Object unwrapped = invokeAny(holderOrKey, "unwrapKey", "key", "location");
        if (unwrapped instanceof Optional<?> opt) unwrapped = opt.orElse(null);
        if (unwrapped instanceof net.minecraft.resources.ResourceLocation rl) return rl.toString();
        if (unwrapped instanceof net.minecraft.resources.ResourceKey<?> rk) return rk.location().toString();
        if (unwrapped != null) {
            Object loc = invokeAny(unwrapped, "location");
            if (loc != null) return loc.toString();
            return unwrapped.toString();
        }
        return holderOrKey.toString();
    }

    private static Object unwrapHolderValue(Object holder) {
        if (holder instanceof net.minecraft.core.Holder<?> h) {
            return h.isBound() ? h.value() : null;
        }
        return null;
    }

    private static boolean isDefaultEventId(String id) {
        return id == null || id.isEmpty() || id.endsWith(":default") || "default".equals(id);
    }

    private static LunarEvent toLunarEvent(String rawId) {
        return toLunarEvent(rawId, null, null);
    }

    static LunarEvent toLunarEvent(String rawId, Object holderOrKey, Object ecLunarEvent) {
        String lower = rawId.toLowerCase(Locale.ROOT);
        int color = resolveEventColor(lower, ecLunarEvent);

        String path = lower.contains(":") ? lower.substring(lower.indexOf(':') + 1) : lower;
        String pretty = prettifyId(path);
        Component title = null;
        Component description = null;

        // Pull localized event name & rise notification directly from Enhanced Celestials (v1 or v2) when available
        if (ecLunarEvent != null) {
            Object textComps = invokeAny(ecLunarEvent, "getTextComponents", "textComponents");
            if (textComps != null) {
                Object nameCustom = invokeAny(textComps, "name", "getName");
                title = extractCustomTextComponent(nameCustom, pretty);

                Object riseOpt = invokeAny(textComps, "riseNotification", "startNotification");
                Object rise = (riseOpt instanceof Optional<?> o) ? o.orElse(null) : riseOpt;
                if (rise != null) {
                    Object riseCustom = invokeAny(rise, "customTranslationTextComponent", "getCustomTranslationTextComponent");
                    description = extractCustomTextComponent(riseCustom != null ? riseCustom : rise, null);
                }
            }

            // Enhanced Celestials 2: LunarEvent.startNotification() and static LunarEvent.getTranslationKey(Holder/ResourceLocation)
            if (description == null) {
                Object startOpt = invokeAny(ecLunarEvent, "startNotification");
                Object start = (startOpt instanceof Optional<?> o) ? o.orElse(null) : startOpt;
                if (start != null) {
                    Object startCustom = invokeAny(start, "customTranslationTextComponent", "getCustomTranslationTextComponent");
                    description = extractCustomTextComponent(startCustom != null ? startCustom : start, null);
                }
            }
            if (title == null) {
                String ec2Key = resolveEc2TranslationKey(ecLunarEvent, holderOrKey, rawId);
                if (ec2Key != null && !ec2Key.isBlank()) {
                    title = Component.translatableWithFallback(ec2Key, pretty);
                }
            }
        }

        if (title == null) {
            title = Component.literal(pretty);
        }
        if (description == null) {
            description = Component.translatable("abouttime.lunar.special_night");
        }
        return new LunarEvent(rawId, title, description, color, true, 15);
    }

    static int resolveEventColor(String lowerId, Object ecLunarEvent) {
        if (ecLunarEvent != null) {
            // 1. Prefer explicit name color from EC2 (TextColor)
            Integer fromName = extractTextColor(invokeAny(ecLunarEvent, "getNameColor", "nameColor"));
            if (fromName != null) return 0xFF000000 | fromName;

            // 2. Fall back to EC2 moon texture / glow / sky light color (Vector3f)
            for (String m : new String[]{"getMoonTextureColor", "getGlowColor", "getSkyLightColor"}) {
                Integer fromVec = extractVectorColor(invokeAny(ecLunarEvent, m));
                if (fromVec != null) return 0xFF000000 | fromVec;
            }
        }

        if (lowerId.contains("blood") || lowerId.contains("crimson") || lowerId.contains("eclipse")) return COLOR_BLOOD_MOON;
        if (lowerId.contains("harvest")) return COLOR_HARVEST_MOON;
        if (lowerId.contains("blue") || lowerId.contains("tidal")) return COLOR_BLUE_MOON;
        if (lowerId.contains("pink")) return COLOR_PINK_MOON;
        if (lowerId.contains("green") || lowerId.contains("slime")) return COLOR_GREEN_MOON;
        if (lowerId.contains("ender") || lowerId.contains("shroom")) return COLOR_ENDER_MOON;
        if (lowerId.contains("werewolf") || lowerId.contains("howling")) return COLOR_WEREWOLF;
        return COLOR_SPECIAL;
    }

    private static Integer extractTextColor(Object maybeOptional) {
        Object val = (maybeOptional instanceof Optional<?> o) ? o.orElse(null) : maybeOptional;
        if (val instanceof net.minecraft.network.chat.TextColor tc) {
            int rgb = tc.getValue() & 0x00FFFFFF;
            if (rgb != 0 && rgb != 0xFFFFFF) return rgb;
        }
        return null;
    }

    private static Integer extractVectorColor(Object maybeOptional) {
        Object val = (maybeOptional instanceof Optional<?> o) ? o.orElse(null) : maybeOptional;
        if (val instanceof org.joml.Vector3f v) {
            float scale = (Math.max(v.x, Math.max(v.y, v.z)) > 1.001f) ? 1.0f : 255.0f;
            int r = Math.max(0, Math.min(255, Math.round(v.x * scale)));
            int g = Math.max(0, Math.min(255, Math.round(v.y * scale)));
            int b = Math.max(0, Math.min(255, Math.round(v.z * scale)));
            int rgb = (r << 16) | (g << 8) | b;
            if (rgb != 0 && rgb != 0xFFFFFF) return rgb;
        }
        return null;
    }

    private static String resolveEc2TranslationKey(Object ecLunarEvent, Object holderOrKey, String rawId) {
        Class<?> cls = ecLunarEvent.getClass();
        if (holderOrKey instanceof net.minecraft.core.Holder<?> holder) {
            try {
                Method m = cls.getMethod("getTranslationKey", net.minecraft.core.Holder.class);
                Object res = m.invoke(null, holder);
                if (res instanceof String s && !s.isBlank()) return s;
            } catch (Throwable ignored) {}
        }
        if (rawId != null && rawId.contains(":")) {
            try {
                net.minecraft.resources.ResourceLocation rl = com.aetherianartificer.abouttime.data.DataPackLang.parseId(rawId);
                if (rl != null) {
                    Method m = cls.getMethod("getTranslationKey", net.minecraft.resources.ResourceLocation.class);
                    Object res = m.invoke(null, rl);
                    if (res instanceof String s && !s.isBlank()) return s;
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static Component extractCustomTextComponent(Object customText, String fallback) {
        if (customText == null) return null;
        if (customText instanceof Component c) {
            String s = c.getString();
            return (s != null && !s.isBlank()) ? c : null;
        }
        Object keyObj = invokeAny(customText, "getKey", "key");
        if (keyObj instanceof String key && !key.isBlank()) {
            return fallback != null
                    ? Component.translatableWithFallback(key, fallback)
                    : Component.translatable(key);
        }
        Object compObj = invokeAny(customText, "getComponent", "component");
        if (compObj instanceof Component c) {
            String s = c.getString();
            if (s != null && !s.isBlank()) return c;
        }
        return null;
    }

    private static String prettifyId(String path) {
        String[] parts = path.replace('-', '_').split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.isEmpty() ? "Lunar Event" : sb.toString();
    }
}
