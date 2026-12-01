package com.frameflags.unstablesmppractice.mixin;

import com.frameflags.unstablesmppractice.LevelSelectScreen;
import com.frameflags.unstablesmppractice.UnstableSMPPracticeClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clicking "Singleplayer" opens the level select instead of the vanilla world list. */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void redirectSingleplayer(Screen screen, CallbackInfo ci) {
        if (UnstableSMPPracticeClient.allowWorldSelect) {
            UnstableSMPPracticeClient.allowWorldSelect = false;
            return;
        }
        if (screen instanceof SelectWorldScreen) {
            ci.cancel();
            MinecraftClient.getInstance().setScreen(new LevelSelectScreen());
        }
    }
}
