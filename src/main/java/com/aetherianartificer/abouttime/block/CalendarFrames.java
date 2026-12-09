package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
//? if <1.21 {
/*import net.minecraft.nbt.CompoundTag;
*///?}

public final class CalendarFrames {
    public static final ResourceLocation DEFAULT_FRAME = DataPackLang.rl("minecraft", "dark_oak_planks");
    public static final String NBT_STYLE_KEY = "abouttime_style";

    public record StyleChange(CalendarStyle style, Component feedback, SoundEvent sound, boolean consumeItem) {}

    private static final class Tags {
        static final TagKey<Item> FRAMES =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_frames"));
        static final TagKey<Item> WOODS =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_frame_woods"));
        static final TagKey<Item> METALS =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_frame_metals"));
        static final TagKey<Item> STONES =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_frame_stones"));
        static final TagKey<Item> PAPER_LINEN =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_linen"));
        static final TagKey<Item> PAPER_AGED =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_aged"));
        static final TagKey<Item> PAPER_CHALKBOARD =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_chalkboard"));
        static final TagKey<Item> PAPER_BLUEPRINT =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_blueprint"));
        static final TagKey<Item> PAPER_BOTANICAL =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_botanical"));
        static final TagKey<Item> PAPER_FESTIVE =
                TagKey.create(Registries.ITEM, DataPackLang.rl(AboutTime.MOD_ID, "calendar_paper_festive"));
    }

    public static TagKey<Item> framesTag() { return Tags.FRAMES; }
    public static TagKey<Item> woodsTag() { return Tags.WOODS; }
    public static TagKey<Item> metalsTag() { return Tags.METALS; }
    public static TagKey<Item> stonesTag() { return Tags.STONES; }
    public static TagKey<Item> paperLinenTag() { return Tags.PAPER_LINEN; }
    public static TagKey<Item> paperAgedTag() { return Tags.PAPER_AGED; }
    public static TagKey<Item> paperChalkboardTag() { return Tags.PAPER_CHALKBOARD; }
    public static TagKey<Item> paperBlueprintTag() { return Tags.PAPER_BLUEPRINT; }
    public static TagKey<Item> paperBotanicalTag() { return Tags.PAPER_BOTANICAL; }
    public static TagKey<Item> paperFestiveTag() { return Tags.PAPER_FESTIVE; }

    public static final List<ResourceLocation> CREATIVE_PRESETS = List.of(
            DEFAULT_FRAME,
            DataPackLang.rl("minecraft", "oak_planks"),
            DataPackLang.rl("minecraft", "spruce_planks"),
            DataPackLang.rl("minecraft", "birch_planks"),
            DataPackLang.rl("minecraft", "jungle_planks"),
            DataPackLang.rl("minecraft", "acacia_planks"),
            DataPackLang.rl("minecraft", "mangrove_planks"),
            DataPackLang.rl("minecraft", "cherry_planks"),
            DataPackLang.rl("minecraft", "bamboo_planks"),
            DataPackLang.rl("minecraft", "crimson_planks"),
            DataPackLang.rl("minecraft", "warped_planks"),
            DataPackLang.rl("minecraft", "polished_deepslate"),
            DataPackLang.rl("minecraft", "iron_block"),
            DataPackLang.rl("minecraft", "cut_copper"),
            DataPackLang.rl("minecraft", "exposed_cut_copper"),
            DataPackLang.rl("minecraft", "weathered_cut_copper"),
            DataPackLang.rl("minecraft", "oxidized_cut_copper"),
            DataPackLang.rl("minecraft", "gold_block"),
            DataPackLang.rl("minecraft", "netherite_block")
    );

    private static final Map<ResourceLocation, ResourceLocation> VANILLA_INGOT_MAP = Map.of(
            DataPackLang.rl("minecraft", "iron_ingot"), DataPackLang.rl("minecraft", "iron_block"),
            DataPackLang.rl("minecraft", "gold_ingot"), DataPackLang.rl("minecraft", "gold_block"),
            DataPackLang.rl("minecraft", "copper_ingot"), DataPackLang.rl("minecraft", "cut_copper"),
            DataPackLang.rl("minecraft", "netherite_ingot"), DataPackLang.rl("minecraft", "netherite_block")
    );

    private CalendarFrames() {}

    public static boolean isDefault(@Nullable ResourceLocation frameId) {
        return frameId == null || DEFAULT_FRAME.equals(frameId);
    }

    public static CalendarStyle getStyle(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return CalendarStyle.DEFAULT;
        //? if >=1.21 {
        CalendarStyle stored = stack.get(AboutTimeRegistry.CALENDAR_STYLE_COMPONENT.get());
        return stored != null ? stored : CalendarStyle.DEFAULT;
        //?} else {
        /*CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(NBT_STYLE_KEY, 10)) {
            return CalendarStyle.loadFromTag(tag.getCompound(NBT_STYLE_KEY));
        }
        return CalendarStyle.DEFAULT;
        *///?}
    }

