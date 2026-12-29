package ec.brooke.minting;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world server settings, synced to clients */
public class MintingConfig {
    public static final int DEFAULT_PLANCHETS_PER_SHEET = 4;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue PLANCHETS_PER_SHEET = BUILDER
            .comment("How many planchets a Deployer cuts from one metal sheet. Materials can override this in their data pack file.")
            .defineInRange("blanking.planchets_per_sheet", DEFAULT_PLANCHETS_PER_SHEET, 1, 64);

    public static final ModConfigSpec SPEC = BUILDER.build();

    /** Data packs are first loaded before the config is, so this falls back to the default until then */
    public static int planchetsPerSheet() {
        return SPEC.isLoaded() ? PLANCHETS_PER_SHEET.get() : DEFAULT_PLANCHETS_PER_SHEET;
    }
}
