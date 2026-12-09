package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
//? if >=1.21 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?}

public record CalendarStyle(
        ResourceLocation frame,
        CalendarPaper paper,
        DyeColor bannerColor,
        CalendarDisplayLayout layout,
        boolean glowing,
        boolean goldInk
) {
    public static final CalendarStyle DEFAULT = new CalendarStyle(
            CalendarFrames.DEFAULT_FRAME,
            CalendarPaper.PARCHMENT,
            DyeColor.RED,
            CalendarDisplayLayout.CLASSIC,
            false,
            false
    );

    private static final String TAG_FRAME = "Frame";
    private static final String TAG_PAPER = "Paper";
    private static final String TAG_BANNER = "BannerColor";
    private static final String TAG_LAYOUT = "Layout";
    private static final String TAG_GLOWING = "Glowing";
    private static final String TAG_GOLD_INK = "GoldInk";

    //? if >=1.21 {
    public static final Codec<CalendarStyle> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.optionalFieldOf("frame", CalendarFrames.DEFAULT_FRAME).forGetter(CalendarStyle::frame),
            Codec.STRING.xmap(CalendarPaper::byName, CalendarPaper::getSerializedName)
                    .optionalFieldOf("paper", CalendarPaper.PARCHMENT).forGetter(CalendarStyle::paper),
            DyeColor.CODEC.optionalFieldOf("banner_color", DyeColor.RED).forGetter(CalendarStyle::bannerColor),
            Codec.STRING.xmap(CalendarDisplayLayout::byName, CalendarDisplayLayout::getSerializedName)
                    .optionalFieldOf("layout", CalendarDisplayLayout.CLASSIC).forGetter(CalendarStyle::layout),
            Codec.BOOL.optionalFieldOf("glowing", false).forGetter(CalendarStyle::glowing),
            Codec.BOOL.optionalFieldOf("gold_ink", false).forGetter(CalendarStyle::goldInk)
    ).apply(inst, CalendarStyle::new));

    public static final StreamCodec<ByteBuf, CalendarStyle> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, CalendarStyle::frame,
            ByteBufCodecs.VAR_INT.map(i -> CalendarPaper.values()[Math.max(0, Math.min(i, CalendarPaper.values().length - 1))], Enum::ordinal), CalendarStyle::paper,
            DyeColor.STREAM_CODEC, CalendarStyle::bannerColor,
            ByteBufCodecs.VAR_INT.map(i -> CalendarDisplayLayout.values()[Math.max(0, Math.min(i, CalendarDisplayLayout.values().length - 1))], Enum::ordinal), CalendarStyle::layout,
            ByteBufCodecs.BOOL, CalendarStyle::glowing,
            ByteBufCodecs.BOOL, CalendarStyle::goldInk,
            CalendarStyle::new
    );
    //?}

    public CalendarStyle {
        frame = frame != null ? frame : CalendarFrames.DEFAULT_FRAME;
        paper = paper != null ? paper : CalendarPaper.PARCHMENT;
        bannerColor = bannerColor != null ? bannerColor : DyeColor.RED;
        layout = layout != null ? layout : CalendarDisplayLayout.CLASSIC;
    }

    public boolean isDefault() {
        return equals(DEFAULT);
    }

    public CalendarStyle withFrame(@Nullable ResourceLocation next) {
        return new CalendarStyle(next != null ? next : CalendarFrames.DEFAULT_FRAME, paper, bannerColor, layout, glowing, goldInk);
    }

    public CalendarStyle withPaper(CalendarPaper next) {
        return new CalendarStyle(frame, next, bannerColor, layout, glowing, goldInk);
    }

    public CalendarStyle withBannerColor(DyeColor next) {
        return new CalendarStyle(frame, paper, next, layout, glowing, goldInk);
    }

    public CalendarStyle withLayout(CalendarDisplayLayout next) {
        return new CalendarStyle(frame, paper, bannerColor, next, glowing, goldInk);
    }

    public CalendarStyle withGlowing(boolean next) {
        return new CalendarStyle(frame, paper, bannerColor, layout, next, goldInk);
    }

    public CalendarStyle withGoldInk(boolean next) {
        return new CalendarStyle(frame, paper, bannerColor, layout, glowing, next);
    }

    public void saveToTag(CompoundTag tag) {
        if (!CalendarFrames.DEFAULT_FRAME.equals(frame)) {
            tag.putString(TAG_FRAME, frame.toString());
        } else {
            tag.remove(TAG_FRAME);
        }
        if (paper != CalendarPaper.PARCHMENT) {
            tag.putString(TAG_PAPER, paper.getSerializedName());
        } else {
            tag.remove(TAG_PAPER);
        }
        if (bannerColor != DyeColor.RED) {
            tag.putString(TAG_BANNER, bannerColor.getName());
        } else {
            tag.remove(TAG_BANNER);
        }
        if (layout != CalendarDisplayLayout.CLASSIC) {
            tag.putString(TAG_LAYOUT, layout.getSerializedName());
        } else {
            tag.remove(TAG_LAYOUT);
        }
        if (glowing) tag.putBoolean(TAG_GLOWING, true); else tag.remove(TAG_GLOWING);
        if (goldInk) tag.putBoolean(TAG_GOLD_INK, true); else tag.remove(TAG_GOLD_INK);
    }

    public static CalendarStyle loadFromTag(@Nullable CompoundTag tag) {
        if (tag == null) return DEFAULT;
        ResourceLocation frame = tag.contains(TAG_FRAME)
                ? DataPackLang.parseId(tag.getString(TAG_FRAME))
                : CalendarFrames.DEFAULT_FRAME;
        CalendarPaper paper = tag.contains(TAG_PAPER)
                ? CalendarPaper.byName(tag.getString(TAG_PAPER))
                : CalendarPaper.PARCHMENT;
        DyeColor banner = tag.contains(TAG_BANNER)
                ? DyeColor.byName(tag.getString(TAG_BANNER), DyeColor.RED)
                : DyeColor.RED;
        CalendarDisplayLayout layout = tag.contains(TAG_LAYOUT)
                ? CalendarDisplayLayout.byName(tag.getString(TAG_LAYOUT))
                : CalendarDisplayLayout.CLASSIC;
        boolean glowing = tag.getBoolean(TAG_GLOWING);
        boolean goldInk = tag.getBoolean(TAG_GOLD_INK);
        return new CalendarStyle(frame, paper, banner, layout, glowing, goldInk);
    }

    public static int bannerRgb(DyeColor color) {
        //? if >=1.21 {
        return color.getTextureDiffuseColor() & 0x00FFFFFF;
        //?} else {
        /*float[] c = color.getTextureDiffuseColors();
        int r = Math.min(255, Math.max(0, Math.round(c[0] * 255f)));
        int g = Math.min(255, Math.max(0, Math.round(c[1] * 255f)));
        int b = Math.min(255, Math.max(0, Math.round(c[2] * 255f)));
        return (r << 16) | (g << 8) | b;
        *///?}
    }

    public static boolean isLightColor(int rgb) {
        int r = (rgb >>> 16) & 0xFF;
        int g = (rgb >>> 8) & 0xFF;
        int b = rgb & 0xFF;
        return (r * 299 + g * 587 + b * 114) > 165_000;
    }
}
