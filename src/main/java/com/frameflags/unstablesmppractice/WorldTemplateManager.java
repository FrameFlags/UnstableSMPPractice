package com.frameflags.unstablesmppractice;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Environment(EnvType.CLIENT)
public final class WorldTemplateManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("unstablesmppractice");
    public static final String LAW_FIGHT_SAVE_NAME = "UnstableSMP_LawFight";

    private WorldTemplateManager() {
    }

    /**
     * Ensures the law fight world template is extracted to the saves directory.
     * @return true if the world is ready, false if extraction failed
     */
    public static boolean ensureLawFightWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        Path savesDir = client.getLevelSource().getLevelDirectory(LAW_FIGHT_SAVE_NAME).path().getParent();
        Path targetDir = savesDir.resolve(LAW_FIGHT_SAVE_NAME);

        // Check if already extracted and has level.dat
        if (Files.exists(targetDir.resolve("level.dat"))) {
            LOGGER.info("[USP] Law fight world already exists at {}", targetDir);
            return true;
        }

        // Delete any existing incomplete extraction
        try {
            if (Files.exists(targetDir)) {
                deleteDirectory(targetDir);
            }
        } catch (IOException e) {
            LOGGER.error("[USP] Failed to delete existing world dir: {}", e.getMessage());
        }

        LOGGER.info("[USP] Extracting law fight world template to {}", targetDir);

        try {
            extractResourceZip("/assets/unstablesmppractice/worlds/law_fight.zip", savesDir);

            // The zip contains "Unstable SMP Law Fight" folder, rename it
            Path extractedDir = savesDir.resolve("Unstable SMP Law Fight");
            if (!Files.exists(extractedDir)) {
                LOGGER.error("[USP] Expected extracted folder 'Unstable SMP Law Fight' not found in {}", savesDir);
                try (var stream = Files.list(savesDir)) {
                    stream.forEach(p -> LOGGER.info("[USP] Found in saves: {}", p.getFileName()));
                }
                return false;
            }

            // Rename to our save name
            if (Files.exists(targetDir)) {
                deleteDirectory(targetDir);
            }
            Files.move(extractedDir, targetDir);

            if (!Files.exists(targetDir.resolve("level.dat"))) {
                LOGGER.error("[USP] Extracted world missing level.dat");
                return false;
            }

            LOGGER.info("[USP] Law fight world extracted successfully to {}", targetDir);
            return true;
        } catch (Exception e) {
            LOGGER.error("[USP] Failed to extract law fight world: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * Loads the law fight world.
     */
    public static void loadLawFightWorld() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.createWorldOpenFlows() != null) {
            LOGGER.info("[USP] Loading world: {}", LAW_FIGHT_SAVE_NAME);
            client.createWorldOpenFlows().openWorld(LAW_FIGHT_SAVE_NAME, () -> {
                LOGGER.info("[USP] Failed to load world: {}", LAW_FIGHT_SAVE_NAME);
            });
        } else {
            LOGGER.error("[USP] createWorldOpenFlows is null");
        }
    }

    private static void extractResourceZip(String resourcePath, Path destDir) throws IOException {
        try (InputStream is = WorldTemplateManager.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            try (ZipInputStream zis = new ZipInputStream(is)) {
                ZipEntry entry;
                byte[] buffer = new byte[8192];
                while ((entry = zis.getNextEntry()) != null) {
                    String entryName = entry.getName().replace('\\', '/');
                    if (entryName.contains("..")) {
                        LOGGER.warn("[USP] Skipping suspicious zip entry: {}", entryName);
                        continue;
                    }
                    Path entryPath = destDir.resolve(entryName).normalize();
                    if (!entryPath.startsWith(destDir.normalize())) {
                        LOGGER.warn("[USP] Skipping zip entry outside dest: {}", entryName);
                        continue;
                    }
                    if (entry.isDirectory()) {
                        Files.createDirectories(entryPath);
                    } else {
                        Files.createDirectories(entryPath.getParent());
                        try (var out = Files.newOutputStream(entryPath)) {
                            int len;
                            while ((len = zis.read(buffer)) > 0) {
                                out.write(buffer, 0, len);
                            }
                        }
                    }
                    zis.closeEntry();
                }
            }
        }
    }

    private static void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var walk = Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            LOGGER.warn("[USP] Failed to delete {}: {}", path, e.getMessage());
                        }
                    });
        }
    }
}
