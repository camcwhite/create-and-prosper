package ec.brooke.minting.items;

import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.items.components.Signature;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** An unfinished coin, either blank (has a material) or imprinted (has a design and minter) */
public class PlanchetItem extends Item {
    public PlanchetItem(Properties properties) {
        super(properties);
    }

    private static @Nullable ResourceKey<CoinMaterial> materialOf(ItemStack stack) {
        @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
        return design != null ? design.materialKey() : stack.get(MintingComponents.MATERIAL);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        @Nullable ResourceKey<CoinMaterial> material = materialOf(stack);
        if (material == null) return super.getName(stack);
        return CoinMaterial.nameOf(material)
                .<Component>map(name -> Component.translatable(getDescriptionId(stack) + ".of", name))
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag tooltipFlag
    ) {
        @Nullable Signature minter = stack.get(MintingComponents.MINTER);
        if (minter != null) tooltip.add(Component.translatableEscape("item.minting.striking_die.minter", minter.name())
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