    public static ItemStack withStyle(ItemStack stack, @Nullable CalendarStyle style) {
        if (stack == null || stack.isEmpty()) return stack;
        //? if >=1.21 {
        if (style == null || style.isDefault()) {
            stack.remove(AboutTimeRegistry.CALENDAR_STYLE_COMPONENT.get());
        } else {
            stack.set(AboutTimeRegistry.CALENDAR_STYLE_COMPONENT.get(), style);
        }
        //?} else {
        /*if (style == null || style.isDefault()) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(NBT_STYLE_KEY);
                if (tag.isEmpty()) stack.setTag(null);
            }
        } else {
            CompoundTag styleTag = new CompoundTag();
            style.saveToTag(styleTag);
            stack.getOrCreateTag().put(NBT_STYLE_KEY, styleTag);
        }
        *///?}
        return stack;
    }

    public static ResourceLocation getFrame(ItemStack stack) {
        return getStyle(stack).frame();
    }

    public static ItemStack withFrame(ItemStack stack, @Nullable ResourceLocation frameId) {
        return withStyle(stack, getStyle(stack).withFrame(frameId));
    }

    public static ItemStack makeCalendarStack(@Nullable ResourceLocation frameId) {
        return withStyle(new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get()),
                CalendarStyle.DEFAULT.withFrame(frameId));
    }

    public static ItemStack makeCalendarStack(@Nullable CalendarStyle style) {
        return withStyle(new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get()), style);
    }

    public static Block resolveBlock(@Nullable ResourceLocation frameId) {
        if (frameId == null) return Blocks.DARK_OAK_PLANKS;
        Block block = BuiltInRegistries.BLOCK.getOptional(frameId).orElse(Blocks.DARK_OAK_PLANKS);
        return block == Blocks.AIR ? Blocks.DARK_OAK_PLANKS : block;
    }

    public static Component displayName(@Nullable ResourceLocation frameId) {
        return resolveBlock(frameId).getName();
    }

    public static SoundType soundType(@Nullable ResourceLocation frameId) {
        return resolveBlock(frameId).defaultBlockState().getSoundType();
    }

    public static Optional<StyleChange> applyMaterial(CalendarStyle current, ItemStack material, boolean allowTools) {
        if (material == null || material.isEmpty()) return Optional.empty();

        if (allowTools && material.is(Items.SHEARS)) {
            CalendarDisplayLayout next = current.layout().next();
            return Optional.of(new StyleChange(
                    current.withLayout(next),
                    Component.translatable("block.abouttime.calendar.styled_layout", next.displayName()),
                    SoundEvents.SHEEP_SHEAR,
                    false));
        }

        if (material.is(Items.GLOW_INK_SAC)) {
            if (current.glowing()) return Optional.empty();
            return Optional.of(new StyleChange(
                    current.withGlowing(true),
                    Component.translatable("block.abouttime.calendar.styled_glow_on"),
                    SoundEvents.GLOW_INK_SAC_USE,
                    true));
        }

        if (material.is(Items.INK_SAC)) {
            if (!current.glowing() && !current.goldInk()) return Optional.empty();
            return Optional.of(new StyleChange(
                    current.withGlowing(false).withGoldInk(false),
                    Component.translatable("block.abouttime.calendar.styled_ink_reset"),
                    SoundEvents.INK_SAC_USE,
                    true));
        }

        if (material.is(Items.GOLD_NUGGET)) {
            boolean next = !current.goldInk();
            return Optional.of(new StyleChange(
                    current.withGoldInk(next),
                    Component.translatable(next
                            ? "block.abouttime.calendar.styled_gold_on"
                            : "block.abouttime.calendar.styled_gold_off"),
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    true));
        }

        if (material.getItem() instanceof DyeItem dye) {
            DyeColor color = dye.getDyeColor();
            if (color == current.bannerColor()) return Optional.empty();
            return Optional.of(new StyleChange(
                    current.withBannerColor(color),
                    Component.translatable("block.abouttime.calendar.styled_banner",
                            Component.translatable("color.minecraft." + color.getName())),
                    SoundEvents.DYE_USE,
                    true));
        }

        Optional<CalendarPaper> paper = resolvePaperFromMaterial(material);
        if (paper.isPresent()) {
            CalendarPaper target = paper.get();
            if (target == current.paper()) return Optional.empty();
            return Optional.of(new StyleChange(
                    current.withPaper(target),
                    Component.translatable("block.abouttime.calendar.styled_paper", target.displayName()),
                    SoundEvents.BOOK_PAGE_TURN,
                    true));
        }

        Optional<ResourceLocation> frame = resolveFrameFromMaterial(material);
        if (frame.isPresent()) {
            ResourceLocation target = frame.get();
            if (target.equals(current.frame())) return Optional.empty();
            return Optional.of(new StyleChange(
                    current.withFrame(target),
                    Component.translatable("block.abouttime.calendar.reframed", displayName(target)),
                    soundType(target).getPlaceSound(),
                    true));
        }

        return Optional.empty();
    }

    public static Optional<CalendarPaper> resolvePaperFromMaterial(ItemStack material) {
        if (material == null || material.isEmpty()) return Optional.empty();
        if (material.is(Items.PAPER)) return Optional.of(CalendarPaper.PARCHMENT);
        if (material.is(Tags.PAPER_LINEN)) return Optional.of(CalendarPaper.LINEN);
        if (material.is(Tags.PAPER_AGED)) return Optional.of(CalendarPaper.AGED);
        if (material.is(Tags.PAPER_CHALKBOARD)) return Optional.of(CalendarPaper.CHALKBOARD);
        if (material.is(Tags.PAPER_BLUEPRINT)) return Optional.of(CalendarPaper.BLUEPRINT);
        if (material.is(Tags.PAPER_BOTANICAL)) return Optional.of(CalendarPaper.BOTANICAL);
        if (material.is(Tags.PAPER_FESTIVE)) return Optional.of(CalendarPaper.FESTIVE);
        return Optional.empty();
    }

    public static Optional<ResourceLocation> resolveFrameFromMaterial(ItemStack material) {
        if (material == null || material.isEmpty()) return Optional.empty();
        if (!material.is(Tags.FRAMES)) return Optional.empty();

        Item item = material.getItem();
        if (item instanceof BlockItem bi) {
            Block block = bi.getBlock();
            if (block == Blocks.AIR) return Optional.empty();
            return Optional.of(BuiltInRegistries.BLOCK.getKey(block));
        }

        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        ResourceLocation vanillaMapped = VANILLA_INGOT_MAP.get(itemId);
        if (vanillaMapped != null) return Optional.of(vanillaMapped);

        String mat = extractIngotMaterial(itemId.getPath());
        if (mat != null) {
            Optional<ResourceLocation> direct = findBlockForMaterial(itemId.getNamespace(), mat);
            if (direct.isPresent()) return direct;
            Optional<ResourceLocation> tagged = findTaggedStorageBlock(mat);
            if (tagged.isPresent()) return tagged;
        }

        for (TagKey<Item> tag : material.getTags().toList()) {
            ResourceLocation tagId = tag.location();
            if ((tagId.getNamespace().equals("c") || tagId.getNamespace().equals("forge"))
                    && tagId.getPath().startsWith("ingots/")) {
                String tagMat = tagId.getPath().substring("ingots/".length());
                if (!tagMat.isEmpty()) {
                    Optional<ResourceLocation> direct = findBlockForMaterial(itemId.getNamespace(), tagMat);
                    if (direct.isPresent()) return direct;
                    Optional<ResourceLocation> tagged = findTaggedStorageBlock(tagMat);
                    if (tagged.isPresent()) return tagged;
                }
            }
        }
        return Optional.empty();
    }

    @Nullable
    public static String extractIngotMaterial(String path) {
        if (path == null || path.isEmpty()) return null;
        if (path.endsWith("_ingot") && path.length() > "_ingot".length()) {
            return path.substring(0, path.length() - "_ingot".length());
        }
        if (path.startsWith("ingot_") && path.length() > "ingot_".length()) {
            return path.substring("ingot_".length());
        }
        return null;
    }

    private static Optional<ResourceLocation> findBlockForMaterial(String namespace, String mat) {
        String[] candidates = { mat + "_block", "block_" + mat, "cut_" + mat, mat + "_bricks" };
        for (String candidate : candidates) {
            ResourceLocation id = DataPackLang.parseId(namespace + ":" + candidate);
            if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) {
                Block b = BuiltInRegistries.BLOCK.get(id);
                if (b != Blocks.AIR) return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    private static Optional<ResourceLocation> findTaggedStorageBlock(String mat) {
        String[] tagNamespaces = { "c", "forge" };
        for (String ns : tagNamespaces) {
            ResourceLocation tagRl = DataPackLang.parseId(ns + ":storage_blocks/" + mat);
            if (tagRl == null) continue;
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagRl);
            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(tagKey)) {
                if (holder.value() instanceof BlockItem bi && bi.getBlock() != Blocks.AIR) {
                    return Optional.of(BuiltInRegistries.BLOCK.getKey(bi.getBlock()));
                }
            }
        }
        return Optional.empty();
    }
}
