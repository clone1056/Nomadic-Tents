package nomadictents.integration;

import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import nomadictents.recipe.TentColorRecipe;

import java.util.List;

/**
 * JEI display of the shaped tent color recipe. The recipe grid is taken from the recipe pattern.
 */
public class JEIColorRecipe implements ICraftingCategoryExtension<TentColorRecipe> {

    @Override
    public List<SlotDisplay> getIngredients(RecipeHolder<TentColorRecipe> holder) {
        return holder.value().pattern().ingredients().stream()
                .map(ingredient -> ingredient.map(Ingredient::display).orElse(SlotDisplay.Empty.INSTANCE))
                .toList();
    }

    @Override
    public int getWidth(RecipeHolder<TentColorRecipe> holder) {
        return holder.value().getWidth();
    }

    @Override
    public int getHeight(RecipeHolder<TentColorRecipe> holder) {
        return holder.value().getHeight();
    }
}
