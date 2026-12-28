package ec.brooke.minting.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import ec.brooke.minting.Minting;
import ec.brooke.minting.client.rendering.CoinCache;
import ec.brooke.minting.client.rendering.CoinOverride;
import ec.brooke.minting.client.rendering.CoinStyle;
import ec.brooke.minting.client.rendering.CoinTexture;
import ec.brooke.minting.commands.SaveException;
import ec.brooke.minting.items.components.CoinDesign;
import ec.brooke.minting.items.components.MintingComponents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;

/** Rendering commands only make sense on the client, and would crash on a dedicated server */
@EventBusSubscriber(value = Dist.CLIENT, modid = Minting.MODID)
public class MintingClientCommands {
    private static final SimpleCommandExceptionType ERROR_NOT_COIN = new SimpleCommandExceptionType(Component.translatable("command.minting.not_coin"));

    @SubscribeEvent
    public static void registerCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal(Minting.MODID)
                        .then(Commands.literal("render")
                                .then(Commands.literal("enable").then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(context -> {
                                            boolean enabled = BoolArgumentType.getBool(context, "enabled");
                                            CoinOverride.setEnabled(enabled);
                                            CoinCache.reset();

                                            context.getSource().sendSuccess(
                                                    () -> Component.translatable(enabled ? "command.minting.render.enable.enabled" :
                                                                                 "command.minting.render.enable.disabled"),
                                                    false
                                            );

                                            return Command.SINGLE_SUCCESS;
                                        })))
                                .then(Commands.literal("rebuild").executes(context -> {
                                    CoinCache.reset();

                                    context.getSource().sendSuccess(
                                            () -> Component.translatable("command.minting.render.rebuild.success"),
                                            false
                                    );

                                    return Command.SINGLE_SUCCESS;
                                })).then(Commands.literal("save").executes(context -> {
                                    ItemStack stack = Objects.requireNonNull(Minecraft.getInstance().player).getInventory().getSelected();
                                    @Nullable CoinDesign coin = stack.get(MintingComponents.COIN_DESIGN);
                                    if (coin == null) throw ERROR_NOT_COIN.create();

                                    File directory = new File(Minecraft.getInstance().gameDirectory, Screenshot.SCREENSHOT_DIR);
                                    File target = getFile(directory);

                                    try (NativeImage image = CoinTexture.build(coin, CoinStyle.COIN)) {
                                        Files.createDirectories(directory.toPath());
                                        image.writeToFile(target);
                                    } catch (IOException e) {
                                        Minting.LOGGER.error("Failed to save coin render to file", e);
                                        throw SaveException.create(e.toString());
                                    }

                                    context.getSource().sendSuccess(
                                            () -> Component.translatable("command.minting.render.save.success",
                                                    Component.literal(target.getName()).withStyle(s -> s.withUnderlined(true)
                                                            .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, target.getAbsolutePath())))
                                            ),
                                            false
                                    );

                                    return Command.SINGLE_SUCCESS;
                                })))
        );
    }

    private static File getFile(File gameDirectory) {
        String s = Util.getFilenameFormattedDateTime();
        int i = 1;

        while (true) {
            File file1 = new File(gameDirectory, s + (i == 1 ? "" : "_" + i) + ".png");
            if (!file1.exists()) {
                return file1;
            }

            i++;
        }
    }
}
