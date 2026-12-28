package ec.brooke.minting.recipes;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipeParams;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.StrikingDieItem;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.items.wrapper.RecipeWrapper;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Minting step 2: a Deployer holding a signed die stamps its design and signature onto a planchet.
 * <p>
 * Create applies recipes without passing them their inputs, so this recipe is only a template. Deployers are handed a
 * copy with the output for their exact planchet and die by {@link #onRecipeSearch}.
 */
@EventBusSubscriber(modid = Minting.MODID)
public class ImprintingRecipe extends DeployerApplicationRecipe {
    private static final int PRIORITY = 60; // above Create's plain deploying recipes (50), below sequenced assembly (100)

    public ImprintingRecipe(ItemApplicationRecipeParams params) {
        super(params);
    }

    /** Never matches directly, as applying the template would lose the design and signature */
    @Override
    public boolean matches(@NotNull RecipeWrapper input, @NotNull Level level) {
        return false;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return MintingRecipes.IMPRINTING.get();
    }

    @SubscribeEvent
    static void onRecipeSearch(DeployerRecipeSearchEvent event) {
        ItemStack planchet = event.getInventory().getItem(0);
        ItemStack die = event.getInventory().getItem(1);
        Level level = event.getBlockEntity().getLevel();
        if (level == null || !planchet.has(MintingComponents.MATERIAL) || !StrikingDieItem.isSigned(die)) return;
        event.addRecipe(() -> find(level, planchet, die), PRIORITY);
    }

    private static Optional<? extends RecipeHolder<? extends Recipe<? extends RecipeInput>>> find(Level level, ItemStack planchet, ItemStack die) {
        RecipeType<DeployerApplicationRecipe> type = AllRecipeTypes.DEPLOYING.getType();
        for (RecipeHolder<DeployerApplicationRecipe> holder : level.getRecipeManager().getAllRecipesFor(type)) {
            if (holder.value() instanceof ImprintingRecipe recipe && recipe.getProcessedItem().test(planchet) && recipe.getRequiredHeldItem().test(die))
                return Optional.of(new RecipeHolder<>(holder.id(), recipe.resolve(holder.id(), planchet, die)));
        }
        return Optional.empty();
    }

    private DeployerApplicationRecipe resolve(ResourceLocation id, ItemStack planchet, ItemStack die) {
        ResourceKey<CoinMaterial> material = planchet.get(MintingComponents.MATERIAL);
        ItemStack output = getRollableResults().getFirst().getStack();
        output.set(MintingComponents.COIN_DESIGN, new CoinDesign(material, die.get(MintingComponents.DIE_SHAPE)));
        output.set(MintingComponents.MINTER, die.get(MintingComponents.MINTER));

        ItemApplicationRecipe.Builder<DeployerApplicationRecipe> builder = new ItemApplicationRecipe.Builder<>(DeployerApplicationRecipe::new, id)
                .require(getProcessedItem())
                .require(getRequiredHeldItem())
                .output(output);
        if (shouldKeepHeldItem()) builder.toolNotConsumed();
        return builder.build();
    }
}
