package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class LevelSelectScreen extends Screen {
    private int selectedLevel = 1;
    private int selectedKit = 0;
    private String status = "Pick a level and a kit, then START FIGHT. Press P in a world to reopen this menu.";

    public LevelSelectScreen() {
        super(Text.literal("Unstable SMP Practice - Level Select"));
    }

    @Override
    protected void init() {
        int levelColumns = 5;
        int levelWidth = 150;
        int levelHeight = 28;
        int startX = (this.width - levelColumns * levelWidth) / 2;

        int index = 0;
        for (ContentData.LevelDef level : PracticeContent.levels()) {
            int column = index % levelColumns;
            int row = index / levelColumns;
            int id = level.id;
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(id + ". " + level.name),
                    button -> {
                        selectedLevel = id;
                        status = level.description;
                    })
                    .dimensions(startX + column * levelWidth, 50 + row * (levelHeight + 6),
                            levelWidth - 6, levelHeight)
                    .build());
            index++;
        }

        int kitY = 50 + 2 * (levelHeight + 6) + 10;
        index = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            final int kitIndex = index;
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("Kit: " + kit.name),
                    button -> {
                        selectedKit = kitIndex;
                        status = "Selected kit: " + kit.name;
                    })
                    .dimensions(this.width / 2 - 310 + index * 156, kitY, 150, 28)
                    .build());
            index++;
        }

        this.addDrawableChild(ButtonWidget.builder(Text.literal("START FIGHT"),
                button -> startFight())
                .dimensions(this.width / 2 - 150, kitY + 42, 300, 32)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Vanilla Worlds"),
                button -> {
                    MinecraftClient client = this.client;
                    if (client != null) {
                        UnstableSMPPracticeClient.allowWorldSelect = true;
                        client.setScreen(new SelectWorldScreen(this));
                    }
                })
                .dimensions(this.width / 2 - 150, kitY + 82, 145, 26)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(null);
                    }
                })
                .dimensions(this.width / 2 + 5, kitY + 82, 145, 26)
                .build());
    }

    private void startFight() {
        MinecraftClient client = this.client;
        if (client == null || client.world == null) {
            status = "Load a world first: click Vanilla Worlds, create/load a world, then press P here.";
            return;
        }
        ContentData.KitDef kit = orderedKit(selectedKit);
        if (kit == null) {
            status = "Choose a kit first.";
            return;
        }
        ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(selectedLevel, kit.id));
        client.setScreen(null);
    }

    private static ContentData.KitDef orderedKit(int index) {
        int i = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            if (i++ == index) {
                return kit;
            }
        }
        return null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(this.textRenderer, this.title,
                this.width / 2 - this.textRenderer.getWidth(this.title) / 2, 18, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 46, 0xFFDD55);
        context.drawTextWithShadow(this.textRenderer,
                Text.literal("Level " + selectedLevel + " / Kit " + orderedKit(selectedKit).name),
                this.width / 2 - 90, kitSummaryY(), 0xAAAAAA);
    }

    private int kitSummaryY() {
        return 50 + 2 * 34 + 10 - 16;
    }
}
