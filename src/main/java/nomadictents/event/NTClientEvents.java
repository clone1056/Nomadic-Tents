package nomadictents.event;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import nomadictents.NomadicTents;
import nomadictents.client.TentColorTintSource;
import nomadictents.registries.NTBlockRegistry;

import java.util.List;

public final class NTClientEvents {

    public static final class ModHandler {

        @SubscribeEvent
        public static void onRegisterBlockTintSources(RegisterColorHandlersEvent.BlockTintSources event) {
            NomadicTents.LOGGER.debug("RegisterBlockTintSources");
            // register indlu wall block colors (grass tint, tintindex 0)
            event.register(List.<BlockTintSource>of(BlockTintSources.grass()), NTBlockRegistry.INDLU_WALL.get());
        }

        @SubscribeEvent
        public static void onRegisterItemTintSources(RegisterColorHandlersEvent.ItemTintSources event) {
            NomadicTents.LOGGER.debug("RegisterItemTintSources");
            // used by items/*_shamiyana.json to tint the tent by its color data component
            event.register(Identifier.fromNamespaceAndPath(NomadicTents.MOD_ID, "tent_color"), TentColorTintSource.CODEC);
        }
    }
}
