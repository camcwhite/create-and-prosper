package ec.brooke.minting.gametest;

import com.mojang.authlib.GameProfile;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.items.components.Signature;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.UUID;

final class TestItems {
    static Bitmap design() {
        Bitmap bitmap = new Bitmap();
        bitmap.clear();
        for (int i = 0; i < Bitmap.SIZE; i++) bitmap.set(i, i, 1 + i % 3);
        return bitmap;
    }

    static ResourceKey<CoinMaterial> material(String name) {
        return ResourceKey.create(MintingRegistries.COIN_MATERIAL, ResourceLocation.fromNamespaceAndPath("minting", name));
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
