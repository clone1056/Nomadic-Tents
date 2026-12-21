package nomadictents.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import nomadictents.registries.NTDataComponents;
import org.jspecify.annotations.Nullable;

/**
 * Item tint source that colors shamiyana tent items by their {@link NTDataComponents#TENT_COLOR} component.
 */
public record TentColorTintSource() implements ItemTintSource {

    public static final MapCodec<TentColorTintSource> CODEC = MapCodec.unit(new TentColorTintSource());

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        DyeColor color = stack.get(NTDataComponents.TENT_COLOR.get());
        if (color == null) {
            return -1;
        }
        if (color == DyeColor.BLACK) {
            // slightly lighter than pure black
            return 0xFF303030;
        }
        return color.getFireworkColor() | 0xFF000000;
    }

    @Override
    public MapCodec<TentColorTintSource> type() {
        return CODEC;
    }
}
