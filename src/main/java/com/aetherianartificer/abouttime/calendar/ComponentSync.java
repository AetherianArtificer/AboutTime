package com.aetherianartificer.abouttime.calendar;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ComponentSync {
    private ComponentSync() {}

    public static String[] extract(Component c) {
        if (c == null) return new String[] { "", "" };
        if (c.getContents() instanceof TranslatableContents tc && tc.getArgs().length > 0) {
            return new String[] { "", c.getString() };
        }
        if (c.getContents() instanceof TranslatableContents tc) {
            String key = tc.getKey();
            String fb = tc.getFallback();
            return new String[] { key != null ? key : "", fb != null ? fb : "" };
        }
        return new String[] { "", c.getString() };
    }

    public static String[] extract(Component c, String locale) {
        if (c != null && c.getContents() instanceof TranslatableContents tc && tc.getArgs().length > 0) {
            return new String[] { "", localize(c, locale) };
        }
        String[] pair = extract(c);
        pair[1] = com.aetherianartificer.abouttime.data.DataPackLang.resolveFallback(
                pair[0], locale, pair[1]);
        return pair;
    }

    public static String localize(Component c, String locale) {
        if (c == null) return "";
        if (!(c.getContents() instanceof TranslatableContents tc)) return c.getString();
        Object[] args = tc.getArgs();
        Object[] localized = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            localized[i] = args[i] instanceof Component arg ? localize(arg, locale) : String.valueOf(args[i]);
        }
        String template = com.aetherianartificer.abouttime.data.DataPackLang.find(tc.getKey(), locale);
        if (template == null) return c.getString();
        try {
            return String.format(java.util.Locale.ROOT, template, localized);
        } catch (java.util.IllegalFormatException ex) {
            return c.getString();
        }
    }

    public static Component reconstruct(String key, String fallback) {
        boolean hasKey = key != null && !key.isEmpty();
        boolean hasFb = fallback != null && !fallback.isEmpty();
        if (!hasKey && !hasFb) return Component.empty();
        if (!hasKey) return Component.literal(fallback);
        if (!hasFb) return Component.translatable(key);
        return Component.translatableWithFallback(key, fallback);
    }
}
