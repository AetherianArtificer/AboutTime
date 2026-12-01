package com.aetherianartificer.abouttime;

import com.aetherianartificer.abouttime.block.CalendarBlock;
import com.aetherianartificer.abouttime.block.CalendarBlockEntity;
import com.aetherianartificer.abouttime.data.DataPackLang;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import java.util.function.Supplier;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
//?} else if forge {
/*import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.registries.RegistryObject;
*///?}

public final class AboutTimeRegistry {
    private static final ResourceLocation LEGACY_CALENDAR_ID = DataPackLang.rl("townstead", "calendar");

    //? if neoforge {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AboutTime.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AboutTime.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AboutTime.MOD_ID);

    public static final DeferredBlock<CalendarBlock> CALENDAR_BLOCK = BLOCKS.register("calendar",
            () -> new CalendarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<BlockItem> CALENDAR_ITEM = ITEMS.registerSimpleBlockItem("calendar", CALENDAR_BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CalendarBlockEntity>> CALENDAR_BE =
            BLOCK_ENTITIES.register("calendar",
                    () -> BlockEntityType.Builder.of(CalendarBlockEntity::new, CALENDAR_BLOCK.get()).build(null));
    //?} else if forge {
    /*public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, AboutTime.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AboutTime.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, AboutTime.MOD_ID);

    public static final RegistryObject<CalendarBlock> CALENDAR_BLOCK = BLOCKS.register("calendar",
            () -> new CalendarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<BlockItem> CALENDAR_ITEM = ITEMS.register("calendar",
            () -> new BlockItem(CALENDAR_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CalendarBlockEntity>> CALENDAR_BE =
            BLOCK_ENTITIES.register("calendar",
                    () -> BlockEntityType.Builder.of(CalendarBlockEntity::new, CALENDAR_BLOCK.get()).build(null));
    *///?}

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AboutTime.MOD_ID);

    public static final Supplier<CreativeModeTab> ABOUT_TIME_TAB = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.abouttime"))
                    .icon(() -> new ItemStack(CALENDAR_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(CALENDAR_ITEM.get());
                    })
                    .build());

    private AboutTimeRegistry() {}

    static void register(IEventBus modBus) {
        //? if neoforge {
        ResourceLocation target = DataPackLang.rl(AboutTime.MOD_ID, "calendar");
        BLOCKS.addAlias(LEGACY_CALENDAR_ID, target);
        ITEMS.addAlias(LEGACY_CALENDAR_ID, target);
        BLOCK_ENTITIES.addAlias(LEGACY_CALENDAR_ID, target);
        //?}
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        CREATIVE_MODE_TABS.register(modBus);
        modBus.addListener(AboutTimeRegistry::onBuildCreativeTab);
    }

    private static void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(CALENDAR_ITEM.get());
        }
    }

    //? if forge {
    /*static void onMissingMappings(MissingMappingsEvent event) {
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
