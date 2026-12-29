package ec.brooke.minting.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import ec.brooke.minting.Minting;
import ec.brooke.minting.MintingConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.Optional;

public record CoinMaterial(@NotNull Ingredient ingredient, @NotNull ResourceLocation texture, @NotNull Component name, int dark, int light, Optional<Integer> planchetsPerSheet) {

    public static final Codec<CoinMaterial> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CoinMaterial::ingredient),
            ResourceLocation.CODEC.fieldOf("texture").forGetter(CoinMaterial::texture),
            ComponentSerialization.CODEC.fieldOf("name").forGetter(CoinMaterial::name),
            Codec.INT.fieldOf("dark").forGetter(CoinMaterial::dark),
            Codec.INT.fieldOf("light").forGetter(CoinMaterial::light),
            Codec.intRange(1, 64).optionalFieldOf("planchets_per_sheet").forGetter(CoinMaterial::planchetsPerSheet)
    ).apply(instance, CoinMaterial::new));

    public static final CoinMaterial DEFAULT = new CoinMaterial(
            Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Minting.MODID, "unknown_material"))),
            ResourceLocation.fromNamespaceAndPath(Minting.MODID, "item/coin/unknown"),
            Component.translatable("item.minting.coin.unknown"),
            0x5e0909, 0x81bbeb, Optional.empty()
    );

    /**
     * Finds the material a sheet can be cut into. If several materials accept it, the first by id is used.
     */
    public static Optional<Holder.Reference<CoinMaterial>> resolve(HolderLookup.Provider registries, ItemStack sheet) {
        if (sheet.isEmpty()) return Optional.empty();
        return registries.lookupOrThrow(MintingRegistries.COIN_MATERIAL).listElements()
                .filter(holder -> holder.value().ingredient().test(sheet))
                .min(Comparator.comparing(holder -> holder.key().location()));
    }

    /** How many planchets one sheet is cut into, from this material if it says so and otherwise from the config */
    public int planchets() {
        return planchetsPerSheet.orElseGet(MintingConfig::planchetsPerSheet);
    }

    /**
     * Looks up the display name of a material on either logical side, without touching client-only classes.
     *
     * @return the name, or empty if no registries are currently available
     */
    public static Optional<Component> nameOf(ResourceKey<CoinMaterial> key) {
        HolderLookup.RegistryLookup<CoinMaterial> lookup = CommonHooks.resolveLookup(MintingRegistries.COIN_MATERIAL);
        if (lookup == null) return Optional.empty();
        return Optional.of(lookup.get(key).map(holder -> holder.value().name()).orElse(DEFAULT.name()));
    }
}
