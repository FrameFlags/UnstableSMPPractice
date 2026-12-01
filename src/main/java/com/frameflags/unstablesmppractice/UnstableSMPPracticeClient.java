package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class UnstableSMPPracticeClient implements net.fabricmc.api.ClientModInitializer {
    public static boolean allowWorldSelect = false;

    // Pending fight: stored when START FIGHT is clicked without a loaded world.
    public static int pendingLevel = -1;
    public static int pendingMap = 0;
    public static String pendingKit = null;
    public static boolean pendingFight = false;

    private static final KeyBinding MENU_KEY = new KeyBinding(
            "key.unstablesmppractice.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P,
            "category.unstablesmppractice");

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(MENU_KEY);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU_KEY.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new MapSelectScreen());
                }
            }
        });

        // Auto-start a pending fight when the player joins a world.
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (pendingFight && client.player != null) {
                client.execute(() -> {
                    ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(pendingLevel, pendingMap, pendingKit));
                    pendingFight = false;
                    pendingLevel = -1;
                    pendingMap = 0;
                    pendingKit = null;
                    client.setScreen(null);
                });
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(PracticeNetworking.WinPayload.ID,
                (payload, context) -> context.client().execute(() ->
                        context.client().setScreen(new WinScreen(payload.levelId(), payload.mapId(), payload.kitId(), payload.ticks()))));
    }
}
