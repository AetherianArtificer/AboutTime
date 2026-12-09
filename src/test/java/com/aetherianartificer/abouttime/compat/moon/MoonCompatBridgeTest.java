package com.aetherianartificer.abouttime.compat.moon;

import com.aetherianartificer.abouttime.time.LunarEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class MoonCompatBridgeTest {

    public static final class FakeCustomText {
        private final String key;
        FakeCustomText(String key) { this.key = key; }
        public String getKey() { return key; }
        public Component getComponent() { return Component.translatable(key); }
    }

    public static final class FakeNotification {
        private final FakeCustomText custom;
        FakeNotification(String key) { this.custom = new FakeCustomText(key); }
        public FakeCustomText customTranslationTextComponent() { return custom; }
    }

    public static final class FakeEc2LunarEvent {
        private final Optional<TextColor> nameColor;
        private final Optional<Vector3f> moonColor;
        private final Optional<FakeNotification> start;

        FakeEc2LunarEvent(Optional<TextColor> nameColor, Optional<Vector3f> moonColor, Optional<FakeNotification> start) {
            this.nameColor = nameColor;
            this.moonColor = moonColor;
            this.start = start;
        }

        public Optional<TextColor> getNameColor() { return nameColor; }
        public Optional<Vector3f> getMoonTextureColor() { return moonColor; }
        public Optional<FakeNotification> startNotification() { return start; }

        public static String getTranslationKey(ResourceLocation rl) {
            return "lunar.event." + rl.getNamespace() + "." + rl.getPath();
        }
    }

    @Test
    void ec2AddonEventPullsRealColorTranslationKeyAndStartNotification() {
        FakeEc2LunarEvent pinkMoon = new FakeEc2LunarEvent(
                Optional.of(TextColor.fromRgb(0xFF66B2)),
                Optional.of(new Vector3f(1.0f, 0.4f, 0.7f)),
                Optional.of(new FakeNotification("expandedcelestials.notification.pink_moon.rise"))
        );

        LunarEvent ev = MoonCompatBridge.toLunarEvent("expandedcelestials:pink_moon", null, pinkMoon);
        assertEquals("expandedcelestials:pink_moon", ev.id());
        assertEquals(0xFFFF66B2, ev.color());
        TranslatableContents titleContents = assertInstanceOf(TranslatableContents.class, ev.title().getContents());
        assertEquals("lunar.event.expandedcelestials.pink_moon", titleContents.getKey());
        assertEquals("Pink Moon", titleContents.getFallback());
        TranslatableContents descContents = assertInstanceOf(TranslatableContents.class, ev.description().getContents());
        assertEquals("expandedcelestials.notification.pink_moon.rise", descContents.getKey());
    }

    @Test
    void ec2EventFallsBackToMoonTextureVectorColorWhenNameColorMissingOrWhite() {
        FakeEc2LunarEvent enderMoon = new FakeEc2LunarEvent(
                Optional.of(TextColor.fromRgb(0xFFFFFF)),
                Optional.of(new Vector3f(0.5f, 0.0f, 1.0f)),
                Optional.empty()
        );

        int color = MoonCompatBridge.resolveEventColor("expandedcelestials:ender_moon", enderMoon);
        assertEquals(0xFF8000FF, color);
    }

    @Test
    void keywordFallbackCoversDefaultAndAddonMoons() {
        assertEquals(0xFFD63B3B, MoonCompatBridge.resolveEventColor("enhancedcelestials2defaultlunarevents:blood_moon", null));
        assertEquals(0xFFE89838, MoonCompatBridge.resolveEventColor("enhancedcelestials2defaultlunarevents:harvest_moon", null));
        assertEquals(0xFF5698E8, MoonCompatBridge.resolveEventColor("enhancedcelestials2defaultlunarevents:blue_moon", null));
        assertEquals(0xFFF28AC0, MoonCompatBridge.resolveEventColor("expandedcelestials:pink_moon", null));
        assertEquals(0xFFB06AE8, MoonCompatBridge.resolveEventColor("expandedcelestials:ender_moon", null));
        assertEquals(0xFF66C96E, MoonCompatBridge.resolveEventColor("expandedcelestials:green_moon", null));
    }
}
