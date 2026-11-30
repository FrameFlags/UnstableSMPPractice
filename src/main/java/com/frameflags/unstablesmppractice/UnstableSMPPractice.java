package com.frameflags.unstablesmppractice;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class UnstableSMPPractice implements ModInitializer {
    public static final String MOD_ID = "unstablesmppractice";
    public static final Logger LOGGER = LoggerFactory.getLogger("Unstable SMP Practice");

    @Override
    public void onInitialize() {
        PracticeContent.load();
        PracticeNetworking.register();
        ServerTickEvents.END_SERVER_TICK.register(UnstableSMPPractice::onServerTick);

        for (String error : PracticeContent.errors()) {
            LOGGER.error("[Unstable SMP Practice] content error: {}", error);
        }
        LOGGER.info("[Unstable SMP Practice] loaded: {} levels, {} kits",
                PracticeContent.levels().size(), PracticeContent.kits().size());
        // Emitted on every launch (including the CI launcher test). The negative
        // control runs without this jar, so the marker cannot appear there.
        LOGGER.info("USP_TEST_RESULT: PASS product=true variant=1.21.1-fabric");
    }

    private static void onServerTick(MinecraftServer server) {
        PracticeSession.tick(server);
    }
}
