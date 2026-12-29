package ec.brooke.minting.gametest;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

import java.util.List;
import java.util.stream.Stream;

@GameTestHolder(MintingGameTests.MODID)
@PrefixGameTestTemplate(false)
public class RecipeTests {
    @GameTest(template = "empty")
    public static void punchIsCraftable(GameTestHelper helper) {
        ItemStack shaft = new ItemStack(TestItems.item("create:shaft"));
        for (Holder<Item> ingot : tag("ingots/steel"))
            for (Holder<Item> plate : tag("plates/steel")) {
                ItemStack s = new ItemStack(ingot), p = new ItemStack(plate), no = ItemStack.EMPTY;
                CraftingInput grid = CraftingInput.of(3, 3, List.of(no, s, no, p, shaft, p, no, p, no));
                ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel())
                        .map(recipe -> recipe.value().assemble(grid, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
                helper.assertTrue(ItemStack.matches(result, TestItems.punch()), s + " and " + p + " made " + result);
            }
        helper.assertValueEqual(TestItems.punch().getMaxStackSize(), 1, "punch stack size");
        helper.assertFalse(TestItems.punch().isDamageableItem(), "punch shouldn't wear out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void netheriteIsNotAMaterial(GameTestHelper helper) {
        for (var material : materials(helper).holders().toList()) {
            helper.assertFalse(material.key().location().getPath().contains("netherite"), "found " + material.key());
            for (Item item : List.of(Items.NETHERITE_INGOT, Items.NETHERITE_SCRAP, Items.NETHERITE_BLOCK))
                helper.assertFalse(material.value().ingredient().test(new ItemStack(item)), material.key() + " accepts " + item);
        }
        for (Holder<Item> nugget : tag("nuggets/netherite"))
            helper.assertTrue(CoinMaterial.resolve(helper.getLevel().registryAccess(), new ItemStack(nugget)).isEmpty(), nugget + " can be punched");
        helper.succeed();
    }

    /** Coins are made from nuggets alone, and this mod doesn't add any */
    @GameTest(template = "empty")
    public static void onlyNuggetsArePunched(GameTestHelper helper) {
        for (String tag : List.of("ingots", "plates")) {
            List<Holder<Item>> items = tag(tag);
            helper.assertFalse(items.isEmpty(), "nothing in #c:" + tag + " to test with");
            for (Holder<Item> item : items)
                helper.assertTrue(CoinMaterial.resolve(helper.getLevel().registryAccess(), new ItemStack(item)).isEmpty(), item + " can be punched");
        }
        for (String metal : List.of("copper", "iron", "gold", "brass", "steel"))
            for (Holder<Item> nugget : tag("nuggets/" + metal)) {
                helper.assertFalse(BuiltInRegistries.ITEM.getKey(nugget.value()).getNamespace().equals(Minting.MODID), nugget + " should be removed");
                helper.assertTrue(CoinMaterial.resolve(helper.getLevel().registryAccess(), new ItemStack(nugget)).filter(material -> material.key().equals(TestItems.material(metal))).isPresent(), nugget + " doesn't make " + metal + " planchets");
            }
        helper.succeed();
    }

    /** Recipe viewers only list items that are in a creative tab */
    @GameTest(template = "empty")
    public static void itemsAreInCreativeTabs(GameTestHelper helper) {
        var parameters = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                helper.getLevel().enabledFeatures(), false, helper.getLevel().registryAccess());
        var tabs = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB;
        var ingredients = tabs.getOrThrow(net.minecraft.world.item.CreativeModeTabs.INGREDIENTS);
        var tools = tabs.getOrThrow(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES);
        ingredients.buildContents(parameters);
        tools.buildContents(parameters);

        for (var material : materials(helper).holders().toList())
            helper.assertTrue(ingredients.contains(MintingItems.planchet(material.key(), 1)), material.key().location() + " planchet is missing");
        helper.assertTrue(tools.contains(MintingItems.STRIKING_DIE.toStack()), "striking die is missing");
        helper.assertTrue(tools.contains(MintingItems.BLANKING_PUNCH.toStack()), "blanking punch is missing");
        helper.succeed();
    }

    /** Create's JEI category hides ids with this suffix. {@link #displayRecipesNeverRun} checks that they aren't used */
    @GameTest(template = "empty")
    public static void displayRecipesAreShownInJei(GameTestHelper helper) {
        List<RecipeHolder<?>> display = displayRecipes(helper);
        helper.assertFalse(display.isEmpty(), "there are no display recipes");
        for (RecipeHolder<?> recipe : display)
            helper.assertFalse(recipe.id().getPath().endsWith("_manual_only"), recipe.id() + " would be hidden");
        helper.succeed();
    }

    /** What recipe viewers get. Every step of every material needs one */
    @GameTest(template = "empty")
    public static void everyMaterialHasDisplayRecipes(GameTestHelper helper) {
        List<RecipeHolder<?>> display = displayRecipes(helper);
        for (RecipeHolder<?> recipe : display) {
            helper.assertTrue(((ItemApplicationRecipe) recipe.value()).shouldKeepHeldItem(), recipe.id() + " should show that the tool is kept");
        }
        // these would also work by hand
        for (RecipeHolder<?> recipe : recipes(helper))
            helper.assertFalse(recipe.value().getType() == AllRecipeTypes.ITEM_APPLICATION.getType(), recipe.id() + " works by hand");

        for (var material : materials(helper).holders().toList()) {
            String name = material.key().location().toString();
            List<ItemApplicationRecipe> blanking = display.stream().map(recipe -> (ItemApplicationRecipe) recipe.value())
                    .filter(recipe -> output(recipe).is(MintingItems.PLANCHET) && material.key().equals(output(recipe).get(MintingComponents.MATERIAL))).toList();
            helper.assertValueEqual(blanking.size(), 1, "blanking recipes for " + name);
            helper.assertTrue(blanking.getFirst().getProcessedItem().test(TestItems.nugget(helper, name)), name + " blanking doesn't show its nugget");
            helper.assertTrue(blanking.getFirst().getRequiredHeldItem().test(TestItems.punch()), name + " blanking doesn't show the punch");
            helper.assertValueEqual(output(blanking.getFirst()).getCount(), 1, "planchets shown for " + name);

            helper.assertTrue(ItemStack.isSameItemSameComponents(output(blanking.getFirst()), TestItems.unfinished(name, 0)), name + " blanking doesn't make unfinished planchets");

            List<SequencedAssemblyRecipe> finishing = recipes(helper).stream().map(RecipeHolder::value).filter(SequencedAssemblyRecipe.class::isInstance).map(SequencedAssemblyRecipe.class::cast)
                    .filter(recipe -> recipe.getIngredient().test(TestItems.unfinished(name, 0))).toList();
            helper.assertValueEqual(finishing.size(), 1, "finishing recipes for " + name);
            helper.assertFalse(finishing.getFirst().getIngredient().test(TestItems.planchet(name)), name + " can be finished again");
            helper.assertTrue(ItemStack.matches(finishing.getFirst().getResultItem(helper.getLevel().registryAccess()), TestItems.planchet(name)), name + " finishing doesn't show its planchet");

            List<ItemApplicationRecipe> striking = display.stream().map(recipe -> (ItemApplicationRecipe) recipe.value())
                    .filter(recipe -> output(recipe).is(MintingItems.COIN) && output(recipe).get(MintingComponents.COIN_DESIGN) instanceof CoinDesign design && design.materialKey().equals(material.key())).toList();
            helper.assertValueEqual(striking.size(), 1, "striking recipes for " + name);
            helper.assertTrue(striking.getFirst().getProcessedItem().test(TestItems.planchet(name)), name + " striking doesn't show its planchet");
            helper.assertTrue(List.of(striking.getFirst().getRequiredHeldItem().getItems()).stream().anyMatch(stack -> stack.is(MintingItems.STRIKING_DIE)), name + " striking doesn't show a die");
            helper.assertValueEqual(output(striking.getFirst()).getCount(), 1, "coins shown for " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesSyncToClients(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        List<RecipeHolder<?>> recipes = recipes(helper);
        for (RecipeHolder<?> holder : recipes) {
            RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries, ConnectionType.NEOFORGE);
            RecipeHolder.STREAM_CODEC.encode(buffer, holder);
            RecipeHolder<?> decoded = RecipeHolder.STREAM_CODEC.decode(buffer);
            helper.assertValueEqual(buffer.readableBytes(), 0, "bytes left after " + holder.id());
            helper.assertValueEqual(decoded.id(), holder.id(), "id");
            helper.assertTrue(decoded.value().getType() == holder.value().getType(), holder.id() + " changed type when synced");
            helper.assertTrue(decoded.value().getSerializer() == holder.value().getSerializer(), holder.id() + " changed serializer when synced");
            if (holder.value() instanceof ItemApplicationRecipe recipe)
                helper.assertTrue(((ItemApplicationRecipe) decoded.value()).shouldKeepHeldItem() == recipe.shouldKeepHeldItem(), holder.id() + " changed whether it keeps the tool");
            helper.assertTrue(ItemStack.matches(decoded.value().getResultItem(registries), holder.value().getResultItem(registries)), holder.id() + " changed output when synced");
            if (holder.value() instanceof SequencedAssemblyRecipe recipe) {
                SequencedAssemblyRecipe other = (SequencedAssemblyRecipe) decoded.value();
                helper.assertTrue(ItemStack.matches(other.getTransitionalItem(), recipe.getTransitionalItem()), holder.id() + " changed transitional item when synced");
                helper.assertValueEqual(steps(other), steps(recipe), "steps of " + holder.id());
            }
            helper.assertValueEqual(shown(decoded), shown(holder), "ingredients of " + holder.id());
        }
        // the table, the punch and blanking, finishing and striking for each material
        helper.assertValueEqual(recipes.size(), 2 + 3 * materials(helper).size(), "minting recipes");
        helper.succeed();
    }

    /** The items and components a recipe viewer would show in each slot */
    private static String shown(RecipeHolder<?> recipe) {
        return recipe.value().getIngredients().stream().map(ingredient -> Stream.of(ingredient.getItems()).map(stack -> stack + " " + stack.getComponentsPatch()).toList()).toList().toString();
    }

    private static String steps(SequencedAssemblyRecipe recipe) {
        return recipe.getSequence().stream().map(step -> step.getRecipe().getType() + " " + step.getRecipe().getIngredients().stream().map(ingredient -> List.of(ingredient.getItems()).toString()).toList()
                + step.getRecipe().getFluidIngredients().stream().map(fluid -> fluid.amount()).toList()).toList().toString();
    }

    static List<RecipeHolder<?>> displayRecipes(GameTestHelper helper) {
        return recipes(helper).stream().filter(recipe -> recipe.value().getType() == AllRecipeTypes.DEPLOYING.getType()).toList();
    }

    private static List<RecipeHolder<?>> recipes(GameTestHelper helper) {
        return helper.getLevel().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.id().getNamespace().equals(Minting.MODID)).toList();
    }

    private static ItemStack output(ItemApplicationRecipe recipe) {
        return recipe.getRollableResults().getFirst().getStack();
    }

    private static Registry<CoinMaterial> materials(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(MintingRegistries.COIN_MATERIAL);
    }

    private static List<Holder<Item>> tag(String path) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
        return BuiltInRegistries.ITEM.getTag(tag).map(HolderSet.Named::stream).map(Stream::toList).orElse(List.of());
    }
}
