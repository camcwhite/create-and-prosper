package ec.brooke.minting.client.rendering;

import ec.brooke.minting.Minting;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(value = Dist.CLIENT, modid = Minting.MODID)
public class CoinOverride extends BakedModelWrapper<BakedModel> {
    private static boolean enabled = true;

    private final CoinStyle style;
    private final ItemOverrides overrides = new ItemOverrides() {
        @Nullable
        @Override
        public BakedModel resolve(@NotNull BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            if (!enabled) return model;

            @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
            @Nullable ResourceKey<CoinMaterial> material = stack.get(MintingComponents.MATERIAL);
            if (design == null) design = material == null ? CoinDesign.DEFAULT : new CoinDesign(material, Bitmap.DEFAULT);
            return CoinCache.getModel(design, style);
        }
    };

    public CoinOverride(BakedModel originalModel, CoinStyle style) {
        super(originalModel);
        this.style = style;
    }

    @SubscribeEvent
    static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        BakedModel template = event.getModels().get(modelOf("coin"));
        if (template != null) CoinCache.setTemplate(template);

        wrap(event, "coin", CoinStyle.COIN);
        wrap(event, "planchet", CoinStyle.PLANCHET);
        wrap(event, "imprinted_planchet", CoinStyle.IMPRINTED);
    }

    private static void wrap(ModelEvent.ModifyBakingResult event, String item, CoinStyle style) {
        event.getModels().computeIfPresent(modelOf(item), (location, model) -> new CoinOverride(model, style));
    }

    private static ModelResourceLocation modelOf(String item) {
        return ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath(Minting.MODID, item));
    }

    public static void setEnabled(boolean enabled) {

        CoinOverride.enabled = enabled;
    }

    @Override
    public @NotNull ItemOverrides getOverrides() {
        return overrides;
    }
}
