package com.heart.coordinates;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.lwjgl.glfw.GLFW;

public class HeartCoordinateTracker implements ClientModInitializer {
    public static final String MOD_ID = "heart_coordinate_tracker";

    /** If the server still reports 0,0,0 after this many ticks, accept it as real. */
    private static final int ORIGIN_FALLBACK_TICKS = 40;
    private static final int GIVE_UP_TICKS = 600;
    private static final int PRUNE_INTERVAL_TICKS = 6000;

    private static KeyMapping openKey;
    private boolean pending;
    private int waitTicks;
    private int pruneTicks;

    @Override
    public void onInitializeClient() {
        CoordinateStore.load();

        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.heart_coordinate_tracker.open", GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));

        // Fires once per server login (not on dimension change). Multiplayer only.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            pending = client.getCurrentServer() != null;
            waitTicks = 0;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> pending = false);

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (pending) {
            waitTicks++;
            LocalPlayer p = mc.player;
            if (p != null && mc.level != null) {
                double x = p.getX();
                double y = p.getY();
                double z = p.getZ();
                boolean origin = x == 0D && y == 0D && z == 0D;
                // Origin = player entity exists but the server position packet has not applied yet.
                if (!origin || waitTicks >= ORIGIN_FALLBACK_TICKS) {
                    pending = false;
                    CoordinateStore.add(x, y, z);
                }
            }
            if (pending && waitTicks > GIVE_UP_TICKS) {
                pending = false;
            }
        }

        if (++pruneTicks >= PRUNE_INTERVAL_TICKS) {
            pruneTicks = 0;
            CoordinateStore.pruneAndSave();
        }

        while (openKey.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new HistoryScreen());
            }
        }
    }
}
