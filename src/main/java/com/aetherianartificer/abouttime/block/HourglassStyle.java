package com.aetherianartificer.abouttime.block;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
//? if >=1.21 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
//?}

public record HourglassStyle(ResourceLocation metal, ResourceLocation sand) {
    public static final ResourceLocation DEFAULT_METAL = DataPackLang.rl("minecraft", "gold_block");
    public static final ResourceLocation DEFAULT_SAND = DataPackLang.rl("minecraft", "sand");
    public static final HourglassStyle DEFAULT = new HourglassStyle(DEFAULT_METAL, DEFAULT_SAND);

    public static final List<HourglassStyle> CREATIVE_PRESETS = List.of(
            DEFAULT,
            new HourglassStyle(DataPackLang.rl("minecraft", "iron_block"), DataPackLang.rl("minecraft", "red_sand")),
            new HourglassStyle(DataPackLang.rl("minecraft", "copper_block"), DEFAULT_SAND),
            new HourglassStyle(DataPackLang.rl("minecraft", "netherite_block"), DataPackLang.rl("minecraft", "soul_sand"))
    );

    private static final String TAG_METAL = "Metal";
    private static final String TAG_SAND = "Sand";
    private static final String LEGACY_NBT_STYLE = "abouttime_hourglass_style";

    //? if >=1.21 {
    public static final Codec<HourglassStyle> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.optionalFieldOf("metal", DEFAULT_METAL).forGetter(HourglassStyle::metal),
            ResourceLocation.CODEC.optionalFieldOf("sand", DEFAULT_SAND).forGetter(HourglassStyle::sand)
    ).apply(inst, HourglassStyle::new));

    public static final StreamCodec<ByteBuf, HourglassStyle> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, HourglassStyle::metal,
            ResourceLocation.STREAM_CODEC, HourglassStyle::sand,
            HourglassStyle::new
    );
    //?}

    // Lazy tag holder so 1.20.1 unit tests do not trigger Minecraft registry bootstrap.
    private static final class Tags {
        static final TagKey<Item> HOURGLASS_METALS = TagKey.create(Registries.ITEM,
                DataPackLang.rl(AboutTime.MOD_ID, "hourglass_metals"));
        static final TagKey<Item> HOURGLASS_SANDS = TagKey.create(Registries.ITEM,
                DataPackLang.rl(AboutTime.MOD_ID, "hourglass_sands"));
        static final TagKey<Item> HOURGLASS_GLASS = TagKey.create(Registries.ITEM,
                DataPackLang.rl(AboutTime.MOD_ID, "hourglass_glass"));
    }

    public static TagKey<Item> metalsTag() { return Tags.HOURGLASS_METALS; }
    public static TagKey<Item> sandsTag() { return Tags.HOURGLASS_SANDS; }
    public static TagKey<Item> glassTag() { return Tags.HOURGLASS_GLASS; }

    public HourglassStyle {
        metal = metal != null ? metal : DEFAULT_METAL;
        sand = sand != null ? sand : DEFAULT_SAND;
    }

    public boolean isDefault() {
        return DEFAULT_METAL.equals(metal) && DEFAULT_SAND.equals(sand);
    }

    public boolean isDefaultMetal() {
        return DEFAULT_METAL.equals(metal);
    }

    public boolean isDefaultSand() {
        return DEFAULT_SAND.equals(sand);
    }

    public void saveToTag(CompoundTag tag) {
        if (!DEFAULT_METAL.equals(metal)) tag.putString(TAG_METAL, metal.toString());
        else tag.remove(TAG_METAL);
        if (!DEFAULT_SAND.equals(sand)) tag.putString(TAG_SAND, sand.toString());
        else tag.remove(TAG_SAND);
    }

    public static HourglassStyle loadFromTag(@Nullable CompoundTag tag) {
        if (tag == null) return DEFAULT;
        ResourceLocation metal = tag.contains(TAG_METAL) ? DataPackLang.parseId(tag.getString(TAG_METAL)) : DEFAULT_METAL;
        ResourceLocation sand = tag.contains(TAG_SAND) ? DataPackLang.parseId(tag.getString(TAG_SAND)) : DEFAULT_SAND;
        return new HourglassStyle(metal, sand);
    }

    public static HourglassStyle getStyle(ItemStack stack) {
        if (stack.isEmpty()) return DEFAULT;
        //? if >=1.21 {
        HourglassStyle style = stack.get(AboutTimeRegistry.HOURGLASS_STYLE_COMPONENT.get());
        return style != null ? style : DEFAULT;
        //?} else {
        /*CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(LEGACY_NBT_STYLE, net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            return loadFromTag(tag.getCompound(LEGACY_NBT_STYLE));
        }
        return DEFAULT;
        *///?}
    }

    public static ItemStack withStyle(ItemStack stack, @Nullable HourglassStyle style) {
        HourglassStyle normalized = style != null ? style : DEFAULT;
        //? if >=1.21 {
        if (normalized.isDefault()) {
            stack.remove(AboutTimeRegistry.HOURGLASS_STYLE_COMPONENT.get());
        } else {
            stack.set(AboutTimeRegistry.HOURGLASS_STYLE_COMPONENT.get(), normalized);
        }
        //?} else {
        /*if (normalized.isDefault()) {
            if (stack.hasTag()) stack.getTag().remove(LEGACY_NBT_STYLE);
        } else {
            CompoundTag sub = new CompoundTag();
            normalized.saveToTag(sub);
            stack.getOrCreateTag().put(LEGACY_NBT_STYLE, sub);
        }
        *///?}
        return stack;
    }

    public static ItemStack makeStack(@Nullable HourglassStyle style) {
        return withStyle(new ItemStack(AboutTimeRegistry.HOURGLASS_ITEM.get()), style);
    }

    public static boolean isGlassIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.GLASS) || stack.is(Tags.HOURGLASS_GLASS);
    }

    @Nullable
    public static ResourceLocation resolveSandBlock(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (!stack.is(Tags.HOURGLASS_SANDS)) return null;
        if (stack.getItem() instanceof BlockItem bi) {
            return BuiltInRegistries.BLOCK.getKey(bi.getBlock());
        }
        return null;
    }

    @Nullable
    public static ResourceLocation resolveMetalBlock(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (!stack.is(Tags.HOURGLASS_METALS)) return null;
        Item item = stack.getItem();
        if (item == Items.GOLD_NUGGET || item == Items.GOLD_INGOT) return DEFAULT_METAL;
        if (item == Items.IRON_NUGGET || item == Items.IRON_INGOT) return DataPackLang.rl("minecraft", "iron_block");
        if (item == Items.COPPER_INGOT) return DataPackLang.rl("minecraft", "copper_block");
        if (item == Items.NETHERITE_SCRAP || item == Items.NETHERITE_INGOT) return DataPackLang.rl("minecraft", "netherite_block");
        if (item instanceof BlockItem bi) {
            return BuiltInRegistries.BLOCK.getKey(bi.getBlock());
        }
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        String material = extractMetalMaterial(itemId.getPath());
        if (material != null) {
            ResourceLocation candidate = findMetalBlock(itemId.getNamespace(), material);
            if (candidate != null) return candidate;
        }
        return DEFAULT_METAL;
    }

    @Nullable
    public static String extractMetalMaterial(String path) {
        if (path == null || path.isEmpty()) return null;
        if (path.endsWith("_nugget") && path.length() > 7) return path.substring(0, path.length() - 7);
        if (path.startsWith("nugget_") && path.length() > 7) return path.substring(7);
        if (path.endsWith("_ingot") && path.length() > 6) return path.substring(0, path.length() - 6);
        if (path.startsWith("ingot_") && path.length() > 6) return path.substring(6);
        if (path.endsWith("_scrap") && path.length() > 6) return path.substring(0, path.length() - 6);
        return null;
    }

    @Nullable
    private static ResourceLocation findMetalBlock(String ns, String material) {
        String[] candidates = {
                ns + ":" + material + "_block",
                ns + ":block_of_" + material,
                ns + ":storage_" + material,
                "minecraft:" + material + "_block"
        };
        for (String raw : candidates) {
            ResourceLocation rl = DataPackLang.parseId(raw);
            if (rl != null && BuiltInRegistries.BLOCK.containsKey(rl)) {
                Block b = BuiltInRegistries.BLOCK.get(rl);
                if (b != Blocks.AIR) return rl;
            }
        }
        return null;
    }

    public static Component displayName(ResourceLocation blockId) {
        Block block = BuiltInRegistries.BLOCK.get(blockId);
        if (block != Blocks.AIR) {
            return block.getName();
        }
        return Component.literal(blockId.getPath().replace('_', ' '));
    }
}
