package nomadictents.registries;

import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import nomadictents.recipe.TentColorRecipe;
import nomadictents.recipe.TentLayerRecipe;
import nomadictents.recipe.TentSizeRecipe;

import java.util.function.Supplier;

public class NTRecipeRegistry {

    public static void init(IEventBus bus) {
        RegUtils.RECIPE_SERIALIZERS.register(bus);
    }

    // Recipes
    public static final Supplier<RecipeSerializer<TentSizeRecipe>> TENT_SIZE_RECIPE_SERIALIZER
            = RegUtils.RECIPE_SERIALIZERS.register(TentSizeRecipe.CATEGORY, TentSizeRecipe::createSerializer);
    public static final Supplier<RecipeSerializer<TentLayerRecipe>> TENT_LAYER_RECIPE_SERIALIZER
            = RegUtils.RECIPE_SERIALIZERS.register(TentLayerRecipe.CATEGORY, TentLayerRecipe::createSerializer);
    public static final Supplier<RecipeSerializer<TentColorRecipe>> TENT_COLOR_RECIPE_SERIALIZER
            = RegUtils.RECIPE_SERIALIZERS.register(TentColorRecipe.CATEGORY, TentColorRecipe::createSerializer);
}
