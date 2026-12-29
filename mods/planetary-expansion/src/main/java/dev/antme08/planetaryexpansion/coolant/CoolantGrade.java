package dev.antme08.planetaryexpansion.coolant;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Fork: coolants of the warp drive, the space transporter and the inertial dampener. Liquid nitrogen is the good one; cooling
 * fluid (TFMG) is a backup that costs twice the fluid and takes twice as long to cool a machine down.
 */
public enum CoolantGrade {
    // checked in this order: a fluid in both tags counts as nitrogen
    NITROGEN("nitrogen", 1, 1), COOLING_FLUID("cooling_fluid", 2, 2);

    private final TagKey<Fluid> tag;
    /** How many times more fluid every action uses, and how many times longer a cooldown takes, than with nitrogen. */
    public final int cost, time;

    CoolantGrade(String tag, int cost, int time) {
        this.tag = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", tag));
        this.cost = cost;
        this.time = time;
    }

    /** Grade of a fluid, or null if it isn't a coolant. */
    public static CoolantGrade of(FluidStack stack) {
        for (CoolantGrade g : values()) if (stack.is(g.tag)) return g;
        return null;
    }

    public static boolean isCoolant(FluidStack stack) {
        return of(stack) != null;
    }

    /** Grade of the fluid in a tank. An empty tank counts as nitrogen, so that costs are shown for the best coolant. */
    public static CoolantGrade inTank(FluidStack stack) {
        CoolantGrade g = of(stack);
        return g == null ? NITROGEN : g;
    }
}
