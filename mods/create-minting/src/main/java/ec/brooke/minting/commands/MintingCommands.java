package ec.brooke.minting.commands;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ec.brooke.minting.Minting;
import ec.brooke.minting.data.Bitmap;
import ec.brooke.minting.data.CoinMaterial;
import ec.brooke.minting.data.MintingRegistries;
import ec.brooke.minting.items.MintingItems;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import ec.brooke.minting.items.components.Signature;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;


@EventBusSubscriber
public class MintingCommands {
    private static final SimpleCommandExceptionType ERROR_NOT_COIN = new SimpleCommandExceptionType(Component.translatable("command.minting.not_coin"));

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal(Minting.MODID)
                        .then(Commands.literal("modify")
                                .requires(context -> context.hasPermission(2))
                                .then(Commands.literal("invert")
                                        .executes(context -> {
                                            ItemStack stack = context.getSource().getPlayerOrException().getInventory().getSelected();

                                            @Nullable CoinDesign coin = stack.get(MintingComponents.COIN_DESIGN);
                                            if (coin != null) stack.set(MintingComponents.COIN_DESIGN,
                                                    new CoinDesign(coin.materialKey(), coin.bitmap().inverted())
                                            );

                                            @Nullable Bitmap die = stack.get(MintingComponents.DIE_SHAPE);
                                            if (die != null) stack.set(MintingComponents.DIE_SHAPE, die.inverted());

                                            if (die == null && coin == null) throw ERROR_NOT_COIN.create();

                                            context.getSource().sendSuccess(
                                                    () -> Component.translatable("command.minting.modify.invert.success", stack.getDisplayName()),
                                                    false
                                            );

                                            return Command.SINGLE_SUCCESS;
                                        })).then(Commands.literal("material")
                                        .then(Commands.argument("material", ResourceArgument.resource(
                                                event.getBuildContext(),
                                                MintingRegistries.COIN_MATERIAL
                                        )).executes(context -> {
                                            ItemStack stack = context.getSource().getPlayerOrException().getInventory().getSelected();
                                            @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
                                            ResourceKey<CoinMaterial> key = ResourceArgument.getResource(context, "material",
                                                    MintingRegistries.COIN_MATERIAL
                                            ).key();

                                            if (design != null) stack.set(MintingComponents.COIN_DESIGN, new CoinDesign(key, design.bitmap()));
                                            else throw ERROR_NOT_COIN.create();

                                            context.getSource().sendSuccess(
                                                    () -> Component.translatable("command.minting.modify.material.success", key.location().toString()),
                                                    false
                                            );

                                            return Command.SINGLE_SUCCESS;
                                        }))).then(Commands.literal("minter")
                                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                                .executes(context -> {
                                                    ItemStack stack = context.getSource().getPlayerOrException().getInventory().getSelected();
                                                    if (stack.getItem() != MintingItems.COIN.asItem()) throw ERROR_NOT_COIN.create();
                                                    Collection<GameProfile> players = GameProfileArgument.getGameProfiles(context, "player");
                                                    if (players.size() != 1) throw EntityArgument.ERROR_NOT_SINGLE_PLAYER.create();
                                                    Signature minter = Signature.of(players.iterator().next());
                                                    stack.set(MintingComponents.MINTER, minter);

                                                    context.getSource().sendSuccess(
                                                            () -> Component.translatable("command.minting.modify.minter.success", minter.name()),
                                                            false
                                                    );

                                                    return Command.SINGLE_SUCCESS;
                                                }))).then(Commands.literal("dieify")
                                        .executes(context -> {
                                            ServerPlayer player = context.getSource().getPlayerOrException();

                                            ItemStack stack = player.getInventory().getSelected();
                                            @Nullable CoinDesign design = stack.get(MintingComponents.COIN_DESIGN);
                                            if (design == null) throw ERROR_NOT_COIN.create();

                                            ItemStack die = MintingItems.STRIKING_DIE.toStack();
                                            die.set(MintingComponents.DIE_SHAPE, design.bitmap());
                                            @Nullable Signature minter = stack.get(MintingComponents.MINTER);
                                            if (minter != null) die.set(MintingComponents.MINTER, minter);
                                            player.getInventory().setItem(player.getInventory().selected, die);

                                            context.getSource().sendSuccess(
                                                    () -> Component.translatable("command.minting.modify.dieify.success"),
                                                    false
                                            );

                                            return Command.SINGLE_SUCCESS;
                                        })
                                )
                        )
        );
    }
}
