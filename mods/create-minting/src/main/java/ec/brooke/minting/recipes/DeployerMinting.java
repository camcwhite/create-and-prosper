package ec.brooke.minting.recipes;

import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.StrikingDieItem;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.util.Optional;

/**
 * The two minting steps. A Deployer holding a punch cuts planchets from a metal sheet, and one holding a signed die
 * strikes a planchet into a coin.
 * <p>
 * Create applies recipes without passing them their inputs, so an ordinary recipe couldn't copy the design and
 * signature of the die. Instead, every search is answered with a new recipe made for the exact items involved.
 */
@EventBusSubscriber(modid = Minting.MODID)
public class DeployerMinting {
    private static final int PRIORITY = 80; // above Create's plain deploying recipes (50), below sequenced assembly (100)

    @SubscribeEvent
    static void onRecipeSearch(DeployerRecipeSearchEvent event) {
        Level level = event.getBlockEntity().getLevel();
        if (level == null) return;
        ItemStack base = event.getInventory().getItem(0);
        ItemStack held = event.getInventory().getItem(1);

        if (held.is(MintingItems.BLANKING_PUNCH)) event.addRecipe(() -> blank(level.registryAccess(), base, held), PRIORITY);
        else if (StrikingDieItem.isSigned(held)) event.addRecipe(() -> strike(level.registryAccess(), base, held), PRIORITY);
    }

    private static Optional<RecipeHolder<DeployerApplicationRecipe>> blank(RegistryAccess registries, ItemStack sheet, ItemStack punch) {
        return CoinMaterial.resolve(registries, sheet).map(material ->
                recipe("blanking", material.key(), sheet, punch, planchet(material.key(), material.value().planchets())));
    }

    private static Optional<RecipeHolder<DeployerApplicationRecipe>> strike(RegistryAccess registries, ItemStack planchet, ItemStack die) {
        ResourceKey<CoinMaterial> material = planchet.get(MintingComponents.MATERIAL);
        if (!planchet.is(MintingItems.PLANCHET) || material == null) return Optional.empty();
        if (!registries.registryOrThrow(MintingRegistries.COIN_MATERIAL).containsKey(material)) return Optional.empty();

        ItemStack coin = MintingItems.COIN.toStack();
        coin.set(MintingComponents.COIN_DESIGN, new CoinDesign(material, die.get(MintingComponents.DIE_SHAPE)));
        coin.set(MintingComponents.MINTER, die.get(MintingComponents.MINTER));
        return Optional.of(recipe("striking", material, planchet, die, coin));
    }

    private static RecipeHolder<DeployerApplicationRecipe> recipe(
            String step, ResourceKey<CoinMaterial> material, ItemStack base, ItemStack tool, ItemStack output
    ) {
        ResourceLocation id = idOf(step, material);
        return new RecipeHolder<>(id, new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new, id)
                .require(Ingredient.of(base.getItem()))
                .require(Ingredient.of(tool.getItem()))
                .toolNotConsumed()
                .output(output)
                .build());
    }

    static ItemStack planchet(ResourceKey<CoinMaterial> material, int count) {
        ItemStack planchet = MintingItems.PLANCHET.toStack(count);
        planchet.set(MintingComponents.MATERIAL, material);
        return planchet;
    }

    static ResourceLocation idOf(String step, ResourceKey<CoinMaterial> material) {
        return ResourceLocation.fromNamespaceAndPath(Minting.MODID,
                step + "/" + material.location().getNamespace() + "/" + material.location().getPath());
    }
}
