package com.example.betafast;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

public class BetaFastMod implements ModInitializer {
    @Override
    public void onInitialize() {
        HotReloadManager.getHotFolder();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("olev")
                .then(CommandManager.literal("betafast")
                    .then(CommandManager.literal("reload")
                        .executes(context -> {
                            int count = HotReloadManager.reloadHotJars();
                            if (count >= 0) {
                                context.getSource().sendFeedback(() -> Text.literal("§b[BetaFAST] §aПерезагружено хот-модулей: " + count), false);
                                return 1;
                            } else {
                                context.getSource().sendError(Text.literal("[BetaFAST] Ошибка при перезагрузке! Смотри консоль."));
                                return 0;
                            }
                        })
                    )
                    .then(CommandManager.literal("info")
                        .executes(context -> {
                            String path = HotReloadManager.getHotFolder().toAbsolutePath().toString();
                            context.getSource().sendFeedback(() -> Text.literal("§b[BetaFAST] §fПапка хот-модов: §7" + path), false);
                            return 1;
                        })
                    )
                )
            );
        });
    }
}