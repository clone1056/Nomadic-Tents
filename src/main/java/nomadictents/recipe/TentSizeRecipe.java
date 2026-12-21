package nomadictents.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import nomadictents.item.TentItem;
import nomadictents.registries.NTRecipeRegistry;
import org.jetbrains.annotations.NotNull;

public class TentSizeRecipe extends ShapedRecipe {

    private final ItemStackTemplate result;

    public TentSizeRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ShapedRecipePattern pattern, ItemStackTemplate result) {
        super(commonInfo, bookInfo, pattern, result);
        this.result = result;
    }

    public ShapedRecipePattern pattern() {
        return pattern;
    }

    public ItemStackTemplate result() {
        return result;
    }

    @NotNull
    @Override
    public ItemStack assemble(@NotNull CraftingInput input) {
        ItemStack result = super.assemble(input);

        // locate input tent and copy its components to the result
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof TentItem) {
                // copy only the input's changed components: since 1.21.2 the full map also holds the
                // input item's own defaults (item_name, item_model), which would rename the result
                result.applyComponents(stack.getComponentsPatch());
                break;
            }
        }
        return result;
    }

    @NotNull
    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        // ShapedRecipe fixes the serializer type, the registered serializer is for this subclass
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) NTRecipeRegistry.TENT_SIZE_RECIPE_SERIALIZER.get();
    }

    public static final String CATEGORY = "tent_size";

    public static final MapCodec<TentSizeRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(TentSizeRecipe::pattern),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(TentSizeRecipe::result)
            ).apply(instance, TentSizeRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TentSizeRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, TentSizeRecipe::pattern,
            ItemStackTemplate.STREAM_CODEC, TentSizeRecipe::result,
            TentSizeRecipe::new
    );

    public static RecipeSerializer<TentSizeRecipe> createSerializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
