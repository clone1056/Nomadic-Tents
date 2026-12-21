package nomadictents.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import nomadictents.item.TentItem;
import nomadictents.registries.NTDataComponents;
import nomadictents.registries.NTRecipeRegistry;
import nomadictents.util.TentLayers;
import org.jetbrains.annotations.NotNull;

public class TentLayerRecipe extends ShapedRecipe {

    private final byte layer;
    private final ItemStackTemplate result;

    public TentLayerRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ShapedRecipePattern pattern, ItemStackTemplate result, byte layer) {
        super(commonInfo, bookInfo, pattern, outputItemWithLayer(result, layer));
        this.result = result;
        this.layer = layer;
    }

    private static ItemStackTemplate outputItemWithLayer(final ItemStackTemplate template, final byte layer) {
        return new ItemStackTemplate(template.item(), template.count(),
                DataComponentPatch.builder().set(NTDataComponents.TENT_LAYERS.get(), (int) layer).build());
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (super.matches(input, level)) {
            // locate input tent
            ItemStack tent = findTent(input);
            if (!tent.isEmpty()) {
                // ensure tent layer is one less than target layer
                int currentLayer = tent.getOrDefault(NTDataComponents.TENT_LAYERS.get(), (int) TentLayers.MIN);
                return currentLayer == (this.layer - 1);
            }
        }
        return false;
    }

    @NotNull
    @Override
    public ItemStack assemble(@NotNull CraftingInput input) {
        ItemStack result = super.assemble(input);
        // copy input components to result with layer information
        ItemStack tent = findTent(input);
        if (!tent.isEmpty()) {
            // copy only the input's changed components, not the input item's defaults
            result.applyComponents(tent.getComponentsPatch());
            result.set(NTDataComponents.TENT_LAYERS.get(), (int) layer);
        }
        return result;
    }

    private static ItemStack findTent(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof TentItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @NotNull
    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        // ShapedRecipe fixes the serializer type, the registered serializer is for this subclass
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) NTRecipeRegistry.TENT_LAYER_RECIPE_SERIALIZER.get();
    }

    public byte getLayer() {
        return layer;
    }

    public ShapedRecipePattern pattern() {
        return pattern;
    }

    /** @return the recipe result as defined in the recipe JSON, before the layer is applied */
    public ItemStackTemplate result() {
        return result;
    }

    public static final String CATEGORY = "tent_layer";

    public static final MapCodec<TentLayerRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(TentLayerRecipe::pattern),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(TentLayerRecipe::result),
                    Codec.BYTE.fieldOf("layer").forGetter(TentLayerRecipe::getLayer)
            ).apply(instance, TentLayerRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TentLayerRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, TentLayerRecipe::pattern,
            ItemStackTemplate.STREAM_CODEC, TentLayerRecipe::result,
            ByteBufCodecs.BYTE, TentLayerRecipe::getLayer,
            TentLayerRecipe::new
    );

    public static RecipeSerializer<TentLayerRecipe> createSerializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
