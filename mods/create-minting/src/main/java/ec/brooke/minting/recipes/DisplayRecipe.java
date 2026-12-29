package ec.brooke.minting.recipes;

import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipeParams;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows the minting steps in recipe viewers, for every registered material. The real work is done by
 * {@link DeployerMinting}, so these never match anything.
 * <p>
 * Create's {@code _manual_only} id suffix isn't used, because Create also hides such recipes from its JEI category.
 */
@EventBusSubscriber(modid = Minting.MODID)
public class DisplayRecipe extends DeployerApplicationRecipe {
    private DisplayRecipe(ItemApplicationRecipeParams params) {
        super(params);
    }

    /** A Deployer must never run this, as the coin it shows is unsigned */
    @Override
    public boolean matches(@NotNull RecipeWrapper input, @NotNull Level level) {
        return false;
    }

    @SubscribeEvent
    static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipes = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        // listeners are applied in order, so this runs after the recipe manager has loaded
        event.addListener((ResourceManagerReloadListener) manager -> generate(recipes, registries));
    }

    /** Data packs are first loaded before the config is, so the planchet counts have to be corrected afterwards */
    @SubscribeEvent
    static void onServerAboutToStart(ServerAboutToStartEvent event) {
        generate(event.getServer().getRecipeManager(), event.getServer().registryAccess());
    }

    private static void generate(RecipeManager manager, HolderLookup.Provider registries) {
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
        recipes.removeIf(holder -> holder.value() instanceof DisplayRecipe);

        registries.lookupOrThrow(MintingRegistries.COIN_MATERIAL).listElements().forEach(material -> {
            add(manager, recipes, DeployerMinting.idOf("blanking", material.key()),
                    material.value().ingredient(), Ingredient.of(MintingItems.BLANKING_PUNCH),
                    DeployerMinting.planchet(material.key(), material.value().planchets()));

            ItemStack coin = MintingItems.COIN.toStack();
            coin.set(MintingComponents.COIN_DESIGN, new CoinDesign(material.key(), Bitmap.DEFAULT));
            add(manager, recipes, DeployerMinting.idOf("striking", material.key()),
                    DataComponentIngredient.of(false, MintingComponents.MATERIAL, material.key(), MintingItems.PLANCHET),
                    Ingredient.of(MintingItems.STRIKING_DIE), coin);
        });

        manager.replaceRecipes(recipes);
    }

    private static void add(RecipeManager manager, List<RecipeHolder<?>> recipes, ResourceLocation id, Ingredient base, Ingredient tool, ItemStack output) {
        // leave recipes from data packs alone
        if (manager.byKey(id).filter(holder -> !(holder.value() instanceof DisplayRecipe)).isPresent()) return;
        recipes.add(new RecipeHolder<>(id, new ItemApplicationRecipe.Builder<>(DisplayRecipe::new, id)
                .require(base)
                .require(tool)
                .toolNotConsumed()
                .output(output)
                .build()));
    }
}
