package com.aetherianartificer.abouttime.recipe;

import com.aetherianartificer.abouttime.AboutTimeRegistry;
import com.aetherianartificer.abouttime.block.HourglassStyle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
//? if >=1.21 {
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.CraftingContainer;
*///?}

/**
 * Crafts an Hourglass with the metal frame and sand type chosen at craft time:
 *   N N N
 *   G S G
 *   N N N
 * where all 6 N slots use the same metal in #abouttime:hourglass_metals,
 * G is glass (#abouttime:hourglass_glass / minecraft:glass),
 * and S is any sand in #abouttime:hourglass_sands (Sand, Red Sand, Soul Sand, modded sands).
 */
public class HourglassCraftingRecipe extends CustomRecipe {

    //? if >=1.21 {
    public HourglassCraftingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findMatch(input.width(), input.height(), (x, y) -> input.getItem(x, y)).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return findMatch(input.width(), input.height(), (x, y) -> input.getItem(x, y))
                .map(HourglassStyle::makeStack)
                .orElse(ItemStack.EMPTY);
    }
    //?} else {
    /*public HourglassCraftingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return findMatch(input.getWidth(), input.getHeight(), (x, y) -> input.getItem(y * input.getWidth() + x)).isPresent();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        return findMatch(input.getWidth(), input.getHeight(), (x, y) -> input.getItem(y * input.getWidth() + x))
                .map(HourglassStyle::makeStack)
                .orElse(ItemStack.EMPTY);
    }
    *///?}

    @FunctionalInterface
    private interface GridLookup {
        ItemStack get(int x, int y);
    }

    private static Optional<HourglassStyle> findMatch(int width, int height, GridLookup grid) {
        if (width < 3 || height < 3) return Optional.empty();
        for (int ox = 0; ox <= width - 3; ox++) {
            for (int oy = 0; oy <= height - 3; oy++) {
                HourglassStyle style = matchAt(width, height, ox, oy, grid);
                if (style != null) return Optional.of(style);
            }
        }
        return Optional.empty();
    }

    @Nullable
    private static HourglassStyle matchAt(int width, int height, int ox, int oy, GridLookup grid) {
        // Ensure every slot outside the 3x3 pattern is empty
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x < ox || x >= ox + 3 || y < oy || y >= oy + 3) {
                    if (!grid.get(x, y).isEmpty()) return null;
                }
            }
        }

        // Top row & bottom row: 6 matching metal items
        ItemStack firstMetal = grid.get(ox, oy);
        ResourceLocation metalBlock = HourglassStyle.resolveMetalBlock(firstMetal);
        if (metalBlock == null) return null;
        Item metalItem = firstMetal.getItem();

        for (int dx = 0; dx < 3; dx++) {
            if (!grid.get(ox + dx, oy).is(metalItem)) return null;
            if (!grid.get(ox + dx, oy + 2).is(metalItem)) return null;
        }

        // Middle left & right: glass
        if (!HourglassStyle.isGlassIngredient(grid.get(ox, oy + 1))) return null;
        if (!HourglassStyle.isGlassIngredient(grid.get(ox + 2, oy + 1))) return null;

        // Center: sand
        ResourceLocation sandBlock = HourglassStyle.resolveSandBlock(grid.get(ox + 1, oy + 1));
        if (sandBlock == null) return null;

        return new HourglassStyle(metalBlock, sandBlock);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return AboutTimeRegistry.HOURGLASS_CRAFTING_RECIPE.get();
    }
}
