package ec.brooke.minting.gametest;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import dan200.computercraft.api.detail.VanillaDetailRegistries;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.items.components.Signature;
import ec.brooke.minting.menus.EngravingMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@EventBusSubscriber(modid = MintingGameTests.MODID)
@GameTestHolder(MintingGameTests.MODID)
@PrefixGameTestTemplate(false)
public class ItemTests {
    /** Steel from TFMG if its jar is in libs, otherwise the stand-in from the test tags */
    private static final Item STEEL = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("tfmg:steel_ingot")).orElse(Items.ECHO_SHARD);

    @GameTest(template = "empty")
    public static void engravingSignsDie(GameTestHelper helper) {
        ServerPlayer alice = TestItems.player(helper, "Alice");
        EngravingMenu menu = engrave(alice, new ItemStack(STEEL));
        menu.clicked(EngravingMenu.OUTPUT_SLOT, 0, ClickType.PICKUP, alice);
        helper.assertTrue(ItemStack.matches(menu.getCarried(), TestItems.die(TestItems.design(), "Alice")), "die should be engraved and signed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reengravingReplacesSignature(GameTestHelper helper) {
        ServerPlayer mallory = TestItems.player(helper, "Mallory");
        EngravingMenu menu = engrave(mallory, TestItems.die(new Bitmap(), "Alice"));
        menu.clicked(EngravingMenu.OUTPUT_SLOT, 0, ClickType.PICKUP, mallory);
        helper.assertTrue(ItemStack.matches(menu.getCarried(), TestItems.die(TestItems.design(), "Mallory")), "die should be signed by the new engraver");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void takenDieIsUnaffectedByFurtherDrawing(GameTestHelper helper) {
        ServerPlayer alice = TestItems.player(helper, "Alice");
        EngravingMenu menu = new EngravingMenu(1, alice.getInventory());
        menu.getSlot(EngravingMenu.INPUT_SLOT).set(new ItemStack(STEEL));
        Bitmap screen = TestItems.design();
        menu.setBitmap(screen);
        menu.clicked(EngravingMenu.OUTPUT_SLOT, 0, ClickType.PICKUP, alice);
        screen.fill();
        helper.assertTrue(TestItems.design().equals(menu.getCarried().get(MintingComponents.DIE_SHAPE)), "die changed after being taken");
        helper.succeed();
    }

    private static int tossed = 0;

    @SubscribeEvent
    static void onToss(ItemTossEvent event) {
        tossed += event.getEntity().getItem().getCount();
    }

    /** Every way of taking the output must keep steel + dies constant */
    @GameTest(template = "empty")
    public static void engravingConservesItems(GameTestHelper helper) {
        record Click(String name, int button, ClickType type) {
        }
        List<Click> clicks = List.of(
                new Click("left click", 0, ClickType.PICKUP), new Click("right click", 1, ClickType.PICKUP),
                new Click("shift click", 0, ClickType.QUICK_MOVE), new Click("hotbar key", 3, ClickType.SWAP),
                new Click("drop one", 0, ClickType.THROW), new Click("drop all", 1, ClickType.THROW),
                new Click("double click", 0, ClickType.PICKUP_ALL)
        );

        for (Click click : clicks)
            for (int count : new int[]{1, 2, 7, 32, 63, 64})
                for (int space : new int[]{0, 1, 16, 32, 63, 64, 640}) {
                    ServerPlayer alice = TestItems.player(helper, "Alice");
                    fillExcept(alice.getInventory(), space);
                    int before = count + dies(alice.getInventory());

                    EngravingMenu menu = engrave(alice, new ItemStack(STEEL, count));
                    for (int i = 0; i < 3; i++) {
                        int tossedBefore = tossed;
                        menu.clicked(EngravingMenu.OUTPUT_SLOT, click.button, click.type, alice);
                        before -= tossed - tossedBefore;

                        ItemStack input = menu.getSlot(EngravingMenu.INPUT_SLOT).getItem(), carried = menu.getCarried();
                        int after = input.getCount() + dies(alice.getInventory()) + carried.getCount();
                        helper.assertTrue(before == after, click.name + " with " + count + " steel and space for " + space + ": had " + before + ", now " + after);
                        helper.assertTrue(menu.getSlot(EngravingMenu.OUTPUT_SLOT).getItem().getCount() == input.getCount(), click.name + ": output doesn't match remaining input");
                    }
                }
        helper.succeed();
    }

    /** Item names used to touch client classes, which crashes dedicated servers */
    @GameTest(template = "empty")
    public static void namesResolveOnServer(GameTestHelper helper) {
        helper.assertTrue(FMLEnvironment.dist.isDedicatedServer(), "only meaningful on a dedicated server");
        ItemStack coin = TestItems.coin("copper", TestItems.design(), "Alice");
        helper.assertValueEqual(coin.getHoverName(), Component.translatable("item.minting.coin.copper"), "coin name");
        helper.assertValueEqual(TestItems.planchet("brass").getHoverName(), Component.translatableWithFallback("planchet.minting.brass", "Brass Planchet"), "planchet name");
        helper.assertValueEqual(TestItems.planchet("minting_gametest:scrap").getHoverName().getString(), "Scrap Planchet", "untranslated planchet name");
        helper.assertValueEqual(TestItems.unfinished("brass", 1).getHoverName(), Component.translatable("item.minting.planchet.unfinished", TestItems.planchet("brass").getHoverName()), "unfinished planchet name");
        helper.assertTrue(TestItems.unfinished("brass", 1).isBarVisible() && !TestItems.planchet("brass").isBarVisible(), "only unfinished planchets should have a bar");
        helper.assertValueEqual(TestItems.punch().getHoverName(), Component.translatable("item.minting.blanking_punch"), "punch name");
        for (ItemStack stack : List.of(coin, MintingItems.COIN.toStack(), TestItems.planchet("nonexistent"), MintingItems.PLANCHET.toStack(), TestItems.die(TestItems.design(), "Alice"), TestItems.punch())) {
            helper.assertFalse(stack.getHoverName().getString().isEmpty(), stack + " has no name");
            stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
        }
        helper.succeed();
    }

    /** What ComputerCraft's getItemDetail() calls, which used to crash dedicated servers */
    @GameTest(template = "empty")
    public static void computersCanInspectCoinsAndPlanchets(GameTestHelper helper) {
        helper.assertTrue(FMLEnvironment.dist.isDedicatedServer(), "only meaningful on a dedicated server");
        for (ItemStack stack : List.of(TestItems.coin("copper", TestItems.design(), "Alice"), TestItems.planchet("copper"))) {
            var details = VanillaDetailRegistries.ITEM_STACK.getDetails(stack);
            helper.assertValueEqual(details.get("name"), BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), "item id");
            // servers only load vanilla translations, so this may be the translation key
            helper.assertTrue(details.get("displayName") instanceof String s && !s.isEmpty(), stack + " should have a display name");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyTheAccountIdentifiesAMinter(GameTestHelper helper) {
        UUID alice = UUID.randomUUID(), mallory = UUID.randomUUID();
        ItemStack genuine = signedCoin(alice, "Alice"), renamed = signedCoin(alice, "Alice2");
        ItemStack fake = signedCoin(mallory, "Mallory"), stolenName = signedCoin(mallory, "Alice");

        ItemStack filter = AllItems.FILTER.asStack();
        filter.set(AllDataComponents.FILTER_ITEMS, ItemContainerContents.fromItems(List.of(genuine)));
        filter.set(AllDataComponents.FILTER_ITEMS_RESPECT_NBT, true);
        FilterItemStack test = FilterItemStack.of(filter);

        for (ItemStack coin : List.of(genuine, renamed)) {
            helper.assertTrue(ItemStack.isSameItemSameComponents(genuine, coin), "coins from one account must stack");
            helper.assertTrue(test.test(helper.getLevel(), coin), "filter should accept genuine coins");
        }
        for (ItemStack coin : List.of(fake, stolenName)) {
            helper.assertFalse(ItemStack.isSameItemSameComponents(genuine, coin), "coins from different accounts must not stack");
            helper.assertFalse(test.test(helper.getLevel(), coin), "filter should reject counterfeits");
        }
        helper.succeed();
    }

    /** The signature has to survive being written to disk */
    @GameTest(template = "empty")
    public static void coinsSaveAndLoad(GameTestHelper helper) {
        ItemStack coin = TestItems.coin("steel", TestItems.design(), "Alice");
        ItemStack loaded = ItemStack.parseOptional(helper.getLevel().registryAccess(), (CompoundTag) coin.save(helper.getLevel().registryAccess()));
        helper.assertTrue(ItemStack.matches(coin, loaded), "coin changed when saved");
        helper.assertValueEqual(loaded.get(MintingComponents.MINTER).name(), "Alice", "minter name");
        helper.succeed();
    }

    private static ItemStack signedCoin(UUID id, String name) {
        ItemStack coin = TestItems.coin("gold", TestItems.design(), name);
        coin.set(MintingComponents.MINTER, new Signature(id, name));
        return coin;
    }

    private static EngravingMenu engrave(ServerPlayer player, ItemStack input) {
        EngravingMenu menu = new EngravingMenu(1, player.getInventory());
        menu.getSlot(EngravingMenu.INPUT_SLOT).set(input);
        menu.setBitmap(TestItems.design());
        return menu;
    }

    private static void fillExcept(Inventory inventory, int space) {
        for (int slot = 0; slot < 36; slot++) {
            int free = Math.min(space, 64);
            space -= free;
            ItemStack stack = free == 64 ? ItemStack.EMPTY : free == 0 ? new ItemStack(Items.DIRT, 64) : TestItems.die(TestItems.design(), "Alice").copyWithCount(64 - free);
            inventory.setItem(slot, stack);
        }
    }

    private static int dies(Inventory inventory) {
        return inventory.countItem(MintingItems.STRIKING_DIE.get());
    }
}
