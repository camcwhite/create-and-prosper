package ec.brooke.minting.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;

/** Runs items through real Create machines: press, then deployer, then press */
@GameTestHolder(MintingGameTests.MODID)
@PrefixGameTestTemplate(false)
public class MintingLineTests {
    private static final String TEMPLATE = MintingGameTests.MODID + ":empty";
    private static final int COUNT = 3;
    private static final BlockPos BLANKING = new BlockPos(0, 1, 2), IMPRINTING = new BlockPos(2, 1, 2), STRIKING = new BlockPos(4, 1, 2);

    @GameTestGenerator
    public static Collection<TestFunction> mintsEveryMaterial() {
        return List.of("copper", "iron", "gold", "brass", "steel", "netherite").stream().map(material -> new TestFunction(
                "minting_line", "minting_line." + material, TEMPLATE, Rotation.NONE, 2000, 0, true, helper -> mint(helper, material)
        )).toList();
    }

    private static void mint(GameTestHelper helper, String material) {
        ItemStack die = TestItems.die(TestItems.design(), "Alice");
        press(helper, BLANKING);
        deployer(helper, IMPRINTING, die.copy());
        press(helper, STRIKING);

        ItemStack[] nuggets = helper.getLevel().registryAccess().registryOrThrow(MintingRegistries.COIN_MATERIAL)
                .getOrThrow(TestItems.material(material)).ingredient().getItems();
        helper.assertTrue(nuggets.length > 0 && !nuggets[0].is(net.minecraft.world.item.Items.BARRIER), "no nugget for " + material);

        // prefer the real steel nugget over the stand-in
        ItemStack nugget = Arrays.stream(nuggets).filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("tfmg")).findFirst().orElse(nuggets[0]);
        Minting.LOGGER.info("Minting {} from {}", material, nugget.getItem());
        helper.runAfterDelay(10, () -> insert(helper, BLANKING, nugget.copyWithCount(COUNT)));
        helper.onEachTick(() -> {
            move(helper, BLANKING, MintingItems.PLANCHET.get(), IMPRINTING);
            move(helper, IMPRINTING, MintingItems.IMPRINTED_PLANCHET.get(), STRIKING);
        });
        helper.succeedWhen(() -> {
            ItemStack coins = take(helper, STRIKING, MintingItems.COIN.get(), true);
            helper.assertTrue(coins.getCount() == COUNT, "expected " + COUNT + " coins, but the stations hold " + contents(helper, BLANKING) + contents(helper, IMPRINTING) + contents(helper, STRIKING));
            helper.assertTrue(ItemStack.isSameItemSameComponents(coins, TestItems.coin(material, TestItems.design(), "Alice")), "wrong coin: " + coins.getComponents());
            helper.assertTrue(ItemStack.matches(deployerAt(helper, IMPRINTING).getPlayer().getMainHandItem(), die), "die was consumed or changed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void unsignedDieIsRejected(GameTestHelper helper) {
        rejects(helper, TestItems.die(TestItems.design(), null));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void unengravedDieIsRejected(GameTestHelper helper) {
        rejects(helper, TestItems.die((Bitmap) null, "Alice"));
    }

    private static void rejects(GameTestHelper helper, ItemStack die) {
        deployer(helper, IMPRINTING, die);
        ItemStack planchet = TestItems.planchet("gold");
        helper.runAfterDelay(10, () -> insert(helper, IMPRINTING, planchet.copy()));
        helper.runAfterDelay(300, () -> {
            ItemStack left = take(helper, IMPRINTING, MintingItems.PLANCHET.get(), true);
            helper.assertTrue(ItemStack.matches(left, planchet), "planchet should be untouched");
            helper.succeed();
        });
    }

    private static void press(GameTestHelper helper, BlockPos depot) {
        helper.setBlock(depot, AllBlocks.DEPOT.get());
        helper.setBlock(depot.above(2), AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        motor(helper, depot);
    }

    private static void deployer(GameTestHelper helper, BlockPos depot, ItemStack held) {
        helper.setBlock(depot, AllBlocks.DEPOT.get());
        helper.setBlock(depot.above(2), AllBlocks.DEPLOYER.getDefaultState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        motor(helper, depot);
        helper.runAfterDelay(5, () -> deployerAt(helper, depot).getPlayer().setItemInHand(InteractionHand.MAIN_HAND, held));
    }

    private static void motor(GameTestHelper helper, BlockPos depot) {
        BlockPos pos = depot.above(2).north();
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos);
        helper.runAfterDelay(2, () -> motor.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(128));
    }

    private static DeployerBlockEntity deployerAt(GameTestHelper helper, BlockPos depot) {
        return helper.getBlockEntity(depot.above(2));
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos depot) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(depot), Direction.UP);
    }

    private static void insert(GameTestHelper helper, BlockPos depot, ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItem(items(helper, depot), stack, false);
        helper.assertTrue(rest.isEmpty(), "depot refused " + rest);
    }

    private static List<ItemStack> contents(GameTestHelper helper, BlockPos depot) {
        IItemHandler handler = items(helper, depot);
        return IntStream.range(0, handler.getSlots()).mapToObj(handler::getStackInSlot).filter(stack -> !stack.isEmpty()).toList();
    }

    /** Stands in for the belts between stations */
    private static void move(GameTestHelper helper, BlockPos from, Item item, BlockPos to) {
        ItemStack ready = take(helper, from, item, true);
        if (ready.getCount() == COUNT) insert(helper, to, take(helper, from, item, false));
    }

    private static ItemStack take(GameTestHelper helper, BlockPos depot, Item item, boolean simulate) {
        IItemHandler handler = items(helper, depot);
        ItemStack total = ItemStack.EMPTY;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (!handler.getStackInSlot(slot).is(item)) continue;
            ItemStack taken = handler.extractItem(slot, 64, simulate);
            if (total.isEmpty()) total = taken.copy();
            else if (ItemStack.isSameItemSameComponents(total, taken)) total.grow(taken.getCount());
        }
        return total;
    }
}
