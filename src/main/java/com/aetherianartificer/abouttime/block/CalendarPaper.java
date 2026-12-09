package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

public enum CalendarPaper implements StringRepresentable {
    PARCHMENT("parchment", "calendar_page", false,
            0xFFE6D5A8, 0xFFB8985C,
            0xFFF0DDA8, 0xFFB8985C, 0xFFFFF0C0, 0xFFD8C28F,
            0xFFFFB347, 0xFF8C4A0E, 0xFF1F1305,
            0xFFD8C28F, 0xFFEEDDA8, 0xFF8B6F47, 0xFF3E2510,
            0xFF1F1305, 0xFF3A2410, 0xFF3A2410, 0xFF6E5430),

    LINEN("linen", "calendar_paper_linen", false,
            0xFFF4F6F9, 0xFFC0C6D0,
            0xFFFFFFFF, 0xFFC5CBD6, 0xFFEBF2FA, 0xFFE6EAEF,
            0xFF4A7BC8, 0xFF284B85, 0xFFFFFFFF,
            0xFFE2E6EC, 0xFFF2F5F9, 0xFF9EA6B4, 0xFF232830,
            0xFF1C2026, 0xFF3A424E, 0xFF232830, 0xFF6B7482),

    AGED("aged", "calendar_paper_aged", false,
            0xFFCAA878, 0xFF806038,
            0xFFD6B78A, 0xFF947044, 0xFFE6CB9E, 0xFFBE9C6E,
            0xFFD9872B, 0xFF6E380B, 0xFF1F1205,
            0xFFBA9666, 0xFFD4B282, 0xFF70502A, 0xFF2E1A08,
            0xFF221306, 0xFF3C2410, 0xFF331F0E, 0xFF634828),

    CHALKBOARD("chalkboard", "calendar_paper_chalkboard", true,
            0xFF24282E, 0xFF15181C,
            0xFF2D323A, 0xFF4C5462, 0xFF3B424D, 0xFF22262C,
            0xFF4B6B8A, 0xFF8AB4D8, 0xFFFFFFFF,
            0xFF343A44, 0xFF454D5A, 0xFF626C7C, 0xFFECEFF4,
            0xFFF2F5FA, 0xFFC8D0DC, 0xFFE6EAF0, 0xFF8F9AA8),

    BLUEPRINT("blueprint", "calendar_paper_blueprint", true,
            0xFF1B4478, 0xFF102C52,
            0xFF23528E, 0xFF538AD0, 0xFF2E66AD, 0xFF193C6A,
            0xFF3B82D6, 0xFFAAD2FF, 0xFFFFFFFF,
            0xFF255694, 0xFF346EB5, 0xFF6DA3E5, 0xFFF2F8FF,
            0xFFFFFFFF, 0xFFC4DFFF, 0xFFEBF4FF, 0xFF94BCE8),

    BOTANICAL("botanical", "calendar_paper_botanical", false,
            0xFFF6EBE5, 0xFFCBA6A0,
            0xFFFCF4EF, 0xFFD6B2AE, 0xFFFFFAF7, 0xFFEBDBD4,
            0xFFE28A9E, 0xFF9C4259, 0xFFFFFFFF,
            0xFFEDD8D2, 0xFFFAEBE6, 0xFFB88886, 0xFF4E2A32,
            0xFF4A202A, 0xFF6A3844, 0xFF4E2A32, 0xFF8F666E),

    FESTIVE("festive", "calendar_paper_festive", true,
            0xFF1A3E2A, 0xFFD4A745,
            0xFF214D35, 0xFF437D58, 0xFF2C6345, 0xFF163322,
            0xFFC4282C, 0xFFF5CC58, 0xFFFFFBF0,
            0xFF26543A, 0xFF346E4D, 0xFFD4A745, 0xFFFFF4D6,
            0xFFFFE49E, 0xFFB8E2C2, 0xFFF7F2E4, 0xFF8CB89A);

    private final String id;
    private final ResourceLocation blockSprite;
    private final boolean darkSurface;
    public final int guiBg;
    public final int guiBgBorder;
    public final int guiCellFill;
    public final int guiCellBorder;
    public final int guiCellHover;
    public final int guiCellOther;
    public final int guiTodayFill;
    public final int guiTodayBorder;
    public final int guiTextToday;
    public final int guiNavBg;
    public final int guiNavHover;
    public final int guiNavBorder;
    public final int guiTextNav;
    public final int guiTextHeader;
    public final int guiTextWeekday;
    public final int guiTextDay;
    public final int guiTextDayDim;

    CalendarPaper(String id, String spritePath, boolean darkSurface,
                  int guiBg, int guiBgBorder,
                  int guiCellFill, int guiCellBorder, int guiCellHover, int guiCellOther,
                  int guiTodayFill, int guiTodayBorder, int guiTextToday,
                  int guiNavBg, int guiNavHover, int guiNavBorder, int guiTextNav,
                  int guiTextHeader, int guiTextWeekday, int guiTextDay, int guiTextDayDim) {
        this.id = id;
        this.blockSprite = DataPackLang.rl(AboutTime.MOD_ID, "block/" + spritePath);
        this.darkSurface = darkSurface;
        this.guiBg = guiBg;
        this.guiBgBorder = guiBgBorder;
        this.guiCellFill = guiCellFill;
        this.guiCellBorder = guiCellBorder;
        this.guiCellHover = guiCellHover;
        this.guiCellOther = guiCellOther;
        this.guiTodayFill = guiTodayFill;
        this.guiTodayBorder = guiTodayBorder;
        this.guiTextToday = guiTextToday;
        this.guiNavBg = guiNavBg;
        this.guiNavHover = guiNavHover;
        this.guiNavBorder = guiNavBorder;
        this.guiTextNav = guiTextNav;
        this.guiTextHeader = guiTextHeader;
        this.guiTextWeekday = guiTextWeekday;
        this.guiTextDay = guiTextDay;
        this.guiTextDayDim = guiTextDayDim;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public ResourceLocation blockSprite() {
        return blockSprite;
    }

    public boolean isDarkSurface() {
        return darkSurface;
    }

    public int defaultOutsideTextColor() {
        return darkSurface ? 0xFFF2F4F8 : 0xFF1A1208;
    }

    public Component displayName() {
        return Component.translatable("abouttime.calendar.paper." + id);
    }

    public static CalendarPaper byName(String name) {
        if (name == null || name.isEmpty()) return PARCHMENT;
        String lower = name.toLowerCase(Locale.ROOT);
        for (CalendarPaper p : values()) {
            if (p.id.equals(lower)) return p;
        }
        return PARCHMENT;
    }
}
