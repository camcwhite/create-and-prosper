package ec.brooke.minting.recipes;

import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Minting step 3: a pressing recipe that carries the design and signature over from its input.
 * <p>
 * Create applies recipes without passing them their inputs, but always looks a recipe up immediately before applying it.
 * The input is therefore remembered when matching (per thread, since singleplayer shares recipes between both sides).
 */
public class StrikingRecipe extends PressingRecipe {
    private final ThreadLocal<ItemStack> matched = new ThreadLocal<>();

    public StrikingRecipe(ProcessingRecipeParams params) {
        super(params);
    }

    @Override
    public boolean matches(@NotNull SingleRecipeInput input, @NotNull Level level) {
        ItemStack stack = input.item();
        if (!stack.has(MintingComponents.COIN_DESIGN) || !stack.has(MintingComponents.MINTER) || !super.matches(input, level)) return false;
        matched.set(stack.copy());
        return true;
    }

    @Override
    public @NotNull List<ItemStack> rollResults(@NotNull List<ProcessingOutput> outputs, @NotNull RandomSource random) {
        List<ItemStack> results = super.rollResults(outputs, random);
        @Nullable ItemStack input = matched.get();
        if (input != null) for (ItemStack result : results) {
            result.set(MintingComponents.COIN_DESIGN, input.get(MintingComponents.COIN_DESIGN));
            result.set(MintingComponents.MINTER, input.get(MintingComponents.MINTER));
        }
        return results;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return MintingRecipes.STRIKING.get();
    }
}
