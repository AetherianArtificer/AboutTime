package com.aetherianartificer.abouttime.data;

import com.aetherianartificer.abouttime.AboutTime;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;

public final class DataPackLang {
    private static final Logger LOGGER = LoggerFactory.getLogger(AboutTime.MOD_ID + "/DataPackLang");
    private static final Gson GSON = new Gson();
    private static final String LANG_PREFIX = "lang/";
    private static final String LANG_SUFFIX = ".json";
    private static final String DEFAULT_LOCALE = "en_us";
    private static volatile Map<String, Map<String, String>> LOCALES = Map.of();

    private DataPackLang() {}

    public static ResourceLocation parseId(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            //? if >=1.21 {
            return ResourceLocation.parse(s);
            //?} else {
            /*return new ResourceLocation(s);
            *///?}
        } catch (Exception ex) {
            return null;
        }
    }

    public static ResourceLocation rl(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }

    public static Map<String, String> loadLangIndex(ResourceManager rm) {
        return loadLangIndex(rm, UnaryOperator.identity());
    }

    public static Map<String, String> loadLangIndex(ResourceManager rm, UnaryOperator<String> valueTransform) {
        Map<String, Map<String, String>> locales = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> sidecars = rm.listResources("lang", loc -> {
            String path = loc.getPath();
            return path.startsWith(LANG_PREFIX) && path.endsWith(LANG_SUFFIX);
        });
        for (Map.Entry<ResourceLocation, Resource> sidecar : sidecars.entrySet()) {
            String path = sidecar.getKey().getPath();
            String locale = normalizeLocale(path.substring(LANG_PREFIX.length(), path.length() - LANG_SUFFIX.length()));
            Map<String, String> out = locales.computeIfAbsent(locale, ignored -> new HashMap<>());
            try (Reader r = sidecar.getValue().openAsReader()) {
                JsonElement el = GSON.fromJson(r, JsonElement.class);
                if (el == null || !el.isJsonObject()) continue;
                for (Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
                    JsonElement v = e.getValue();
                    if (v != null && v.isJsonPrimitive()) {
                        out.put(e.getKey(), valueTransform.apply(v.getAsString()));
                    }
                }
            } catch (Exception ex) {
                LOGGER.warn("Failed to read lang sidecar {}: {}", sidecar.getKey(), ex.getMessage());
            }
        }
        Map<String, Map<String, String>> immutable = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : locales.entrySet()) {
            immutable.put(entry.getKey(), Map.copyOf(entry.getValue()));
        }
        LOCALES = Map.copyOf(immutable);
        return LOCALES.getOrDefault(DEFAULT_LOCALE, Map.of());
    }

    public static String find(String key, String locale) {
        if (key == null || key.isEmpty()) return null;
        String normalized = normalizeLocale(locale);
        String resolved = lookup(key, normalized);
        if (resolved == null) {
            String remapped = remapLegacyKey(key);
            if (remapped != null) resolved = lookup(remapped, normalized);
        }
        return resolved;
    }

    public static String resolveFallback(String key, String locale, String fallback) {
        String resolved = find(key, locale);
        return resolved != null ? resolved : (fallback != null ? fallback : "");
    }

    private static String lookup(String key, String normalizedLocale) {
        String resolved = LOCALES.getOrDefault(normalizedLocale, Map.of()).get(key);
        if (resolved == null && !DEFAULT_LOCALE.equals(normalizedLocale)) {
            resolved = LOCALES.getOrDefault(DEFAULT_LOCALE, Map.of()).get(key);
        }
        return resolved;
    }

    public static String remapLegacyKey(String key) {
        if (key == null) return null;
        if (key.startsWith("calendar_profile.townstead_calendar.")) {
            return "calendar_profile.abouttime." + key.substring("calendar_profile.townstead_calendar.".length());
        }
        if (key.startsWith("townstead.calendar.")) {
            return "abouttime.calendar." + key.substring("townstead.calendar.".length());
        }
        return null;
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) return DEFAULT_LOCALE;
        return locale.toLowerCase(Locale.ROOT).replace('-', '_');
    }

    public static Component parseComponent(JsonElement el, String context, Map<String, String> langIndex) {
        if (el == null || el.isJsonNull()) return Component.literal(context);
        if (el.isJsonPrimitive()) return Component.literal(el.getAsString());
        if (el.isJsonObject()) {
            JsonObject obj = el.getAsJsonObject();
            if (obj.has("translate")) {
                String key = obj.get("translate").getAsString();
                String resolved = langIndex.get(key);
                if (resolved == null) {
                    String remapped = remapLegacyKey(key);
                    if (remapped != null && langIndex.containsKey(remapped)) {
                        key = remapped;
                        resolved = langIndex.get(remapped);
                    }
                }
                if (obj.has("with") && obj.get("with").isJsonArray()) {
                    JsonArray with = obj.getAsJsonArray("with");
                    Object[] args = new Object[with.size()];
                    String[] plain = new String[with.size()];
                    for (int i = 0; i < with.size(); i++) {
                        args[i] = parseComponent(with.get(i), context + ".with[" + i + "]", langIndex);
                        plain[i] = plainText(with.get(i), langIndex);
                    }
                    if (resolved == null) return Component.translatable(key, args);
                    String fallback;
                    try {
                        fallback = String.format(Locale.ROOT, resolved, (Object[]) plain);
                    } catch (java.util.IllegalFormatException ex) {
                        fallback = resolved;
                    }
                    return Component.translatableWithFallback(key, fallback, args);
                }
                return resolved != null
                        ? Component.translatableWithFallback(key, resolved)
                        : Component.translatable(key);
            }
            if (obj.has("text")) return Component.literal(obj.get("text").getAsString());
        }
        return Component.literal(context);
    }

    private static String plainText(JsonElement el, Map<String, String> langIndex) {
        if (el == null || el.isJsonNull()) return "";
        if (el.isJsonPrimitive()) return el.getAsString();
        if (!el.isJsonObject()) return "";
        JsonObject obj = el.getAsJsonObject();
        if (obj.has("text")) return obj.get("text").getAsString();
        if (!obj.has("translate")) return "";
        String key = obj.get("translate").getAsString();
        String template = langIndex.getOrDefault(key, key);
        if (!obj.has("with") || !obj.get("with").isJsonArray()) return template;
        JsonArray with = obj.getAsJsonArray("with");
        Object[] args = new Object[with.size()];
        for (int i = 0; i < with.size(); i++) args[i] = plainText(with.get(i), langIndex);
        try {
            return String.format(Locale.ROOT, template, args);
        } catch (java.util.IllegalFormatException ex) {
            return template;
        }
    }
}
