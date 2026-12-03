package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.util.List;

@Environment(EnvType.CLIENT)
public final class ConfigScreen extends Screen {
    private final FightType fightType;
    private FightMode selectedMode = FightMode.ONE_V_ONE;
    private String selectedKit = null;
    private String status = "Configure your battle.";

    public ConfigScreen(FightType fightType) {
        super(Text.literal("Unstable SMP Practice - Configure"));
        this.fightType = fightType;
        MapProfile profile = MapProfile.forType(fightType);
        String def = profile.defaultKitId();
        if (def != null && PracticeContent.kit(def) != null) {
            selectedKit = def;
        } else if (PracticeContent.kits().iterator().hasNext()) {
            selectedKit = PracticeContent.kits().iterator().next().id();
        }
    }

    @Override
    protected void init() {
        int listWidth = 360;
        int listX = (this.width - listWidth) / 2;
        int startY = 40;
        int rowHeight = 22;

        // Header
        this.addDrawableChild(USPButton.secondary(listX, startY - 28, listWidth, 20,
                Text.literal("Fight: " + fightType.displayName), button -> {}));

        // Mode selection
        int modeY = startY;
        this.addDrawableChild(USPButton.secondary(listX, modeY, listWidth, 16,
                Text.literal("Mode (bot count):"), button -> {}));
        int modeIndex = 0;
        int modeStartY = modeY + 20;
        for (FightMode mode : FightMode.values()) {
            final FightMode m = mode;
            int y = modeStartY + modeIndex * (rowHeight + 2);
            int[] modeColors = {0xFF55AA55, 0xFFFFAA33, 0xFFFF5555, 0xFFAA55FF};
            int c = modeColors[Math.min(modeIndex, modeColors.length - 1)];
            this.addDrawableChild(new USPButton(listX + 10, y, listWidth - 20, rowHeight,
                    Text.literal(mode.displayName + "  (" + mode.botCount + " bots)"),
                    button -> {
                        selectedMode = m;
                        status = "Mode: " + m.displayName;
                    }, c));
            modeIndex++;
        }

        // Kit selection
        int kitStartY = modeStartY + FightMode.values().length * (rowHeight + 2) + 12;
        this.addDrawableChild(USPButton.secondary(listX, kitStartY, listWidth, 16,
                Text.literal("Kit:"), button -> {}));
        int kitIndex = 0;
        int kitY = kitStartY + 20;
        MapProfile profile = MapProfile.forType(fightType);
        List<String> allowed = profile.allowedKitIds();
        for (KitDefinition kit : PracticeContent.kits()) {
            if (allowed != null && !allowed.isEmpty() && !allowed.contains(kit.id())) continue;
            final String kitId = kit.id();
            int y = kitY + kitIndex * (rowHeight + 2);
            int[] kitColors = {0xFF55AAFF, 0xFFFFAA33, 0xFFAA55FF, 0xFF55FFAA, 0xFFFF6666, 0xFFCCCCCC};
            int c = kitColors[kitIndex % kitColors.length];
            this.addDrawableChild(new USPButton(listX + 10, y, listWidth - 20, rowHeight,
                    Text.literal(kit.name()),
                    button -> {
                        selectedKit = kitId;
                        status = "Kit: " + kit.name();
                    }, c));
            kitIndex++;
        }

        int btnY = kitY + kitIndex * (rowHeight + 2) + 12;
        this.addDrawableChild(USPButton.primary(listX, btnY, listWidth, 30,
                Text.literal("PLAY"),
                button -> startFight()));

        this.addDrawableChild(USPButton.secondary(listX, btnY + 38, listWidth / 2 - 4, 24,
                Text.literal("Back"),
                button -> {
                    if (this.client != null) {
                        this.client.setScreen(new FightTypeScreen());
                    }
                }));

        this.addDrawableChild(USPButton.secondary(listX + listWidth / 2 + 4, btnY + 38, listWidth / 2 - 4, 24,
                Text.literal("Vanilla Worlds"),
                button -> {
                    MinecraftClient client = this.client;
                    if (client != null) {
                        UnstableSMPPracticeClient.allowWorldSelect = true;
                        client.setScreen(new SelectWorldScreen(this));
                    }
                }));
    }

    private void startFight() {
        if (selectedKit == null) {
            status = "Choose a kit first.";
            return;
        }

        MinecraftClient client = this.client;
        BattleConfiguration finalConfig = new BattleConfiguration(fightType, selectedMode, selectedKit);

        UnstableSMPPracticeClient.pendingFightType = finalConfig.fightType();
        UnstableSMPPracticeClient.pendingMode = finalConfig.mode();
        UnstableSMPPracticeClient.pendingKit = finalConfig.kitId();
        UnstableSMPPracticeClient.pendingFight = true;

        if (client != null && client.world != null) {
            ClientPlayNetworking.send(new PracticeNetworking.StartLevelPayload(
                    finalConfig.mode().ordinal() + 1,
                    finalConfig.fightType().ordinal(),
                    finalConfig.kitId()));
            UnstableSMPPracticeClient.pendingFight = false;
            client.setScreen(null);
        } else {
            status = "Loading fight world...";
            new Thread(() -> {
                boolean ok = WorldTemplateManager.ensureFightWorld(finalConfig.fightType());
                if (client != null) {
                    client.execute(() -> {
                        if (ok) {
                            WorldTemplateManager.loadFightWorld(finalConfig.fightType());
                        } else {
                            UnstableSMPPracticeClient.allowWorldSelect = true;
                            client.setScreen(new SelectWorldScreen(this));
                            status = "No bundled world for " + finalConfig.fightType().displayName;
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

        context.drawTextWithShadow(this.textRenderer, Text.literal(status),
                this.width / 2 - this.textRenderer.getWidth(status) / 2, this.height - 24, 0xFFDD55);
    }
}
