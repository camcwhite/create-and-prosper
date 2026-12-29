package dev.antme08.planetaryexpansion.nitrogen.client;

import dev.antme08.planetaryexpansion.PlanetaryExpansion;
import dev.antme08.planetaryexpansion.nitrogen.LiquidNitrogen;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

/** Client side of the liquid nitrogen: textures and fog. */
public final class LiquidNitrogenClient {
    private LiquidNitrogenClient() {}

    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(PlanetaryExpansion.MODID, "block/liquid_nitrogen_still");
    private static final ResourceLocation FLOW = ResourceLocation.fromNamespaceAndPath(PlanetaryExpansion.MODID, "block/liquid_nitrogen_flow");

    public static void register(IEventBus modBus) {
        modBus.addListener(LiquidNitrogenClient::extensions);
    }

    private static void extensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOW;
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                                           float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.62f, 0.80f, 0.90f);
            }
        }, LiquidNitrogen.TYPE.get());
    }
}
