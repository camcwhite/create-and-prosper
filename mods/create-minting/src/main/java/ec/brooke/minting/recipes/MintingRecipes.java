package ec.brooke.minting.recipes;

import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import ec.brooke.minting.Minting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class MintingRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, Minting.MODID);

    public static final Supplier<RecipeSerializer<ImprintingRecipe>> IMPRINTING = SERIALIZERS.register("imprinting",
            () -> new ItemApplicationRecipe.Serializer<>(ImprintingRecipe::new)
    );

    public static final Supplier<RecipeSerializer<StrikingRecipe>> STRIKING = SERIALIZERS.register("striking",
            () -> new StandardProcessingRecipe.Serializer<>(StrikingRecipe::new)
    );
}
