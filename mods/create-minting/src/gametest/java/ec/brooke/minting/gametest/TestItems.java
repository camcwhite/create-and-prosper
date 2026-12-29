package ec.brooke.minting.gametest;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.items.components.Signature;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.UUID;

final class TestItems {
    static Bitmap design() {
        Bitmap bitmap = new Bitmap();
        bitmap.clear();
        for (int i = 0; i < Bitmap.SIZE; i++) bitmap.set(i, i, 1 + i % 3);
        return bitmap;
    }

    /** From this mod unless the name includes a namespace */
    static ResourceKey<CoinMaterial> material(String name) {
        return ResourceKey.create(MintingRegistries.COIN_MATERIAL, name.contains(":") ? ResourceLocation.parse(name) : ResourceLocation.fromNamespaceAndPath("minting", name));
    }

    /** The nugget the pack uses for a material, or a stand-in from the test tags if that mod isn't installed */
    static ItemStack nugget(GameTestHelper helper, String material) {
        ItemStack[] nuggets = helper.getLevel().registryAccess().registryOrThrow(MintingRegistries.COIN_MATERIAL)
                .getOrThrow(material(material)).ingredient().getItems();
        helper.assertTrue(nuggets.length > 0 && !nuggets[0].is(Items.BARRIER), "no nugget for " + material);
        for (String mod : List.of("create", "tfmg"))
            for (ItemStack nugget : nuggets)
                if (BuiltInRegistries.ITEM.getKey(nugget.getItem()).getNamespace().equals(mod)) return nugget.copyWithCount(1);
        return nuggets[0].copyWithCount(1);
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(() -> new GameTestAssertException(id + " isn't registered"));
    }

    static ItemStack punch() {
        return MintingItems.BLANKING_PUNCH.toStack();
    }

    /** Each name gets its own account */
    static Signature signature(String name) {
        return new Signature(UUID.nameUUIDFromBytes(name.getBytes()), name);
    }

    static ItemStack die(Bitmap shape, String minter) {
        ItemStack die = MintingItems.STRIKING_DIE.toStack();
        if (shape != null) die.set(MintingComponents.DIE_SHAPE, shape);
        if (minter != null) die.set(MintingComponents.MINTER, signature(minter));
        return die;
    }

    static ItemStack planchet(String material) {
        ItemStack planchet = MintingItems.PLANCHET.toStack();
        planchet.set(MintingComponents.MATERIAL, material(material));
        return planchet;
    }

    /** A planchet that this many of the two finishing steps have been done to */
    static ItemStack unfinished(String material, int step) {
        ItemStack planchet = planchet(material);
        ResourceLocation id = material(material).location();
        planchet.set(AllDataComponents.SEQUENCED_ASSEMBLY, new SequencedAssembly(
                ResourceLocation.fromNamespaceAndPath("minting", "finishing/" + id.getNamespace() + "/" + id.getPath()), step, step / 2f));
        return planchet;
    }

    static ItemStack coin(String material, Bitmap shape, String minter) {
        ItemStack coin = MintingItems.COIN.toStack();
        coin.set(MintingComponents.COIN_DESIGN, new CoinDesign(material(material), shape));
        coin.set(MintingComponents.MINTER, signature(minter));
        return coin;
    }

    static ServerPlayer player(GameTestHelper helper, String name) {
        return new FakePlayer(helper.getLevel(), new GameProfile(signature(name).id(), name));
    }

    private TestItems() {
    }
}
