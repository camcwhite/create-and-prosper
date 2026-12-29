package ec.brooke.minting.compat;

import ec.brooke.minting.Minting;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.PlanchetItem;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Function;

/** Tells JEI that each metal is its own item, so looking up a copper coin doesn't list every metal. Only loaded by JEI */
@JeiPlugin
public class MintingJeiPlugin implements IModPlugin {
    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Minting.MODID, "jei");
    }

    @Override
    public void registerItemSubtypes(@NotNull ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(MintingItems.PLANCHET.get(), new ByMaterial(stack -> {
            @Nullable Object material = stack.get(MintingComponents.MATERIAL);
            // unfinished planchets come from the punch, and finished ones from the machines after it
            return material == null ? null : List.of(material, PlanchetItem.isUnfinished(stack));
        }));
        // not by design or minter, so that players' own coins lead to the recipe too
        registration.registerSubtypeInterpreter(MintingItems.COIN.get(), new ByMaterial(stack -> {
            @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
            return design == null ? null : design.materialKey();
        }));
    }

    /** Coins aren't in a creative tab, as real ones are always signed, but they should still be searchable */
    @Override
    public void registerExtraIngredients(@NotNull IExtraIngredientRegistration registration) {
        @Nullable ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addExtraItemStacks(level.registryAccess().lookupOrThrow(MintingRegistries.COIN_MATERIAL).listElements()
                .map(material -> MintingItems.exampleCoin(material.key())).toList());
    }

    private record ByMaterial(Function<ItemStack, Object> material) implements ISubtypeInterpreter<ItemStack> {
        @Override
        public @Nullable Object getSubtypeData(@NotNull ItemStack stack, @NotNull UidContext context) {
            return material.apply(stack);
        }

        @Override
        public @NotNull String getLegacyStringSubtypeInfo(@NotNull ItemStack stack, @NotNull UidContext context) {
            return String.valueOf(material.apply(stack));
        }
    }
}
