package ec.brooke.minting.gametest;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import dan200.computercraft.api.detail.VanillaDetailRegistries;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.menus.EngravingMenu;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;

@EventBusSubscriber(modid = MintingGameTests.MODID)
@GameTestHolder(MintingGameTests.MODID)
@PrefixGameTestTemplate(false)
public class ItemTests {
    private static final Item STEEL = Items.ECHO_SHARD; // stands in for #c:ingots/steel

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

    @GameTest(template = "empty")
    public static void namesResolveOnServer(GameTestHelper helper) {
        ItemStack coin = TestItems.coin("copper", TestItems.design(), "Alice");
        helper.assertValueEqual(coin.getHoverName(), net.minecraft.network.chat.Component.translatable("item.minting.coin.copper"), "coin name");
        MintingItems.COIN.toStack().getHoverName();
        TestItems.planchet("brass").getHoverName();
        MintingItems.IMPRINTED_PLANCHET.toStack().getHoverName();
        coin.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, net.minecraft.world.item.TooltipFlag.NORMAL);
        helper.succeed();
    }

    /** What ComputerCraft's getItemDetail() calls, which used to crash dedicated servers */
    @GameTest(template = "empty")
    public static void computersCanInspectCoins(GameTestHelper helper) {
        helper.assertTrue(FMLEnvironment.dist.isDedicatedServer(), "only meaningful on a dedicated server");
        Object name = VanillaDetailRegistries.ITEM_STACK.getDetails(TestItems.coin("copper", TestItems.design(), "Alice")).get("displayName");
        // servers only load vanilla translations, so this may be the translation key
        helper.assertTrue(name instanceof String s && !s.isEmpty(), "coin should have a display name");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void counterfeitsAreDistinguishable(GameTestHelper helper) {
        ItemStack genuine = TestItems.coin("gold", TestItems.design(), "Alice"), fake = TestItems.coin("gold", TestItems.design(), "Mallory");
        helper.assertFalse(ItemStack.isSameItemSameComponents(genuine, fake), "coins from different minters must not stack");

        ItemStack filter = AllItems.FILTER.asStack();
        filter.set(AllDataComponents.FILTER_ITEMS, ItemContainerContents.fromItems(List.of(genuine)));
        filter.set(AllDataComponents.FILTER_ITEMS_RESPECT_NBT, true);
        FilterItemStack test = FilterItemStack.of(filter);
        helper.assertTrue(test.test(helper.getLevel(), genuine), "filter should accept genuine coin");
        helper.assertFalse(test.test(helper.getLevel(), fake), "filter should reject counterfeit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesSyncToClients(GameTestHelper helper) {
        int found = 0;
        for (RecipeHolder<?> holder : helper.getLevel().getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals("minting")) continue;
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
            RecipeHolder.STREAM_CODEC.encode(buffer, holder);
            RecipeHolder<?> decoded = RecipeHolder.STREAM_CODEC.decode(buffer);
            helper.assertTrue(decoded.value().getClass() == holder.value().getClass(), holder.id() + " changed type when synced");
            found++;
        }
        helper.assertValueEqual(found, 9, "minting recipes"); // table, imprinting, striking and six materials
        helper.succeed();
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
