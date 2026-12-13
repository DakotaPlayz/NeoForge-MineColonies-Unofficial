package com.minecolonies.compat;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BrewingInput;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.level.Level;
import java.util.stream.Stream;

/** Uses the current level's datapack recipes, rather than a hardcoded potion list. */
public final class BrewingRecipes
{
    private BrewingRecipes() {}

    private static Stream<BrewingRecipe> recipes(Level level)
    {
        if (level == null) return Stream.empty();
        return level.registryAccess().lookupOrThrow(Registries.RECIPE).listElements()
            .map(Holder::value).filter(BrewingRecipe.class::isInstance).map(BrewingRecipe.class::cast);
    }

    public static boolean isInput(Level level, ItemStack stack)
    {
        return !stack.isEmpty() && recipes(level).anyMatch(recipe -> recipe.getInput().test(stack));
    }

    public static boolean isIngredient(Level level, ItemStack stack)
    {
        return !stack.isEmpty() && recipes(level).anyMatch(recipe -> recipe.getReagent().test(stack));
    }

    public static ItemStack mix(Level level, ItemStack reagent, ItemStack input)
    {
        if (input.isEmpty() || reagent.isEmpty()) return input;
        BrewingInput pair = new BrewingInput(input, reagent);
        return recipes(level).filter(recipe -> recipe.matches(pair, level))
            .findFirst().map(recipe -> recipe.assemble(pair)).orElse(input);
    }
}
