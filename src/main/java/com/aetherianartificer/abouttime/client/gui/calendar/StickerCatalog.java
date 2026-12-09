package com.aetherianartificer.abouttime.client.gui.calendar;

import com.aetherianartificer.abouttime.AboutTimeConfig;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class StickerCatalog {
    private static final String STICKER_DIR = "textures/stickers";
    // Backwards compatibility for legacy resource packs (such as Townstead Stamps).
    private static final String LEGACY_STAMP_DIR = "textures/stamps";
    public static final String VANILLA_PACK_NAME = "Minecraft";

    private static final String[] VANILLA_STARTER_ITEMS = {
            "apple",
            "bell",
            "cake",
            "campfire",
            "clock_00",
            "compass_00",
            "emerald",
            "iron_pickaxe",
            "iron_sword",
            "nether_star",
            "wheat",
            "writable_book"
    };

    public record Entry(String textureId, ResourceLocation texture, String displayName, String sourcePack) {}

    private static List<Entry> allCache = null;
    private static List<Entry> activeCache = null;
    private static List<String> packCache = null;
    private static final Map<String, Boolean> presence = new ConcurrentHashMap<>();

    private StickerCatalog() {}

    public static void refresh() {
        allCache = null;
        activeCache = null;
        packCache = null;
        presence.clear();
    }

    public static List<Entry> list() {
        List<Entry> local = activeCache;
        if (local != null) return local;
        ensureLoaded();
        Set<String> disabled = AboutTimeConfig.getDisabledStickerPacks();
        List<Entry> filtered = new ArrayList<>();
        for (Entry e : allCache) {
            if (!disabled.contains(e.sourcePack())) filtered.add(e);
        }
        activeCache = filtered;
        return filtered;
    }

    public static List<String> packNames() {
        ensureLoaded();
        return packCache;
    }

    public static boolean hasAnyPack() {
        return !packNames().isEmpty();
    }

    public static boolean isPackEnabled(String pack) {
        return !AboutTimeConfig.getDisabledStickerPacks().contains(pack);
    }

    public static void togglePack(String pack) {
        if (pack == null || pack.isBlank()) return;
        Set<String> disabled = AboutTimeConfig.getDisabledStickerPacks();
        if (!disabled.remove(pack)) {
            disabled.add(pack);
        }
        AboutTimeConfig.setDisabledStickerPacks(disabled);
        activeCache = null;
    }

    public static String displayNameFor(String textureId) {
        ensureLoaded();
        if (allCache != null) {
            for (Entry e : allCache) {
                if (e.textureId().equals(textureId)) return e.displayName();
            }
        }
        return prettify(textureId);
    }

    private static void ensureLoaded() {
        if (allCache != null && packCache != null) return;
        List<Entry> packEntries = new ArrayList<>();
        List<Entry> vanillaEntries = new ArrayList<>();
        Set<String> packs = new LinkedHashSet<>();

        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            try {
                Map<ResourceLocation, Resource> found = new LinkedHashMap<>();
                found.putAll(mc.getResourceManager().listResources(STICKER_DIR, loc -> loc.getPath().endsWith(".png")));
                for (Map.Entry<ResourceLocation, Resource> en : mc.getResourceManager()
                        .listResources(LEGACY_STAMP_DIR, loc -> loc.getPath().endsWith(".png")).entrySet()) {
                    found.putIfAbsent(en.getKey(), en.getValue());
                }
                for (Map.Entry<ResourceLocation, Resource> en : found.entrySet()) {
                    ResourceLocation rl = en.getKey();
                    String pack = cleanPackName(en.getValue().sourcePackId());
                    if (pack.isEmpty()) pack = "Stickers";
                    packs.add(pack);
                    packEntries.add(new Entry(rl.toString(), rl, prettify(rl.getPath()), pack));
                }
                packEntries.sort((a, b) -> a.displayName().compareToIgnoreCase(b.displayName()));

                for (String item : VANILLA_STARTER_ITEMS) {
                    ResourceLocation rl = DataPackLang.rl("minecraft", "textures/item/" + item + ".png");
                    if (mc.getResourceManager().getResource(rl).isPresent()) {
                        vanillaEntries.add(new Entry(rl.toString(), rl, prettifyVanilla(item), VANILLA_PACK_NAME));
                    }
                }
                if (!vanillaEntries.isEmpty()) {
                    packs.add(VANILLA_PACK_NAME);
                }
            } catch (Exception ignored) {}
        }

        List<Entry> combined = new ArrayList<>(packEntries.size() + vanillaEntries.size());
        combined.addAll(packEntries);
        combined.addAll(vanillaEntries);
        allCache = combined;
        packCache = new ArrayList<>(packs);
    }

    public static boolean hasTexture(String textureId) {
        Boolean cached = presence.get(textureId);
        if (cached != null) return cached;
        boolean present;
        try {
            ResourceLocation rl = parse(textureId);
            present = rl != null && Minecraft.getInstance().getResourceManager().getResource(rl).isPresent();
        } catch (Exception ex) {
            present = false;
        }
        presence.put(textureId, present);
        return present;
    }

    private static String cleanPackName(String sourcePackId) {
        if (sourcePackId == null) return "";
        String cleaned = sourcePackId;
        if (cleaned.startsWith("file/")) cleaned = cleaned.substring(5);
        int slash = cleaned.lastIndexOf('/');
        if (slash >= 0 && slash < cleaned.length() - 1) cleaned = cleaned.substring(slash + 1);
        if (cleaned.endsWith(".zip")) cleaned = cleaned.substring(0, cleaned.length() - 4);
        cleaned = cleaned.replace('_', ' ').replaceAll("\\s+", " ").trim();
        return cleaned;
    }

    static ResourceLocation parse(String s) {
        return DataPackLang.parseId(s);
    }

    public static String shortLabel(String textureId) {
        String base = baseName(textureId);
        return base.isEmpty() ? "?" : base.substring(0, 1).toUpperCase();
    }

    private static String baseName(String path) {
        int slash = path.lastIndexOf('/');
        String file = slash >= 0 ? path.substring(slash + 1) : path;
        if (file.endsWith(".png")) file = file.substring(0, file.length() - 4);
        return file.replace('_', ' ').replace('-', ' ').trim();
    }

    private static String prettifyVanilla(String item) {
        if ("clock_00".equals(item)) return "Clock";
        if ("compass_00".equals(item)) return "Compass";
        if ("writable_book".equals(item)) return "Book & Quill";
        return prettify(item);
    }

    private static String prettify(String path) {
        String file = baseName(path);
        if (file.isEmpty()) return "?";
        StringBuilder sb = new StringBuilder(file.length());
        boolean cap = true;
        for (char c : file.toCharArray()) {
            if (c == ' ') { cap = true; sb.append(c); }
            else if (cap) { sb.append(Character.toUpperCase(c)); cap = false; }
            else sb.append(c);
        }
        return sb.toString();
    }
}
