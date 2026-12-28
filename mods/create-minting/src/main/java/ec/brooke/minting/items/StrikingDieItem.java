package ec.brooke.minting.items;

import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class StrikingDieItem extends Item {
    public StrikingDieItem(Properties properties) {
        super(properties);
    }

    /** Only dies that are both engraved and signed can imprint planchets */
    public static boolean isSigned(ItemStack stack) {
        return stack.has(MintingComponents.DIE_SHAPE) && stack.has(MintingComponents.MINTER);
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag tooltipFlag
    ) {
        if (isSigned(stack)) {
            tooltip.add(Component.translatableEscape("item.minting.striking_die.minter", stack.get(MintingComponents.MINTER).name())
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("item.minting.striking_die.ready").withStyle(ChatFormatting.GOLD));
        } else tooltip.add(Component.translatable("item.minting.striking_die.unsigned").withStyle(ChatFormatting.RED));
    }
}
