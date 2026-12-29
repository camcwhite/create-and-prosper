package ec.brooke.minting.items;

import ec.brooke.minting.Minting;
import ec.brooke.minting.blocks.MintingBlocks;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = Minting.MODID)
public class MintingItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Minting.MODID);

    public static final DeferredItem<BlockItem> ENGRAVING_TABLE = ITEMS.registerSimpleBlockItem("engraving_table",
            MintingBlocks.ENGRAVING_TABLE
    );

    public static final DeferredItem<Item> STRIKING_DIE = ITEMS.register("striking_die", () -> new StrikingDieItem(new Item.Properties()));

    public static final DeferredItem<Item> PLANCHET = ITEMS.register("planchet", () -> new PlanchetItem(new Item.Properties().fireResistant()));

    /** Held by a Deployer to cut planchets from metal sheets. Never wears out, and isn't signed */
    public static final DeferredItem<Item> BLANKING_PUNCH = ITEMS.registerSimpleItem("blanking_punch", new Item.Properties().stacksTo(1));

    public static final DeferredItem<Item> COIN = ITEMS.register("coin", () -> new CoinItem(new Item.Properties().fireResistant()));

    public static ItemStack planchet(ResourceKey<CoinMaterial> material, int count) {
        ItemStack planchet = PLANCHET.toStack(count);
        planchet.set(MintingComponents.MATERIAL, material);
        return planchet;
    }

    /** An unsigned coin with the default design, to stand for every coin of its metal */
    public static ItemStack exampleCoin(ResourceKey<CoinMaterial> material) {
        ItemStack coin = COIN.toStack();
        coin.set(MintingComponents.COIN_DESIGN, new CoinDesign(material, Bitmap.DEFAULT));
        return coin;
    }

    @SubscribeEvent
    public static void addCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ENGRAVING_TABLE);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(BLANKING_PUNCH);
            event.accept(STRIKING_DIE);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            // recipe viewers list what is in creative tabs, so this is also what makes planchets searchable
            event.getParameters().holders().lookupOrThrow(MintingRegistries.COIN_MATERIAL).listElements()
                    .forEach(material -> event.accept(planchet(material.key(), 1)));
        }
    }
}
