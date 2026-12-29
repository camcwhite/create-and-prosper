package ec.brooke.minting.items;

import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.text.WordUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A blank metal disc, ready to be struck into a coin */
public class PlanchetItem extends Item {
    public PlanchetItem(Properties properties) {
        super(properties);
    }

    /** Named by translation key, or after the material's id if a data pack's material has no translation */
    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        @Nullable ResourceKey<CoinMaterial> material = stack.get(MintingComponents.MATERIAL);
        if (material == null) return super.getName(stack);

        ResourceLocation id = material.location();
        String fallback = WordUtils.capitalize(id.getPath().replace('_', ' ').replace('/', ' ')) + " Planchet";
        return Component.translatableWithFallback(id.toLanguageKey("planchet"), fallback);
    }
}
