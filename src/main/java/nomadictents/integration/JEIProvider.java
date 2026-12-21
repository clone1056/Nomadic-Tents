package nomadictents.integration;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.resources.Identifier;
import nomadictents.NomadicTents;
import nomadictents.recipe.TentColorRecipe;
import nomadictents.recipe.TentLayerRecipe;

@JeiPlugin
public class JEIProvider implements IModPlugin {

    private static final Identifier UID = Identifier.fromNamespaceAndPath(NomadicTents.MOD_ID, "jei_provider");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerVanillaCategoryExtensions(final IVanillaCategoryExtensionRegistration registry) {
        registry.getCraftingCategory().addExtension(TentLayerRecipe.class, new JEILayerRecipe());
        registry.getCraftingCategory().addExtension(TentColorRecipe.class, new JEIColorRecipe());
    }
}
