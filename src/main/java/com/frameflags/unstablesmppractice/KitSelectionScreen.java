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
public final class KitSelectionScreen extends Screen {
    private final BattleConfiguration config;
    private String selectedKit = null;
    private String status = "Select your kit.";

    public KitSelectionScreen(BattleConfiguration config) {
        super(Text.literal("Unstable SMP Practice - Select Kit"));
        this.config = config;
        // Pre-select first kit if available
        if (PracticeContent.kits().iterator().hasNext()) {
            selectedKit = PracticeContent.kits().iterator().next().id;
        }
    }

    @Override
    protected void init() {
        int listWidth = 340;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int rowHeight = 24;

        // Header
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Fight: " + config.fightType().displayName + " | Mode: " + config.mode().displayName),
                button -> {})
                .dimensions(listX, startY - 28, listWidth, 20)
                .build());

        int index = 0;
        for (ContentData.KitDef kit : PracticeContent.kits()) {
            final String kitId = kit.id;
            int y = startY + index * (rowHeight + 4);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(kit.name),
                    button -> {
                        selectedKit = kitId;
                        status = "Selected kit: " + kit.name;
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

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Back"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new FightModeScreen(config.fightType()));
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
        if (selectedKit == null) {
            status = "Choose a kit first.";
            return;
        }

        MinecraftClient client = this.client;
        BattleConfiguration finalConfig = new BattleConfiguration(config.fightType(), config.mode(), selectedKit);

        // Store pending fight so it auto-starts when the world loads
        UnstableSMPPracticeClient.pendingFightType = finalConfig.fightType();
        UnstableSMPPracticeClient.pendingMode = finalConfig.mode();
        UnstableSMPPracticeClient.pendingKit = finalConfig.kitId();
        UnstableSMPPracticeClient.pendingFight = true;

        if (client != null && client.level != null) {
            // World already loaded: send the packet directly.
            ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(
                    finalConfig.mode().ordinal() + 1,
                    finalConfig.fightType().ordinal(),
                    finalConfig.kitId()));
            UnstableSMPPracticeClient.pendingFight = false;
            client.setScreen(null);
        } else {
            // No world loaded: extract and load the law fight world template.
            status = "Loading fight world...";
            new Thread(() -> {
                boolean ok = WorldTemplateManager.ensureLawFightWorld();
                if (client != null) {
                    client.execute(() -> {
                        if (ok) {
                            WorldTemplateManager.loadLawFightWorld();
                        } else {
                            // Fallback: show world select so user can pick/create a world
                            UnstableSMPPracticeClient.allowWorldSelect = true;
                            client.setScreen(new SelectWorldScreen(this));
                            status = "Failed to load fight world. Select or create a world manually.";
                        }
                    });
                }
            }, "usp-world-loader").start();
        }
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
