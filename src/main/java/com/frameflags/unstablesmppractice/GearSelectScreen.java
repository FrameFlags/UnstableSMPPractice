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
public final class GearSelectScreen extends Screen {
    public static int selectedMap = 0;
    private int selectedKit = 0;
    private String status = "Pick your gear, then START FIGHT.";

    public GearSelectScreen() {
        super(Text.literal("Unstable SMP Practice - Select Gear"));
    }

    @Override
    protected void init() {
        int rowHeight = 24;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;

        // Map info header
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Map: " + MapSelectScreen.MAP_NAMES.get(selectedMap)),
                button -> {})
                .dimensions(listX, startY - 28, listWidth, 20)
                .build());

        // Vertical list of kits.
        int index = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            final int kitIndex = index;
            int y = startY + index * (rowHeight + 4);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(kit.name + "  -  " + kit.id),
                    button -> {
                        selectedKit = kitIndex;
                        status = "Selected gear: " + kit.name;
                    })
                    .dimensions(listX + 24, y, listWidth - 24, rowHeight)
                    .build());
            index++;
        }

        int btnY = startY + PracticeContent.kits().size() * (rowHeight + 4) + 8;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("START FIGHT"),
                button -> startFight())
                .dimensions(listX, btnY, listWidth, 30)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back to Map Select"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new MapSelectScreen());
                    }
                })
                .dimensions(listX, btnY + 38, listWidth / 2 - 4, 24)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Vanilla Worlds"),
                button -> {
                    MinecraftClient client = this.client;
                    if (client != null) {
                        UnstableSMPPracticeClient.allowWorldSelect = true;
                        client.setScreen(new SelectWorldScreen(this));
                    }
                })
                .dimensions(listX + listWidth / 2 + 4, btnY + 38, listWidth / 2 - 4, 24)
                .build());
    }

    private void startFight() {
        MinecraftClient client = this.client;
        ContentData.KitDef kit = orderedKit(selectedKit);
        if (kit == null) {
            status = "Choose gear first.";
            return;
        }

        if (client != null && client.world != null) {
            ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(
                    selectedMap + 1, selectedMap, kit.id));
            client.setScreen(null);
        } else {
            UnstableSMPPracticeClient.pendingLevel = selectedMap + 1;
            UnstableSMPPracticeClient.pendingMap = selectedMap;
            UnstableSMPPracticeClient.pendingKit = kit.id;
            UnstableSMPPracticeClient.pendingFight = true;
            UnstableSMPPracticeClient.allowWorldSelect = true;
            if (client != null) {
                client.setScreen(new SelectWorldScreen(this));
            }
            status = "Select or create a world, then click Play. The fight starts automatically.";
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

        int rowHeight = 24;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int[] colors = {0x55FF55, 0x00AAFF, 0xFFAA00, 0xFF55FF};
        int index = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            int y = startY + index * (rowHeight + 4);
            context.fill(listX, y, listX + 20, y + rowHeight, 0xFF333333);
            context.fill(listX + 2, y + 2, listX + 18, y + rowHeight - 2, colors[index % colors.length] | 0xFF000000);
            String initial = kit.name.substring(0, 1).toUpperCase();
            context.drawTextWithShadow(this.textRenderer, Text.literal(initial),
                    listX + 10 - this.textRenderer.getWidth(initial) / 2, y + 8, 0xFFFFFF);
            index++;
        }

        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 24, 0xFFDD55);
    }
}
