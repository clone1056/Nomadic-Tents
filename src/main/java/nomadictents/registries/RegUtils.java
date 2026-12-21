package nomadictents.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredRegister;
import nomadictents.NomadicTents;
import nomadictents.block.FrameBlock;
import nomadictents.block.ShamiyanaWallBlock;
import nomadictents.block.TentDoorBlock;
import nomadictents.block.TepeeBlock;
import nomadictents.item.TentItem;
import nomadictents.util.TentSize;
import nomadictents.util.TentType;
import com.mojang.serialization.MapCodec;

import java.util.function.Supplier;

public class RegUtils {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, NomadicTents.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, NomadicTents.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NomadicTents.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, NomadicTents.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NomadicTents.MOD_ID);
    public static final DeferredRegister<StructureProcessorType<?>> STRUCTURE_PROCESSOR_TYPES = DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, NomadicTents.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, NomadicTents.MOD_ID);

    // Registration helpers. Since 1.21.2 block and item properties must have their registry key set before construction.
    public static <B extends Block> Supplier<Block> block(String name, java.util.function.Function<BlockBehaviour.Properties, B> factory, Supplier<BlockBehaviour.Properties> properties) {
        return BLOCKS.register(name, id -> factory.apply(properties.get().setId(net.minecraft.resources.ResourceKey.create(Registries.BLOCK, id))));
    }

    public static <I extends Item> Supplier<Item> item(String name, java.util.function.Function<Item.Properties, I> factory, Supplier<Item.Properties> properties) {
        return ITEMS.register(name, id -> factory.apply(properties.get().setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    }

    public static <I extends Item> Supplier<Item> item(String name, java.util.function.Function<Item.Properties, I> factory) {
        return item(name, factory, Item.Properties::new);
    }

    // Block registering utilities.
    public static Supplier<Block> registerFrameBlock(final String name) {
        return block(name, FrameBlock::new, () -> BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD).pushReaction(PushReaction.BLOCK)
                .strength(-1.0F, 3600000.8F)
                .noCollision().noLootTable().sound(SoundType.WOOD));
    }

    public static Supplier<BlockItem> registerItemBlock(String name, Supplier<? extends Block> blockSupplier) {
        return ITEMS.register(name, id -> new BlockItem(blockSupplier.get(), new Item.Properties().useBlockDescriptionPrefix()
                .setId(net.minecraft.resources.ResourceKey.create(Registries.ITEM, id))));
    }
}
