package dev.antme08.planetaryexpansion.nitrogen;

import dev.antme08.planetaryexpansion.PlanetaryExpansion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Liquid nitrogen for the warp drive, the space transporter, the inertial dampener and the underground pockets of the Ice
 * World and Thalassa. Added in the Split the Atom + TFMG fork to replace Create: Nuclear's, following TitanBlocks' methane.
 * The machines accept any fluid in c:nitrogen; the tag, recipe and textures come from generate.py (build_liquid_nitrogen).
 */
public final class LiquidNitrogen {
    private LiquidNitrogen() {}

    private static final String MODID = PlanetaryExpansion.MODID;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, MODID);

    /** 77 K: it boils at -196 °C. */
    public static final DeferredHolder<FluidType, FluidType> TYPE = FLUID_TYPES.register("liquid_nitrogen", () -> new FluidType(
            FluidType.Properties.create().descriptionId("block." + MODID + ".liquid_nitrogen")
                    .canSwim(true).canDrown(true).canPushEntity(true).supportsBoating(true)
                    .density(807).viscosity(1000).temperature(77).fallDistanceModifier(0.4F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE =
            FLUIDS.register("liquid_nitrogen", () -> new BaseFlowingFluid.Source(LiquidNitrogen.properties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING =
            FLUIDS.register("flowing_liquid_nitrogen", () -> new BaseFlowingFluid.Flowing(LiquidNitrogen.properties()));

    public static final DeferredBlock<LiquidBlock> BLOCK = BLOCKS.register("liquid_nitrogen", () -> new NitrogenBlock(SOURCE.get(),
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.ICE)));

    /** It boils all the time, so wisps of cold vapour drift off the open surface. */
    private static final class NitrogenBlock extends LiquidBlock {
        NitrogenBlock(FlowingFluid fluid, Properties properties) {
            super(fluid, properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            super.animateTick(state, level, pos, random);
            if (random.nextInt(4) != 0 || !level.getBlockState(pos.above()).isAir()) return;
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextDouble(),
                    pos.getY() + state.getFluidState().getOwnHeight() + 0.1, pos.getZ() + random.nextDouble(),
                    (random.nextDouble() - 0.5) * 0.04, 0.005, (random.nextDouble() - 0.5) * 0.04);
        }
    }

    public static final DeferredItem<BucketItem> BUCKET = ITEMS.register("liquid_nitrogen_bucket",
            () -> new BucketItem(SOURCE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING).block(BLOCK).bucket(BUCKET);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        FLUID_TYPES.register(modBus);
        FLUIDS.register(modBus);
        modBus.addListener(LiquidNitrogen::creativeTab);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        ResourceLocation tab = event.getTabKey().location();
        if (!(tab.getNamespace().equals("rocketnautics") && tab.getPath().equals("world_tab"))) return;
        event.accept(BUCKET.get().getDefaultInstance(), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }
}
