package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public final class UnstableSMPPracticeClient implements net.fabricmc.api.ClientModInitializer {
    /** Set for exactly one setScreen call so the level menu can hand control to vanilla world select. */
    public static boolean allowWorldSelect = false;

    private static final KeyBinding MENU_KEY = new KeyBinding(
            "key.unstablesmppractice.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P,
            "category.unstablesmppractice");

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(MENU_KEY);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (MENU_KEY.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new LevelSelectScreen());
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(PracticeNetworking.WinPayload.ID,
                (payload, context) -> context.client().execute(() ->
                        context.client().setScreen(new WinScreen(payload.levelId(), payload.kitId(), payload.ticks()))));
    }
}
