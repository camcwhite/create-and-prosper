package ec.brooke.minting.compat;

import ec.brooke.minting.Minting;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
        registration.registerSubtypeInterpreter(MintingItems.PLANCHET.get(), new ByMaterial(stack -> stack.get(MintingComponents.MATERIAL)));
        // not by design or minter, so that players' own coins lead to the recipe too
        registration.registerSubtypeInterpreter(MintingItems.COIN.get(), new ByMaterial(stack -> {
            @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
            return design == null ? null : design.materialKey();
        }));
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
