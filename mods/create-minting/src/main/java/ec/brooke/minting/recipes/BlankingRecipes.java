package ec.brooke.minting.recipes;

import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Minting step 1: generates an ordinary {@code create:pressing} recipe from every registered {@link CoinMaterial},
 * so that datapacks only have to define the material.
 */
@EventBusSubscriber(modid = Minting.MODID)
public class BlankingRecipes {
    @SubscribeEvent
    static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        // listeners are applied in order, so this runs after the recipe manager has loaded
        event.addListener((ResourceManagerReloadListener) manager -> generate(recipes, registries));
    }

    public static ResourceLocation idOf(ResourceLocation material) {
        return ResourceLocation.fromNamespaceAndPath(Minting.MODID, "blanking/" + material.getNamespace() + "/" + material.getPath());
    }

    private static void generate(RecipeManager manager, HolderLookup.Provider registries) {
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());

        registries.lookupOrThrow(MintingRegistries.COIN_MATERIAL).listElements().forEach(material -> {
            ResourceLocation id = idOf(material.key().location());
            if (manager.byKey(id).isPresent()) return; // let datapacks override individual recipes

            ItemStack planchet = MintingItems.PLANCHET.toStack();
            planchet.set(MintingComponents.MATERIAL, material.key());

            recipes.add(new RecipeHolder<>(id, new StandardProcessingRecipe.Builder<>(PressingRecipe::new, id)
                    .require(material.value().ingredient())
                    .output(planchet)
                    .build()
            ));
        });

        manager.replaceRecipes(recipes);
    }
}
