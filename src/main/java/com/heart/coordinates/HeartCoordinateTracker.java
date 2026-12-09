package com.heart.coordinates;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class HeartCoordinateTracker implements ClientModInitializer {

    private static KeyBinding openMenuKey;
    private static int cleanupTicks;

    @Override
    public void onInitializeClient() {

        CoordinateStore.loadAndPurge();

        openMenuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.heart_coordinate_tracker.open",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_H,
                        KeyBinding.Category.MISC
                )
        );

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {

            if (client.player != null) {
                CoordinateStore.record(
                        client.player.getX(),
                        client.player.getY(),
                        client.player.getZ(),
                        System.currentTimeMillis()
                );
            } else {
                CoordinateStore.requestCaptureOnNextTick();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            if (++cleanupTicks >= 1200) {
                cleanupTicks = 0;
                CoordinateStore.purgeExpiredAndSave();
            }

            if (CoordinateStore.consumePendingCapture()
                    && client.player != null) {

                CoordinateStore.record(
                        client.player.getX(),
                        client.player.getY(),
                        client.player.getZ(),
                        System.currentTimeMillis()
                );
            }

            while (openMenuKey.wasPressed()) {
                client.setScreen(new CoordinateScreen());
            }
        });
    }
}
