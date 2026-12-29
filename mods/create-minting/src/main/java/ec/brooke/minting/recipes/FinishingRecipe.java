package ec.brooke.minting.recipes;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.function.UnaryOperator;

/**
 * Presses, washes and presses a freshly cut planchet, as one of Create's sequenced assemblies. The planchet is its own
 * transitional item: it is unfinished for as long as it has the component Create tracks progress with.
 * <p>
 * Data packs can replace the steps with a sequenced assembly recipe of the same id.
 */
public class FinishingRecipe extends SequencedAssemblyRecipe {
    /** So that the four planchets from a sheet use a bucket */
    private static final int WATER = 250;

    FinishingRecipe(ResourceKey<CoinMaterial> material) {
        super(AllRecipeTypes.SEQUENCED_ASSEMBLY.getSerializer());
        ItemStack finished = MintingItems.planchet(material, 1);
        // finished planchets don't match this, so they are never processed twice
        ingredient = DataComponentIngredient.of(false, unfinished(material, 1));
        transitionalItem = new ProcessingOutput(finished, 1);
        resultPool.add(new ProcessingOutput(finished, 1));
        loops = 1;

        addStep(material, PressingRecipe::new, step -> step);
        addStep(material, FillingRecipe::new, step -> step.require(FluidTags.WATER, WATER));
        addStep(material, PressingRecipe::new, step -> step);
    }

    /** Create's own builder can't be used, as it drops the components of the transitional item */
    private <R extends StandardProcessingRecipe<?>> void addStep(
            ResourceKey<CoinMaterial> material, StandardProcessingRecipe.Factory<R> factory, UnaryOperator<StandardProcessingRecipe.Builder<R>> extra
    ) {
        Ingredient planchet = DataComponentIngredient.of(false, MintingComponents.MATERIAL, material, MintingItems.PLANCHET);
        sequence.add(new SequencedRecipe<>(extra.apply(new StandardProcessingRecipe.Builder<>(factory, idOf(material))
                .require(planchet)
                .output(MintingItems.planchet(material, 1))).build()));
    }

    static ResourceLocation idOf(ResourceKey<CoinMaterial> material) {
        return DeployerMinting.idOf("finishing", material);
    }

    /** A planchet as it leaves the blanking punch, before the first step */
    public static ItemStack unfinished(ResourceKey<CoinMaterial> material, int count) {
        ItemStack planchet = MintingItems.planchet(material, count);
        planchet.set(AllDataComponents.SEQUENCED_ASSEMBLY, new SequencedAssembly(idOf(material), 0, 0));
        return planchet;
    }
}
