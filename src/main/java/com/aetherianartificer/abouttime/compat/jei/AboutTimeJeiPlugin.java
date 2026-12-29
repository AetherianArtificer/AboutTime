package com.aetherianartificer.abouttime.compat.jei;

import com.aetherianartificer.abouttime.AboutTime;
import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.block.HourglassStyle;
import com.aetherianartificer.abouttime.data.DataPackLang;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//? if >=1.21 {
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
//?}

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@JeiPlugin
public final class AboutTimeJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = DataPackLang.rl(AboutTime.MOD_ID, "jei_plugin");
    private static final int MAX_EXTRA_MODDED_METALS = 16;
    private static final int MAX_EXTRA_MODDED_SANDS = 6;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        //? if >=1.21 {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        //?} else {
        /*List<CraftingRecipe> recipes = new ArrayList<>();
        *///?}

        addHourglassRecipes(recipes);
        addCalendarPaperRecipes(recipes);
        addCalendarFrameRecipes(recipes);
        addCalendarBannerDyeRecipes(recipes);
        addCalendarInkRecipes(recipes);

        if (!recipes.isEmpty()) {
            registration.addRecipes(RecipeTypes.CRAFTING, recipes);
        }

        registration.addIngredientInfo(
                new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.abouttime.info.calendar")
        );
        registration.addIngredientInfo(
                new ItemStack(AboutTimeRegistry.POCKET_CALENDAR_ITEM.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.abouttime.info.pocket_calendar")
        );
        registration.addIngredientInfo(
                new ItemStack(AboutTimeRegistry.HOURGLASS_ITEM.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.abouttime.info.hourglass")
        );
        registration.addIngredientInfo(
                new ItemStack(AboutTimeRegistry.DATE_DETECTOR_ITEM.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.abouttime.info.date_detector")
        );
        registration.addIngredientInfo(
                new ItemStack(AboutTimeRegistry.SHIFT_BOARD_ITEM.get()),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.abouttime.info.shift_board")
        );
    }

    //? if >=1.21 {
    private static void addHourglassRecipes(List<RecipeHolder<CraftingRecipe>> out) {
    //?} else {
    /*private static void addHourglassRecipes(List<CraftingRecipe> out) {
    *///?}
        Ingredient glass = tagOrFallback(HourglassStyle.glassTag(), Items.GLASS);

        Map<ResourceLocation, List<Item>> metals = new LinkedHashMap<>();
        metals.put(HourglassStyle.DEFAULT_METAL, new ArrayList<>(List.of(Items.GOLD_NUGGET, Items.GOLD_INGOT)));
        metals.put(DataPackLang.rl("minecraft", "iron_block"), new ArrayList<>(List.of(Items.IRON_NUGGET, Items.IRON_INGOT)));
        metals.put(DataPackLang.rl("minecraft", "copper_block"), new ArrayList<>(List.of(Items.COPPER_INGOT)));
        metals.put(DataPackLang.rl("minecraft", "netherite_block"), new ArrayList<>(List.of(Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT)));

        int extraMetals = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(HourglassStyle.metalsTag())) {
            Item item = holder.value();
            ResourceLocation blockId = HourglassStyle.resolveMetalBlock(new ItemStack(item));
            if (blockId == null) continue;
            List<Item> existing = metals.get(blockId);
            if (existing != null) {
                if (!existing.contains(item)) existing.add(item);
            } else if (extraMetals < MAX_EXTRA_MODDED_METALS) {
                metals.put(blockId, new ArrayList<>(List.of(item)));
                extraMetals++;
            }
        }

        Map<ResourceLocation, Item> sands = new LinkedHashMap<>();
        sands.put(HourglassStyle.DEFAULT_SAND, Items.SAND);
        sands.put(DataPackLang.rl("minecraft", "red_sand"), Items.RED_SAND);
        sands.put(DataPackLang.rl("minecraft", "soul_sand"), Items.SOUL_SAND);

        int extraSands = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(HourglassStyle.sandsTag())) {
            Item item = holder.value();
            ResourceLocation blockId = HourglassStyle.resolveSandBlock(new ItemStack(item));
            if (blockId == null || sands.containsKey(blockId)) continue;
            if (extraSands < MAX_EXTRA_MODDED_SANDS) {
                sands.put(blockId, item);
                extraSands++;
            }
        }

        for (Map.Entry<ResourceLocation, List<Item>> metalEntry : metals.entrySet()) {
            ResourceLocation metalBlock = metalEntry.getKey();
            Ingredient metalIng = Ingredient.of(metalEntry.getValue().stream().map(ItemStack::new));
            for (Map.Entry<ResourceLocation, Item> sandEntry : sands.entrySet()) {
                ResourceLocation sandBlock = sandEntry.getKey();
                Ingredient sandIng = Ingredient.of(sandEntry.getValue());
                ItemStack result = HourglassStyle.makeStack(new HourglassStyle(metalBlock, sandBlock));
                String path = "jei/hourglass/" + safePath(metalBlock) + "_" + safePath(sandBlock);
                addShaped(out, DataPackLang.rl(AboutTime.MOD_ID, path), "abouttime:hourglass",
                        metalIng, glass, sandIng, result);
            }
        }
    }

    //? if >=1.21 {
    private static void addCalendarPaperRecipes(List<RecipeHolder<CraftingRecipe>> out) {
    //?} else {
    /*private static void addCalendarPaperRecipes(List<CraftingRecipe> out) {
    *///?}
        ItemStack baseCal = new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get());
        ItemStack agedCal = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withPaper(CalendarPaper.AGED));

        addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_paper/parchment"), "abouttime:calendar_paper",
                Ingredient.of(agedCal), Ingredient.of(Items.PAPER),
                CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withPaper(CalendarPaper.PARCHMENT)));

        addPaperVariant(out, baseCal, CalendarPaper.LINEN, CalendarFrames.paperLinenTag(), Items.WHITE_WOOL, null);
        addPaperVariant(out, baseCal, CalendarPaper.AGED, CalendarFrames.paperAgedTag(), Items.HONEYCOMB, Items.LEATHER);
        addPaperVariant(out, baseCal, CalendarPaper.CHALKBOARD, CalendarFrames.paperChalkboardTag(), Items.CHARCOAL, null);
        addPaperVariant(out, baseCal, CalendarPaper.BLUEPRINT, CalendarFrames.paperBlueprintTag(), Items.LAPIS_LAZULI, null);
        addPaperVariant(out, baseCal, CalendarPaper.BOTANICAL, CalendarFrames.paperBotanicalTag(), Items.POPPY, null);
        addPaperVariant(out, baseCal, CalendarPaper.FESTIVE, CalendarFrames.paperFestiveTag(), Items.SWEET_BERRIES, null);
    }

    //? if >=1.21 {
    private static void addPaperVariant(List<RecipeHolder<CraftingRecipe>> out, ItemStack baseCal,
                                        CalendarPaper paper, TagKey<Item> tag, Item fallback,
                                        @org.jetbrains.annotations.Nullable Item excludeInCrafting) {
    //?} else {
    /*private static void addPaperVariant(List<CraftingRecipe> out, ItemStack baseCal,
                                        CalendarPaper paper, TagKey<Item> tag, Item fallback,
                                        @org.jetbrains.annotations.Nullable Item excludeInCrafting) {
    *///?}
        addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_paper/" + paper.name().toLowerCase(Locale.ROOT)),
                "abouttime:calendar_paper",
                Ingredient.of(baseCal),
                tagOrFallback(tag, fallback, excludeInCrafting),
                CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withPaper(paper)));
    }

    //? if >=1.21 {
    private static void addCalendarFrameRecipes(List<RecipeHolder<CraftingRecipe>> out) {
    //?} else {
    /*private static void addCalendarFrameRecipes(List<CraftingRecipe> out) {
    *///?}
        ItemStack defaultCal = new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get());
        ItemStack oakCal = CalendarFrames.makeCalendarStack(DataPackLang.rl("minecraft", "oak_planks"));

        Map<ResourceLocation, Item> ingotByBlock = Map.of(
                DataPackLang.rl("minecraft", "iron_block"), Items.IRON_INGOT,
                DataPackLang.rl("minecraft", "gold_block"), Items.GOLD_INGOT,
                DataPackLang.rl("minecraft", "cut_copper"), Items.COPPER_INGOT,
                DataPackLang.rl("minecraft", "netherite_block"), Items.NETHERITE_INGOT
        );

        for (ResourceLocation frameId : CalendarFrames.CREATIVE_PRESETS) {
            Block block = BuiltInRegistries.BLOCK.get(frameId);
            if (block == Blocks.AIR) continue;
            Item blockItem = block.asItem();
            if (blockItem == Items.AIR) continue;

            Item ingot = ingotByBlock.get(frameId);
            Ingredient mat = ingot != null
                    ? Ingredient.of(blockItem, ingot)
                    : Ingredient.of(blockItem);
            ItemStack inputCal = CalendarFrames.DEFAULT_FRAME.equals(frameId) ? oakCal : defaultCal;
            ItemStack result = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withFrame(frameId));

            addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_frame/" + safePath(frameId)),
                    "abouttime:calendar_frame",
                    Ingredient.of(inputCal), mat, result);
        }
    }

    //? if >=1.21 {
    private static void addCalendarBannerDyeRecipes(List<RecipeHolder<CraftingRecipe>> out) {
    //?} else {
    /*private static void addCalendarBannerDyeRecipes(List<CraftingRecipe> out) {
    *///?}
        ItemStack defaultCal = new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get());
        ItemStack blueCal = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withBannerColor(DyeColor.BLUE));

        for (DyeColor color : DyeColor.values()) {
            DyeItem dye = DyeItem.byColor(color);
            ItemStack inputCal = color == CalendarStyle.DEFAULT.bannerColor() ? blueCal : defaultCal;
            ItemStack result = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withBannerColor(color));
            addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_banner/" + color.getName()),
                    "abouttime:calendar_banner",
                    Ingredient.of(inputCal), Ingredient.of(dye), result);
        }
    }

    //? if >=1.21 {
    private static void addCalendarInkRecipes(List<RecipeHolder<CraftingRecipe>> out) {
    //?} else {
    /*private static void addCalendarInkRecipes(List<CraftingRecipe> out) {
    *///?}
        ItemStack defaultCal = new ItemStack(AboutTimeRegistry.CALENDAR_ITEM.get());
        ItemStack glowingCal = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withGlowing(true));
        ItemStack goldCal = CalendarFrames.makeCalendarStack(CalendarStyle.DEFAULT.withGoldInk(true));

        addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_ink/glow"), "abouttime:calendar_ink",
                Ingredient.of(defaultCal), Ingredient.of(Items.GLOW_INK_SAC), glowingCal);
        addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_ink/gold_leaf"), "abouttime:calendar_ink",
                Ingredient.of(defaultCal), Ingredient.of(Items.GOLD_NUGGET), goldCal);
        addShapeless(out, DataPackLang.rl(AboutTime.MOD_ID, "jei/calendar_ink/reset"), "abouttime:calendar_ink",
                Ingredient.of(glowingCal), Ingredient.of(Items.INK_SAC), defaultCal);
    }

    private static Ingredient tagOrFallback(TagKey<Item> tag, Item fallback) {
        return tagOrFallback(tag, fallback, null);
    }

    private static Ingredient tagOrFallback(TagKey<Item> tag, Item fallback, @org.jetbrains.annotations.Nullable Item exclude) {
        List<ItemStack> tagged = new ArrayList<>();
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
            if (exclude != null && holder.value() == exclude) continue;
            tagged.add(new ItemStack(holder.value()));
        }
        if (!tagged.isEmpty()) {
            return Ingredient.of(tagged.stream());
        }
        return Ingredient.of(fallback);
    }

    private static String safePath(ResourceLocation id) {
        return id.getNamespace() + "_" + id.getPath().replace('/', '_');
    }

    //? if >=1.21 {
    private static void addShaped(List<RecipeHolder<CraftingRecipe>> out, ResourceLocation id, String group,
                                  Ingredient metal, Ingredient glass, Ingredient sand, ItemStack result) {
        ShapedRecipePattern pattern = ShapedRecipePattern.of(
                Map.of('N', metal, 'G', glass, 'S', sand),
                List.of("NNN", "GSG", "NNN")
        );
        out.add(new RecipeHolder<>(id, new ShapedRecipe(group, CraftingBookCategory.MISC, pattern, result)));
    }

    private static void addShapeless(List<RecipeHolder<CraftingRecipe>> out, ResourceLocation id, String group,
                                     Ingredient first, Ingredient second, ItemStack result) {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(first);
        list.add(second);
        out.add(new RecipeHolder<>(id, new ShapelessRecipe(group, CraftingBookCategory.MISC, result, list)));
    }
    //?} else {
    /*private static void addShaped(List<CraftingRecipe> out, ResourceLocation id, String group,
                                  Ingredient metal, Ingredient glass, Ingredient sand, ItemStack result) {
        NonNullList<Ingredient> grid = NonNullList.of(Ingredient.EMPTY,
                metal, metal, metal,
                glass, sand, glass,
                metal, metal, metal);
        out.add(new ShapedRecipe(id, group, CraftingBookCategory.MISC, 3, 3, grid, result));
    }

    private static void addShapeless(List<CraftingRecipe> out, ResourceLocation id, String group,
                                     Ingredient first, Ingredient second, ItemStack result) {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(first);
        list.add(second);
        out.add(new ShapelessRecipe(id, group, CraftingBookCategory.MISC, result, list));
    }
    *///?}
}
