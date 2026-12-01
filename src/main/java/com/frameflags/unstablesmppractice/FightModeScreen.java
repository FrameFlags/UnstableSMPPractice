package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)
public final class FightModeScreen extends Screen {
    private final FightType fightType;
    private FightMode selected = FightMode.ONE_V_ONE;
    private String status = "Select a mode.";

    public FightModeScreen(FightType fightType) {
        super(Text.literal("Unstable SMP Practice - Select Mode"));
        this.fightType = fightType;
    }

    @Override
    protected void init() {
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int rowHeight = 30;

        // Header
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Fight: " + fightType.displayName),
                button -> {})
                .dimensions(listX, startY - 28, listWidth, 20)
                .build());

        int index = 0;
        for (FightMode mode : FightMode.values()) {
            final FightMode m = mode;
            int y = startY + index * (rowHeight + 4);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(mode.displayName + "  (" + mode.botCount + " bots)"),
                    button -> {
                        selected = m;
                        status = "Selected: " + m.displayName;
                    })
                    .dimensions(listX + 24, y, listWidth - 24, rowHeight)
                    .build());
            index++;
        }

        int btnY = startY + FightMode.values().length * (rowHeight + 4) + 8;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("NEXT (Select Kit)"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new KitSelectionScreen(new BattleConfiguration(fightType, selected, null)));
                    }
                })
                .dimensions(listX, btnY, listWidth, 30)
                .build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new FightTypeScreen());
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

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawTextWithShadow(this.textRenderer, this.title,
                this.width / 2 - this.textRenderer.getWidth(this.title) / 2, 18, 0xFFFFFF);

        int rowHeight = 30;
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int[] colors = {0x55FF55, 0xFFAA00, 0xFF5555, 0xAA55FF};
        int index = 0;
        for (FightMode mode : FightMode.values()) {
            int y = startY + index * (rowHeight + 4);
            context.fill(listX, y, listX + 20, y + rowHeight, 0xFF333333);
            context.fill(listX + 2, y + 2, listX + 18, y + rowHeight - 2, colors[index % colors.length] | 0xFF000000);
            String num = String.valueOf(index + 1);
            context.drawTextWithShadow(this.textRenderer, Text.literal(num),
                    listX + 10 - this.textRenderer.getWidth(num) / 2, y + 11, 0xFFFFFF);
            index++;
        }

        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 24, 0xFFDD55);
    }
}
