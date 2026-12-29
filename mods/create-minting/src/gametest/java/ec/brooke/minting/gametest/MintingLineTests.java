package ec.brooke.minting.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.AbstractSimpleShaftBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import ec.brooke.minting.MintingConfig;
import ec.brooke.minting.items.MintingItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Runs items through real Create machines */
@GameTestHolder(MintingGameTests.MODID)
@PrefixGameTestTemplate(false)
public class MintingLineTests {
    private static final String CONFIG_BATCH = "planchets_config", SCRAP = "minting_gametest:scrap";
    private static final int PER_SHEET = 4, SCRAP_PER_SHEET = 7;
    /** Long enough for machines to have power and tools */
    private static final int READY = 10;
    /** Long enough for a Deployer to work several times over */
    private static final int SETTLE = 60;
    private static final BlockPos LEFT = new BlockPos(0, 1, 2), RIGHT = new BlockPos(4, 1, 2);

    private static TestFunction test(String name, String template, int timeout, Consumer<GameTestHelper> test) {
        return new TestFunction("defaultBatch", name, MintingGameTests.MODID + ":" + template, Rotation.NONE, timeout, 0, true, test);
    }

    // Depots

    @GameTestGenerator
    public static Collection<TestFunction> mintsOnDepots() {
        List<TestFunction> tests = new ArrayList<>();
        for (String material : List.of("copper", "iron", "gold", "brass", "steel"))
            tests.add(test("depot_mint." + material, "empty", 400, helper -> mintOnDepots(helper, material, 1, PER_SHEET)));
        tests.add(test("depot_mint.several_sheets", "empty", 800, helper -> mintOnDepots(helper, "copper", 5, PER_SHEET)));
        tests.add(test("depot_mint.material_override", "empty", 400, helper -> mintOnDepots(helper, SCRAP, 1, SCRAP_PER_SHEET)));
        return tests;
    }

