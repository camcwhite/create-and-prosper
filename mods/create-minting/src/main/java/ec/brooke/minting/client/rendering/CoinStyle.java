package ec.brooke.minting.client.rendering;

import ec.brooke.minting.data.Bitmap;

/** How far through minting a coin is, which decides how its texture is drawn */
public enum CoinStyle {
    /** Finished coin, struck all the way through */
    COIN,
    /** Blank metal disc without a design */
    PLANCHET,
    /** Metal disc with the design pressed faintly into it */
    IMPRINTED;

    private static final int[] DISC_INSET = {3, 2, 1, 0, 0, 0, 0, 1, 2, 3};

    static boolean isInDisc(int x, int y) {
        return x >= DISC_INSET[y] && x < Bitmap.SIZE - DISC_INSET[y];
    }
}
