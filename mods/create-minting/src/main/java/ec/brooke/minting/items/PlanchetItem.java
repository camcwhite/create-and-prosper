package ec.brooke.minting.items;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.components.MintingComponents;
import net.createmod.catnip.theme.Color;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.text.WordUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A blank metal disc, struck into a coin once Create's machines have finished it */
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
        Component name = Component.translatableWithFallback(id.toLanguageKey("planchet"), fallback);
        return isUnfinished(stack) ? Component.translatable("item.minting.planchet.unfinished", name) : name;
    }

    public static boolean isUnfinished(ItemStack stack) {
        return stack.has(AllDataComponents.SEQUENCED_ASSEMBLY);
    }

    private static float progress(ItemStack stack) {
        @Nullable SequencedAssembly assembly = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY);
        return assembly == null ? 0 : assembly.progress();
    }

    // the same bar as Create's incomplete items

    @Override
    public boolean isBarVisible(@NotNull ItemStack stack) {
        return isUnfinished(stack);
    }

    @Override
    public int getBarWidth(@NotNull ItemStack stack) {
        return Math.round(progress(stack) * 13);
    }

    @Override
    public int getBarColor(@NotNull ItemStack stack) {
        return Color.mixColors(0xFF_FFC074, 0xFF_46FFE0, progress(stack));
    }
}
