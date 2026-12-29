package com.aetherianartificer.abouttime;

import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarPaper;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import com.aetherianartificer.abouttime.block.DateDetectorBlock;
import com.aetherianartificer.abouttime.block.DateDetectorBlockEntity;
import com.aetherianartificer.abouttime.block.HourglassBlock;
import com.aetherianartificer.abouttime.block.HourglassBlockEntity;
import com.aetherianartificer.abouttime.block.HourglassStyle;
import com.aetherianartificer.abouttime.block.ShiftBoardBlock;
import com.aetherianartificer.abouttime.data.DataPackLang;
import com.aetherianartificer.abouttime.item.CalendarBlockItem;
import com.aetherianartificer.abouttime.item.HourglassBlockItem;
import com.aetherianartificer.abouttime.item.PocketCalendarItem;
import com.aetherianartificer.abouttime.recipe.CalendarFramingRecipe;
import com.aetherianartificer.abouttime.recipe.HourglassCraftingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Supplier;
//? if neoforge {
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
//?} else if forge {
/*import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;
*///?}

public final class AboutTimeRegistry {
    private static final ResourceLocation LEGACY_CALENDAR_ID = DataPackLang.rl("townstead", "calendar");

    //? if neoforge {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AboutTime.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AboutTime.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AboutTime.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AboutTime.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AboutTime.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CalendarStyle>> CALENDAR_STYLE_COMPONENT =
            DATA_COMPONENTS.registerComponentType("calendar_style", builder -> builder
                    .persistent(CalendarStyle.CODEC)
                    .networkSynchronized(CalendarStyle.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HourglassStyle>> HOURGLASS_STYLE_COMPONENT =
            DATA_COMPONENTS.registerComponentType("hourglass_style", builder -> builder
                    .persistent(HourglassStyle.CODEC)
                    .networkSynchronized(HourglassStyle.STREAM_CODEC));

    public static final DeferredBlock<CalendarBlock> CALENDAR_BLOCK = BLOCKS.register("calendar",
            () -> new CalendarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<CalendarBlockItem> CALENDAR_ITEM = ITEMS.register("calendar",
            () -> new CalendarBlockItem(CALENDAR_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CalendarBlockEntity>> CALENDAR_BE =
            BLOCK_ENTITIES.register("calendar", () -> BlockEntityType.Builder
                    .of(CalendarBlockEntity::new, CALENDAR_BLOCK.get()).build(null));

    public static final DeferredItem<PocketCalendarItem> POCKET_CALENDAR_ITEM = ITEMS.register("pocket_calendar",
            () -> new PocketCalendarItem(new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<DateDetectorBlock> DATE_DETECTOR_BLOCK = BLOCKS.register("date_detector",
            () -> new DateDetectorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> DATE_DETECTOR_ITEM = ITEMS.registerSimpleBlockItem("date_detector", DATE_DETECTOR_BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DateDetectorBlockEntity>> DATE_DETECTOR_BE =
            BLOCK_ENTITIES.register("date_detector",
                    () -> BlockEntityType.Builder.of(DateDetectorBlockEntity::new, DATE_DETECTOR_BLOCK.get()).build(null));

    public static final DeferredBlock<HourglassBlock> HOURGLASS_BLOCK = BLOCKS.register("hourglass",
            () -> new HourglassBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(0.5F).sound(SoundType.GLASS).noOcclusion()));
    public static final DeferredItem<HourglassBlockItem> HOURGLASS_ITEM = ITEMS.register("hourglass",
            () -> new HourglassBlockItem(HOURGLASS_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HourglassBlockEntity>> HOURGLASS_BE =
            BLOCK_ENTITIES.register("hourglass",
                    () -> BlockEntityType.Builder.of(HourglassBlockEntity::new, HOURGLASS_BLOCK.get()).build(null));

    public static final DeferredBlock<ShiftBoardBlock> SHIFT_BOARD_BLOCK = BLOCKS.register("shift_board",
            () -> new ShiftBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(1.5F, 1200.0F).sound(SoundType.WOOD).noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> SHIFT_BOARD_ITEM = ITEMS.registerSimpleBlockItem("shift_board", SHIFT_BOARD_BLOCK);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CalendarFramingRecipe>> CALENDAR_FRAMING_RECIPE =
            RECIPE_SERIALIZERS.register("calendar_framing", () -> new SimpleCraftingRecipeSerializer<>(CalendarFramingRecipe::new));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HourglassCraftingRecipe>> HOURGLASS_CRAFTING_RECIPE =
            RECIPE_SERIALIZERS.register("hourglass_crafting", () -> new SimpleCraftingRecipeSerializer<>(HourglassCraftingRecipe::new));
    //?} else if forge {
    /*public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AboutTime.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AboutTime.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AboutTime.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, AboutTime.MOD_ID);

    public static final RegistryObject<CalendarBlock> CALENDAR_BLOCK = BLOCKS.register("calendar",
            () -> new CalendarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<CalendarBlockItem> CALENDAR_ITEM = ITEMS.register("calendar",
            () -> new CalendarBlockItem(CALENDAR_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CalendarBlockEntity>> CALENDAR_BE =
            BLOCK_ENTITIES.register("calendar", () -> BlockEntityType.Builder
                    .of(CalendarBlockEntity::new, CALENDAR_BLOCK.get()).build(null));

    public static final RegistryObject<PocketCalendarItem> POCKET_CALENDAR_ITEM = ITEMS.register("pocket_calendar",
            () -> new PocketCalendarItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<DateDetectorBlock> DATE_DETECTOR_BLOCK = BLOCKS.register("date_detector",
            () -> new DateDetectorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<BlockItem> DATE_DETECTOR_ITEM = ITEMS.register("date_detector",
            () -> new BlockItem(DATE_DETECTOR_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<DateDetectorBlockEntity>> DATE_DETECTOR_BE =
            BLOCK_ENTITIES.register("date_detector",
                    () -> BlockEntityType.Builder.of(DateDetectorBlockEntity::new, DATE_DETECTOR_BLOCK.get()).build(null));

    public static final RegistryObject<HourglassBlock> HOURGLASS_BLOCK = BLOCKS.register("hourglass",
            () -> new HourglassBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(0.5F).sound(SoundType.GLASS).noOcclusion()));
    public static final RegistryObject<HourglassBlockItem> HOURGLASS_ITEM = ITEMS.register("hourglass",
            () -> new HourglassBlockItem(HOURGLASS_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<HourglassBlockEntity>> HOURGLASS_BE =
            BLOCK_ENTITIES.register("hourglass",
                    () -> BlockEntityType.Builder.of(HourglassBlockEntity::new, HOURGLASS_BLOCK.get()).build(null));

    public static final RegistryObject<ShiftBoardBlock> SHIFT_BOARD_BLOCK = BLOCKS.register("shift_board",
            () -> new ShiftBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(1.5F, 1200.0F).sound(SoundType.WOOD).noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<BlockItem> SHIFT_BOARD_ITEM = ITEMS.register("shift_board",
            () -> new BlockItem(SHIFT_BOARD_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<RecipeSerializer<CalendarFramingRecipe>> CALENDAR_FRAMING_RECIPE =
            RECIPE_SERIALIZERS.register("calendar_framing", () -> new SimpleCraftingRecipeSerializer<>(CalendarFramingRecipe::new));
    public static final RegistryObject<RecipeSerializer<HourglassCraftingRecipe>> HOURGLASS_CRAFTING_RECIPE =
            RECIPE_SERIALIZERS.register("hourglass_crafting", () -> new SimpleCraftingRecipeSerializer<>(HourglassCraftingRecipe::new));
    *///?}

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AboutTime.MOD_ID);

    public static final Supplier<CreativeModeTab> ABOUT_TIME_TAB = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.abouttime"))
                    .icon(() -> new ItemStack(CALENDAR_ITEM.get()))
                    .displayItems((params, output) -> {
                        for (ResourceLocation preset : CalendarFrames.CREATIVE_PRESETS) {
                            output.accept(CalendarFrames.makeCalendarStack(preset));
                        }
                        output.accept(CalendarFrames.makeCalendarStack(
                                CalendarStyle.DEFAULT
                                        .withFrame(DataPackLang.rl("minecraft", "spruce_planks"))
                                        .withPaper(CalendarPaper.FESTIVE)
                                        .withGoldInk(true)));
                        output.accept(POCKET_CALENDAR_ITEM.get());
                        output.accept(DATE_DETECTOR_ITEM.get());
                        output.accept(SHIFT_BOARD_ITEM.get());
                        for (HourglassStyle preset : HourglassStyle.CREATIVE_PRESETS) {
                            output.accept(HourglassStyle.makeStack(preset));
                        }
                    })
                    .build());

    private AboutTimeRegistry() {}

    static void register(IEventBus modBus) {
        //? if neoforge {
        ResourceLocation target = DataPackLang.rl(AboutTime.MOD_ID, "calendar");
        BLOCKS.addAlias(LEGACY_CALENDAR_ID, target);
        ITEMS.addAlias(LEGACY_CALENDAR_ID, target);
        BLOCK_ENTITIES.addAlias(LEGACY_CALENDAR_ID, target);
        DATA_COMPONENTS.register(modBus);
        //?}
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        CREATIVE_MODE_TABS.register(modBus);
    }

    //? if forge {
    /*// Recipes and loot look ids up through the registry's aliases.
    static void onRegister(RegisterEvent event) {
        if (hasCalendar(event.getRegistryKey()) && event.getForgeRegistry() instanceof ForgeRegistry<?> registry) {
            registry.addAlias(LEGACY_CALENDAR_ID, DataPackLang.rl(AboutTime.MOD_ID, "calendar"));
        }
    }

    private static boolean hasCalendar(ResourceKey<?> registry) {
        return registry.equals(Registries.BLOCK) || registry.equals(Registries.ITEM)
                || registry.equals(Registries.BLOCK_ENTITY_TYPE);
    }

    // The new key for Townstead's calendar, or null for any other key.
    public static <T> ResourceKey<T> renamed(ResourceKey<T> key) {
        if (!key.location().equals(LEGACY_CALENDAR_ID)) return null;
        ResourceKey<Registry<T>> registry = ResourceKey.createRegistryKey(key.registry());
        return hasCalendar(registry) ? ResourceKey.create(registry, DataPackLang.rl(AboutTime.MOD_ID, "calendar")) : null;
    }

    static void onMissingMappings(MissingMappingsEvent event) {
        for (var m : event.getAllMappings(Registries.BLOCK)) {
            if (LEGACY_CALENDAR_ID.equals(m.getKey())) m.remap(CALENDAR_BLOCK.get());
        }
        for (var m : event.getAllMappings(Registries.ITEM)) {
            if (LEGACY_CALENDAR_ID.equals(m.getKey())) m.remap(CALENDAR_ITEM.get());
        }
        for (var m : event.getAllMappings(Registries.BLOCK_ENTITY_TYPE)) {
            if (LEGACY_CALENDAR_ID.equals(m.getKey())) m.remap(CALENDAR_BE.get());
        }
    }
    *///?}
}
