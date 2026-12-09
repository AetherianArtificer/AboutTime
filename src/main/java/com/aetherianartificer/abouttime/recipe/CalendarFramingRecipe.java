package com.aetherianartificer.abouttime.recipe;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.block.CalendarFrames;
import com.aetherianartificer.abouttime.block.CalendarStyle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
//? if >=1.21 {
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
*///?}

public class CalendarFramingRecipe extends CustomRecipe {

    //? if >=1.21 {
    public CalendarFramingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input.items()).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return findMatch(input.items())
                .map(CalendarFrames::makeCalendarStack)
                .orElse(ItemStack.EMPTY);
    }
    //?} else {
    /*public CalendarFramingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        java.util.List<ItemStack> items = new java.util.ArrayList<>(input.getContainerSize());
        for (int i = 0; i < input.getContainerSize(); i++) items.add(input.getItem(i));
        return findMatch(items).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        java.util.List<ItemStack> items = new java.util.ArrayList<>(input.getContainerSize());
        for (int i = 0; i < input.getContainerSize(); i++) items.add(input.getItem(i));
        return findMatch(items)
                .map(CalendarFrames::makeCalendarStack)
                .orElse(ItemStack.EMPTY);
    }
    *///?}

    private static Optional<CalendarStyle> findMatch(List<ItemStack> items) {
        ItemStack calendar = ItemStack.EMPTY;
        ItemStack modifier = ItemStack.EMPTY;
        for (ItemStack stack : items) {
            if (stack.isEmpty()) continue;
            if (stack.is(AboutTimeRegistry.CALENDAR_ITEM.get())) {
                if (!calendar.isEmpty()) return Optional.empty();
                calendar = stack;
            } else {
                if (!modifier.isEmpty()) return Optional.empty();
                modifier = stack;
            }
        }
        if (calendar.isEmpty() || modifier.isEmpty()) return Optional.empty();
        // Reserve Calendar + Leather in the crafting grid for Pocket Calendar.
        if (modifier.is(net.minecraft.world.item.Items.LEATHER)) return Optional.empty();
        return CalendarFrames.applyMaterial(CalendarFrames.getStyle(calendar), modifier, false)
                .map(CalendarFrames.StyleChange::style);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AboutTimeRegistry.CALENDAR_FRAMING_RECIPE.get();
    }
}