    private static void mintOnDepots(GameTestHelper helper, String material, int sheets, int perSheet) {
        ItemStack die = TestItems.die(TestItems.design(), "Alice");
        int count = sheets * perSheet;
        depotDeployer(helper, LEFT, TestItems.punch());
        depotDeployer(helper, RIGHT, die);
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> insert(helper, LEFT, TestItems.sheet(helper, material).copyWithCount(sheets)))
                .thenWaitUntil(() -> assertHolds(helper, LEFT, TestItems.unfinished(material, 0), count))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertHolds(helper, LEFT, TestItems.unfinished(material, 0), count);
                    assertTool(helper, LEFT, TestItems.punch());
                    // stands in for the machines in between, which are tested on belts. The planchets may be in several slots, but a depot only takes one stack
                    ItemStack planchets = TestItems.planchet(material).copyWithCount(count);
                    takeAll(helper, LEFT);
                    insert(helper, RIGHT, planchets);
                })
                .thenWaitUntil(() -> assertHolds(helper, RIGHT, TestItems.coin(material, TestItems.design(), "Alice"), count))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertHolds(helper, RIGHT, TestItems.coin(material, TestItems.design(), "Alice"), count);
                    assertTool(helper, RIGHT, die);
                    helper.assertEntityNotPresent(EntityType.ITEM);
                })
                .thenSucceed();
    }

    @BeforeBatch(batch = CONFIG_BATCH)
    public static void changeConfig(ServerLevel level) {
        MintingConfig.PLANCHETS_PER_SHEET.set(2); // never saved to disk
    }

    @AfterBatch(batch = CONFIG_BATCH)
    public static void restoreConfig(ServerLevel level) {
        MintingConfig.PLANCHETS_PER_SHEET.set(MintingConfig.DEFAULT_PLANCHETS_PER_SHEET);
    }

    /** The config applies right away, but not to materials with their own count */
    @GameTest(template = "empty", batch = CONFIG_BATCH, timeoutTicks = 400)
    public static void configChangesPlanchetCount(GameTestHelper helper) {
        depotDeployer(helper, LEFT, TestItems.punch());
        depotDeployer(helper, RIGHT, TestItems.punch());
        Runnable check = () -> {
            assertHolds(helper, LEFT, TestItems.unfinished("iron", 0), 2);
            assertHolds(helper, RIGHT, TestItems.unfinished(SCRAP, 0), SCRAP_PER_SHEET);
        };
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> {
                    insert(helper, LEFT, TestItems.sheet(helper, "iron"));
                    insert(helper, RIGHT, TestItems.sheet(helper, SCRAP));
                })
                .thenWaitUntil(check)
                .thenIdle(SETTLE)
                .thenExecute(check)
                .thenSucceed();
    }

    // Belts

    /** Sheets go in at x = 0, and whatever comes off the other end lands in a basin */
    private static final BlockPos BELT_START = new BlockPos(0, 1, 2), PUNCHING = new BlockPos(2, 1, 2), WASHING = new BlockPos(3, 1, 2), PRESSING = new BlockPos(4, 1, 2),
            STRIKING = new BlockPos(5, 1, 2), BELT_END = new BlockPos(7, 1, 2), BASIN = new BlockPos(8, 1, 2);

    @GameTestGenerator
    public static Collection<TestFunction> mintsOnBelts() {
        List<TestFunction> tests = new ArrayList<>();
        for (String material : List.of("copper", "iron", "gold", "brass", "steel"))
            tests.add(test("belt_mint." + material, "empty_long", 1000, helper -> runBelt(helper, material, 1, TestItems.die(TestItems.design(), "Alice"), TestItems.coin(material, TestItems.design(), "Alice"))));
        tests.addAll(List.of(
                test("belt_mint.several_sheets", "empty_long", 2400, helper -> runBelt(helper, "steel", 3, TestItems.die(TestItems.design(), "Alice"), TestItems.coin("steel", TestItems.design(), "Alice"))),
                test("belt_mint.unsigned_die_passes_planchets", "empty_long", 1000, helper -> runBelt(helper, "gold", 1, TestItems.die(TestItems.design(), null), TestItems.planchet("gold")))
        ));
        return tests;
    }

    private static void runBelt(GameTestHelper helper, String material, int sheets, ItemStack die, ItemStack expected) {
        int count = sheets * PER_SHEET;
        belt(helper);
        deployer(helper, PUNCHING, TestItems.punch());
        spout(helper, WASHING, Fluids.WATER);
        press(helper, PRESSING);
        deployer(helper, STRIKING, die);
        // nothing touches the line after the sheets are put on it
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> insert(helper, BELT_START, TestItems.sheet(helper, material).copyWithCount(sheets)))
                .thenWaitUntil(() -> assertHolds(helper, BASIN, expected, count))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertHolds(helper, BASIN, expected, count);
                    BlockPos.betweenClosed(BELT_START, BELT_END).forEach(pos -> helper.assertTrue(contents(helper, pos).isEmpty(), "left on the belt: " + describe(contents(helper, pos))));
                    helper.assertEntityNotPresent(EntityType.ITEM);
                    assertTool(helper, PUNCHING, TestItems.punch());
                    assertTool(helper, STRIKING, die);
                })
                .thenSucceed();
    }

    /** Checks the belt itself, without needing any recipe */
    @GameTest(template = "empty_long", timeoutTicks = 400)
    public static void beltCarriesItemsPastIdleDeployers(GameTestHelper helper) {
        belt(helper);
        deployer(helper, PUNCHING, TestItems.punch());
        deployer(helper, STRIKING, TestItems.die(TestItems.design(), "Alice"));
        ItemStack nugget = new ItemStack(TestItems.item("create:copper_nugget"));
        helper.runAfterDelay(READY, () -> insert(helper, BELT_START, nugget.copyWithCount(3)));
        helper.succeedWhen(() -> assertHolds(helper, BASIN, nugget, 3));
    }

    private static void belt(GameTestHelper helper) {
        for (BlockPos end : List.of(BELT_START, BELT_END))
            helper.setBlock(end, AllBlocks.SHAFT.getDefaultState().setValue(AbstractSimpleShaftBlock.AXIS, Direction.Axis.Z));
        BeltConnectorItem.createBelts(helper.getLevel(), helper.absolutePos(BELT_START), helper.absolutePos(BELT_END));
        helper.setBlock(BASIN, AllBlocks.BASIN.get());
        motor(helper, BELT_START.north(), -64); // negative moves items towards positive x
    }

    // Rejections

    private record Rejection(String name, Function<GameTestHelper, ItemStack> tool, Function<GameTestHelper, ItemStack> input) {
    }

    @GameTestGenerator
    public static Collection<TestFunction> rejects() {
        Function<GameTestHelper, ItemStack> punch = helper -> TestItems.punch(), die = helper -> TestItems.die(TestItems.design(), "Alice"), planchet = helper -> TestItems.planchet("gold");
        return Stream.of(
                new Rejection("unsigned_die", helper -> TestItems.die(TestItems.design(), null), planchet),
                new Rejection("unengraved_die", helper -> TestItems.die(null, "Alice"), planchet),
                new Rejection("fresh_planchet", die, helper -> TestItems.unfinished("gold", 0)),
                new Rejection("almost_finished_planchet", die, helper -> TestItems.unfinished("gold", 1)),
                new Rejection("planchet_without_material", die, helper -> MintingItems.PLANCHET.toStack()),
                new Rejection("planchet_of_unknown_material", die, helper -> TestItems.planchet("nonexistent")),
                new Rejection("sheet_under_die", die, helper -> TestItems.sheet(helper, "copper")),
                new Rejection("nugget_under_punch", punch, helper -> new ItemStack(TestItems.item("create:copper_nugget"))),
                new Rejection("ingot_under_punch", punch, helper -> new ItemStack(TestItems.item("minecraft:copper_ingot"))),
                new Rejection("planchet_under_punch", punch, planchet)
        ).map(rejection -> test("rejects." + rejection.name, "empty", 400, helper -> reject(helper, rejection.tool.apply(helper), rejection.input.apply(helper)))).toList();
    }

    private static void reject(GameTestHelper helper, ItemStack tool, ItemStack input) {
        depotDeployer(helper, LEFT, tool);
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> insert(helper, LEFT, input.copyWithCount(2)))
                .thenIdle(SETTLE)
                .thenExecute(() -> {
                    assertHolds(helper, LEFT, input, 2);
                    assertTool(helper, LEFT, tool);
                    // the same machine has to work with valid items, or the check above would prove nothing
                    takeAll(helper, LEFT);
                    deployerAt(helper, LEFT).getPlayer().setItemInHand(InteractionHand.MAIN_HAND, TestItems.punch());
                    insert(helper, LEFT, TestItems.sheet(helper, "iron"));
                })
                .thenWaitUntil(() -> assertHolds(helper, LEFT, TestItems.unfinished("iron", 0), PER_SHEET))
                .thenSucceed();
    }

    /** Whatever a Deployer picks for valid or invalid items, it must never be one of the recipes made for JEI */
    @GameTest(template = "empty")
    public static void displayRecipesNeverRun(GameTestHelper helper) {
        depotDeployer(helper, LEFT, TestItems.punch());
        helper.runAfterDelay(READY, () -> {
            DeployerBlockEntity deployer = deployerAt(helper, LEFT);
            List<RecipeHolder<?>> display = RecipeTests.displayRecipes(helper);
            helper.assertFalse(display.isEmpty(), "there are no display recipes");
            for (RecipeHolder<?> holder : display) {
                ItemApplicationRecipe recipe = (ItemApplicationRecipe) holder.value();
                List<ItemStack> tools = new ArrayList<>(List.of(recipe.getRequiredHeldItem().getItems()));
                tools.addAll(List.of(TestItems.punch(), TestItems.die(TestItems.design(), "Alice"), TestItems.die(TestItems.design(), null), MintingItems.STRIKING_DIE.toStack()));
                for (ItemStack tool : tools)
                    for (ItemStack input : recipe.getProcessedItem().getItems()) {
                        deployer.getPlayer().setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
                        RecipeHolder<?> found = deployer.getRecipe(input.copy());
                        helper.assertTrue(found == null || AllRecipeTypes.CAN_BE_AUTOMATED.test(found) && display.stream().noneMatch(other -> other.value() == found.value()), "a Deployer would run " + holder.id());
                    }
            }
            helper.succeed();
        });
    }

    // Finishing

    private record Step(String name, boolean spout, Fluid fluid, Function<GameTestHelper, ItemStack> input, Function<GameTestHelper, ItemStack> output) {
    }

    /** Each machine alone, with items it should change or leave as they are */
    @GameTestGenerator
    public static Collection<TestFunction> finishes() {
        List<TestFunction> tests = new ArrayList<>();
        for (String material : List.of("copper", SCRAP)) {
            Function<GameTestHelper, ItemStack> fresh = helper -> TestItems.unfinished(material, 0), washed = helper -> TestItems.unfinished(material, 1),
                    finished = helper -> TestItems.planchet(material);
            for (Step step : List.of(
                    new Step("wash", true, Fluids.WATER, fresh, washed),
                    new Step("press", false, Fluids.EMPTY, washed, finished),
                    new Step("press_before_wash", false, Fluids.EMPTY, fresh, fresh),
                    new Step("wash_twice", true, Fluids.WATER, washed, washed),
                    new Step("wash_with_lava", true, Fluids.LAVA, fresh, fresh),
                    new Step("press_finished", false, Fluids.EMPTY, finished, finished),
                    new Step("wash_finished", true, Fluids.WATER, finished, finished)
            )) tests.add(test("finishing." + step.name + "." + material.replace(':', '_'), "empty", 600, helper -> finish(helper, step)));
        }
        // this material's recipe is replaced by one with a single step
        tests.add(test("finishing.steps_from_data_pack", "empty", 600, helper -> finish(helper, new Step("data_pack", false, Fluids.EMPTY,
                other -> TestItems.unfinished("minting_gametest:token", 0), other -> TestItems.planchet("minting_gametest:token")))));
        return tests;
    }

    private static void finish(GameTestHelper helper, Step step) {
        helper.setBlock(LEFT, AllBlocks.DEPOT.get());
        if (step.spout) spout(helper, LEFT, step.fluid);
        else press(helper, LEFT);
        Runnable check = () -> assertHolds(helper, LEFT, step.output.apply(helper), 3);
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> insert(helper, LEFT, step.input.apply(helper).copyWithCount(3)))
                .thenIdle(SETTLE)
                .thenWaitUntil(check)
                .thenIdle(SETTLE)
                .thenExecute(check)
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void bucketWashesTwentyPlanchets(GameTestHelper helper) {
        helper.setBlock(LEFT, AllBlocks.DEPOT.get());
        helper.setBlock(LEFT.above(2), AllBlocks.SPOUT.get());
        helper.startSequence()
                .thenIdle(READY)
                .thenExecute(() -> {
                    IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(LEFT.above(2)), Direction.UP);
                    helper.assertValueEqual(tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE), 1000, "water added");
                    insert(helper, LEFT, TestItems.unfinished("copper", 0).copyWithCount(20));
                })
                .thenWaitUntil(() -> assertHolds(helper, LEFT, TestItems.unfinished("copper", 1), 20))
                .thenExecute(() -> {
                    IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(LEFT.above(2)), Direction.UP);
                    helper.assertValueEqual(tank.getFluidInTank(0).getAmount(), 0, "water left");
                })
                .thenSucceed();
    }

    // Other machines

    /** Create Deco presses nuggets into its own coins, which minting used to get in the way of */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void createDecoStillPressesNuggets(GameTestHelper helper) {
        helper.setBlock(LEFT, AllBlocks.DEPOT.get());
        press(helper, LEFT);
        helper.runAfterDelay(READY, () -> insert(helper, LEFT, new ItemStack(TestItems.item("create:copper_nugget"), 2)));
        helper.succeedWhen(() -> assertHolds(helper, LEFT, new ItemStack(TestItems.item("createdeco:copper_coin")), 2));
    }

    // Building blocks

    private static void depotDeployer(GameTestHelper helper, BlockPos depot, ItemStack held) {
        helper.setBlock(depot, AllBlocks.DEPOT.get());
        deployer(helper, depot, held);
    }

    /** Adds a Deployer facing the depot or belt two blocks below it */
    private static void deployer(GameTestHelper helper, BlockPos target, ItemStack held) {
        helper.setBlock(target.above(2), AllBlocks.DEPLOYER.getDefaultState()
                .setValue(DirectionalKineticBlock.FACING, Direction.DOWN)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        motor(helper, target.above(2).north(), 128);
        helper.runAfterDelay(5, () -> deployerAt(helper, target).getPlayer().setItemInHand(InteractionHand.MAIN_HAND, held.copy()));
    }

    private static void press(GameTestHelper helper, BlockPos target) {
        helper.setBlock(target.above(2), AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        motor(helper, target.above(2).north(), 128);
    }

    /** Adds a Spout that never runs dry */
    private static void spout(GameTestHelper helper, BlockPos target, Fluid fluid) {
        helper.setBlock(target.above(2), AllBlocks.SPOUT.get());
        helper.onEachTick(() -> {
            IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(target.above(2)), Direction.UP);
            if (tank != null) tank.fill(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.EXECUTE);
        });
    }

    private static void motor(GameTestHelper helper, BlockPos pos, int speed) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos);
        helper.runAfterDelay(2, () -> motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(speed));
    }

    private static DeployerBlockEntity deployerAt(GameTestHelper helper, BlockPos target) {
        return helper.getBlockEntity(target.above(2));
    }

    private static void assertTool(GameTestHelper helper, BlockPos target, ItemStack tool) {
        ItemStack held = deployerAt(helper, target).getPlayer().getMainHandItem();
        helper.assertTrue(ItemStack.matches(held, tool), "tool was consumed or changed, now " + describe(List.of(held)));
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(handler != null, "no inventory at " + pos);
        return handler;
    }

    private static void insert(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        ItemStack rest = ItemHandlerHelper.insertItem(items(helper, pos), stack, false);
        helper.assertTrue(rest.isEmpty(), "couldn't insert " + rest);
    }

    private static List<ItemStack> contents(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = items(helper, pos);
        return IntStream.range(0, handler.getSlots()).mapToObj(handler::getStackInSlot).filter(stack -> !stack.isEmpty()).toList();
    }

    private static List<ItemStack> takeAll(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = items(helper, pos);
        return IntStream.range(0, handler.getSlots()).mapToObj(slot -> handler.extractItem(slot, 64, false)).filter(stack -> !stack.isEmpty()).toList();
    }

    /** Fails unless there are exactly this many of the item and nothing else */
    private static void assertHolds(GameTestHelper helper, BlockPos pos, ItemStack expected, int count) {
        List<ItemStack> contents = contents(helper, pos);
        boolean matches = contents.stream().allMatch(stack -> ItemStack.isSameItemSameComponents(stack, expected))
                && contents.stream().mapToInt(ItemStack::getCount).sum() == count;
        helper.assertTrue(matches, "expected " + describe(List.of(expected.copyWithCount(count))) + " but found " + describe(contents));
    }

    private static String describe(List<ItemStack> stacks) {
        return stacks.stream().map(stack -> stack + " " + stack.getComponentsPatch()).toList().toString();
    }
}
