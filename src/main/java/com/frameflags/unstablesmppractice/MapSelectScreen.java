package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;

@Environment(EnvType.CLIENT)
public final class MapSelectScreen extends Screen {
    private int selectedMap = 0;
    private String status = "Select a map to fight in.";

    public static final List<String> MAP_NAMES = Arrays.asList(
            "Default Arena",
            "Nether Arena",
            "End Arena"
    );

    public static final List<String> MAP_DESCRIPTIONS = Arrays.asList(
            "Stone brick arena with cobblestone walls.",
            "Netherrack floor with nether brick walls.",
            "End stone floor with purpur walls."
    );

    public MapSelectScreen() {
        super(Text.literal("Unstable SMP Practice - Select Map"));
    }

    @Override
    protected void init() {
        int rowHeight = 30;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;

        int index = 0;
        for (String mapName : MAP_NAMES) {
            final int mapIndex = index;
            int y = startY + index * (rowHeight + 4);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal((index + 1) + ". " + mapName + "  -  " + MAP_DESCRIPTIONS.get(index)),
                    button -> {
                        selectedMap = mapIndex;
                        status = "Selected: " + mapName;
                    })
                    .dimensions(listX + 24, y, listWidth - 24, rowHeight)
                    .build());
            index++;
        }

        int btnY = startY + MAP_NAMES.size() * (rowHeight + 4) + 8;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("NEXT (Pick Gear)"),
                button -> {
                    GearSelectScreen.selectedMap = selectedMap;
                    if (this.client != null) {
                        this.client.setScreen(new GearSelectScreen());
                    }
                })
                .dimensions(listX, btnY, listWidth, 30)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Vanilla Worlds"),
                button -> {
                    MinecraftClient client = this.client;
                    if (client != null) {
                        UnstableSMPPracticeClient.allowWorldSelect = true;
                        client.setScreen(new SelectWorldScreen(this));
                    }
                })
                .dimensions(listX, btnY + 38, listWidth / 2 - 4, 24)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(null);
                    }
                })
                .dimensions(listX + listWidth / 2 + 4, btnY + 38, listWidth / 2 - 4, 24)
                .build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(this.textRenderer, this.title,
                this.width / 2 - this.textRenderer.getWidth(this.title) / 2, 18, 0xFFFFFF);

        int rowHeight = 30;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int[] colors = {0x55FF55, 0xFF5500, 0xAAAAFF};
        for (int i = 0; i < MAP_NAMES.size(); i++) {
            int y = startY + i * (rowHeight + 4);
            context.fill(listX, y, listX + 20, y + rowHeight, 0xFF333333);
            context.fill(listX + 2, y + 2, listX + 18, y + rowHeight - 2, colors[i] | 0xFF000000);
            String num = String.valueOf(i + 1);
            context.drawTextWithShadow(this.textRenderer, Text.literal(num),
                    listX + 10 - this.textRenderer.getWidth(num) / 2, y + 11, 0xFFFFFF);
        }

        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 24, 0xFFDD55);
    }
}
