package nomadictents.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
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
import org.jetbrains.annotations.NotNull;

public class TentColorRecipe extends ShapedRecipe {

    private final DyeColor color;
    private final ItemStackTemplate result;

    public TentColorRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo, ShapedRecipePattern pattern, ItemStackTemplate result, DyeColor color) {
        super(commonInfo, bookInfo, pattern, outputItemWithColor(result, color));
        this.result = result;
        this.color = color;
    }

    private static ItemStackTemplate outputItemWithColor(final ItemStackTemplate template, final DyeColor color) {
        return new ItemStackTemplate(template.item(), template.count(),
                DataComponentPatch.builder().set(NTDataComponents.TENT_COLOR.get(), color).build());
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (super.matches(input, level)) {
            // always match when output color is white
            if (this.color == DyeColor.WHITE) {
                return true;
            }
            // locate input tent
            ItemStack tent = findTent(input);
            if (!tent.isEmpty()) {
                // ensure input tent color is white
                DyeColor tentColor = tent.getOrDefault(NTDataComponents.TENT_COLOR.get(), DyeColor.WHITE);
                return tentColor == DyeColor.WHITE;
            }
        }
        return false;
    }

    @NotNull
    @Override
    public ItemStack assemble(@NotNull CraftingInput input) {
        ItemStack result = super.assemble(input);
        // copy input components to result with color information
        ItemStack tent = findTent(input);
        if (!tent.isEmpty()) {
            result = tent.copy();
            result.set(NTDataComponents.TENT_COLOR.get(), this.color);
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
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) NTRecipeRegistry.TENT_COLOR_RECIPE_SERIALIZER.get();
    }

    public DyeColor getColor() {
        return color;
    }

    public ShapedRecipePattern pattern() {
        return pattern;
    }

    /** @return the recipe result as defined in the recipe JSON, before the color is applied */
    public ItemStackTemplate result() {
        return result;
    }

    public static final String CATEGORY = "tent_color";

    public static final MapCodec<TentColorRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(TentColorRecipe::pattern),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(TentColorRecipe::result),
                    DyeColor.CODEC.fieldOf("color").forGetter(TentColorRecipe::getColor)
            ).apply(instance, TentColorRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TentColorRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, TentColorRecipe::pattern,
            ItemStackTemplate.STREAM_CODEC, TentColorRecipe::result,
            DyeColor.STREAM_CODEC, TentColorRecipe::getColor,
            TentColorRecipe::new
    );

    public static RecipeSerializer<TentColorRecipe> createSerializer() {
        return new RecipeSerializer<>(CODEC, STREAM_CODEC);
    }
}
