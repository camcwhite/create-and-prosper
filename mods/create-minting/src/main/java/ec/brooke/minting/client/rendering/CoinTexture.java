package ec.brooke.minting.client.rendering;

import com.mojang.blaze3d.platform.NativeImage;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.items.components.CoinDesign;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.FastColor;

import java.util.Objects;

public class CoinTexture {
    private static final int OFFSET = 3;
    private static final float BITMAP_1 = 0.85f;
    private static final float BITMAP_2 = 0.50f;
    private static final float IMPRINT_STEP = 0.15f;
    private static final float BEVEL_DARK = 0.20f;
    private static final float BEVEL_LIGHT = 0.45f;

    private CoinTexture() {
    }

    public static NativeImage build(CoinDesign coin, CoinStyle style) {
        RegistryAccess registries = Objects.requireNonNull(Minecraft.getInstance().level).registryAccess();
        NativeImage image = CoinCache.getMaterial(coin.material(registries));
        int dark = FastColor.ARGB32.opaque(coin.material(registries).dark());
        int light = FastColor.ARGB32.opaque(coin.material(registries).light());

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int px = image.getPixelRGBA(x, y);

                if (x < OFFSET || x >= OFFSET + Bitmap.SIZE || y < OFFSET || y >= OFFSET + Bitmap.SIZE) px = 0;
                else px = engrave(px, dark, coin.bitmap(), x - OFFSET, y - OFFSET, style);

                image.setPixelRGBA(x, y, px);

                if (isTransparent(px)) {
                    shade(image, x - 1, y, dark, BEVEL_DARK);
                    shade(image, x, y - 1, dark, BEVEL_DARK);
                    shade(image, x, y + 1, light, BEVEL_LIGHT);
                    shade(image, x + 1, y, light, BEVEL_LIGHT);
                }
            }
        }
        
        return image;
    }

    private static int engrave(int px, int dark, Bitmap bitmap, int x, int y, CoinStyle style) {
        if (style != CoinStyle.COIN && !CoinStyle.isInDisc(x, y)) return 0;
        int depth = 3 - bitmap.get(x, y);

        return switch (style) {
            case PLANCHET -> px;
            case IMPRINTED -> depth == 0 ? px : mix(px, dark, depth * IMPRINT_STEP);
            case COIN -> switch (depth) {
                case 0 -> px;
                case 1 -> mix(px, dark, BITMAP_2);
                case 2 -> mix(px, dark, BITMAP_1);
                default -> 0;
            };
        };
    }

    private static boolean isTransparent(int abgr) {
        return FastColor.ABGR32.alpha(abgr) == 0;
    }

    private static void shade(NativeImage image, int x, int y, int tintArgb, float strength) {
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) return;
        int px = image.getPixelRGBA(x, y);
        if (!isTransparent(px)) image.setPixelRGBA(x, y, mix(px, tintArgb, strength));
    }

    private static int mix(int abgr, int tintArgb, float t) {
        return FastColor.ABGR32.fromArgb32(FastColor.ARGB32.lerp(t, FastColor.ABGR32.fromArgb32(abgr), tintArgb));
    }
}
