package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class WinScreen extends Screen {
    private final int levelId;
    private final int mapId;
    private final String kitId;
    private final int ticks;

    public WinScreen(int levelId, int mapId, String kitId, int ticks) {
        super(Text.literal("Victory!"));
        this.levelId = levelId;
        this.mapId = mapId;
        this.kitId = kitId;
        this.ticks = ticks;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int y = this.height / 2 - 20;

        this.addDrawableChild(USPButton.primary(center - 150, y, 300, 30,
                Text.literal("Next Level"),
                button -> {
                    if (levelId < 10) {
                        sendStart(levelId + 1);
                    }
                }));

        this.addDrawableChild(new USPButton(center - 150, y + 38, 300, 30,
                Text.literal("Retry Level"),
                button -> sendStart(levelId), 0xFFFFAA33));

        this.addDrawableChild(USPButton.secondary(center - 150, y + 76, 145, 30,
                Text.literal("Stay In Arena"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(null);
                    }
                }));

        this.addDrawableChild(USPButton.secondary(center + 5, y + 76, 145, 30,
                Text.literal("Level Select"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new FightTypeScreen());
                    }
                }));
    }

    private void sendStart(int targetLevel) {
        MinecraftClient client = this.client;
        if (client == null || client.world == null) {
            return;
        }
        // Preserve the kit the player actually chose for this run.
        ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(targetLevel, mapId, kitId));
        client.setScreen(null);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Text titleText = Text.literal("YOU WON - Level " + levelId);
        context.drawTextWithShadow(this.textRenderer, titleText,
                this.width / 2 - this.textRenderer.getWidth(titleText) / 2, this.height / 2 - 70, 0x55FF55);

        int seconds = ticks / 20;
        String time = String.format("%02d:%02d.%02d", seconds / 60, seconds % 60, (ticks % 20) * 5);
        Text timeText = Text.literal("Time: " + time);
        context.drawTextWithShadow(this.textRenderer, timeText,
                this.width / 2 - this.textRenderer.getWidth(timeText) / 2, this.height / 2 - 50, 0xFFFFFF);
    }
}
