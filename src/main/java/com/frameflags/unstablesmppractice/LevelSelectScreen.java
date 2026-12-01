package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class LevelSelectScreen extends Screen {
    private int selectedLevel = 1;
    private int selectedKit = 0;
    private String status = "Pick a level and a kit, then START FIGHT.";

    public LevelSelectScreen() {
        super(Text.literal("Unstable SMP Practice - Level Select"));
    }

    @Override
    protected void init() {
        int rowHeight = 24;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;

        // Vertical list of levels (like vanilla world select, with an icon per level).
        int index = 0;
        for (ContentData.LevelDef level : PracticeContent.levels()) {
            final int id = level.id;
            int y = startY + index * (rowHeight + 4);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal("  " + id + ". " + level.name),
                    button -> {
                        selectedLevel = id;
                        status = level.description;
                    })
                    .dimensions(listX + 24, y, listWidth - 24, rowHeight)
                    .build());
            index++;
        }

        int kitY = startY + PracticeContent.levels().size() * (rowHeight + 4) + 8;

        // Kit buttons in a horizontal row.
        index = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            final int kitIndex = index;
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(kit.name),
                    button -> {
                        selectedKit = kitIndex;
                        status = "Selected kit: " + kit.name;
                    })
                    .dimensions(listX + index * 86, kitY, 82, 24)
                    .build());
            index++;
        }

        int btnY = kitY + 32;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("START FIGHT"),
                button -> startFight())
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

    private void startFight() {
        MinecraftClient client = this.client;
        ContentData.KitDef kit = orderedKit(selectedKit);
        if (kit == null) {
            status = "Choose a kit first.";
            return;
        }

        if (client != null && client.world != null) {
            // World already loaded: send the packet directly.
            ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(selectedLevel, kit.id));
            client.setScreen(null);
        } else {
            // No world loaded: store the pending fight and redirect to world select.
            UnstableSMPPracticeClient.pendingLevel = selectedLevel;
            UnstableSMPPracticeClient.pendingKit = kit.id;
            UnstableSMPPracticeClient.pendingFight = true;
            UnstableSMPPracticeClient.allowWorldSelect = true;
            if (client != null) {
                client.setScreen(new SelectWorldScreen(this));
            }
            status = "Select or create a world. The fight will start automatically.";
        }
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

        // Draw a colored icon square for each level (like vanilla world icons).
        int rowHeight = 24;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int index = 0;
        int[] colors = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5555FF, 0xFF55FF, 0xAAAAAA, 0xFF0000, 0x880000};
        for (ContentData.LevelDef level : PracticeContent.levels()) {
            int y = startY + index * (rowHeight + 4);
            int color = colors[index % colors.length];
            // Icon background
            context.fill(listX, y, listX + 20, y + rowHeight, 0xFF333333);
            // Colored indicator
            context.fill(listX + 2, y + 2, listX + 18, y + rowHeight - 2, color | 0xFF000000);
            // Level number
            String num = String.valueOf(level.id);
            context.drawTextWithShadow(this.textRenderer, Text.literal(num),
                    listX + 10 - this.textRenderer.getWidth(num) / 2, y + 8, 0xFFFFFF);
            index++;
        }

        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 24, 0xFFDD55);
    }
}
