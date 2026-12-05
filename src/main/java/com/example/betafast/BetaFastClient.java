package com.example.betafast;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class BetaFastClient implements ClientModInitializer {
    private static boolean wasComboPressed = false;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getWindow() == null) return;
            long handle = client.getWindow().getHandle();

            boolean ctrlDown = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_LEFT_CONTROL)
                            || InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_RIGHT_CONTROL);
            boolean delDown = InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_DELETE);

            boolean comboPressed = ctrlDown && delDown;

            if (comboPressed && !wasComboPressed) {
                triggerFastReload(client);
            }
            wasComboPressed = comboPressed;
        });
    }

    public static void triggerFastReload(MinecraftClient client) {
        int jars = HotReloadManager.reloadHotJars();

        if (client.player != null) {
            client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.4f);
            client.player.sendMessage(
                Text.literal("§b[BetaFAST] §fРесурсы и хот-модули (§a" + Math.max(0, jars) + "§f) перезагружены!"),
                true
            );
        }

        // Мгновенно обновляем текстуры, модели и переводы без выхода из игры
        client.reloadResources();
    }
}