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
import java.util.Comparator;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Environment(EnvType.CLIENT)
public final class WorldTemplateManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("unstablesmppractice");
    public static final String LAW_FIGHT_SAVE_NAME = "UnstableSMP_LawFight";
    public static final String NULL_FIGHT_SAVE_NAME = "UnstableSMP_NullFight";

    private WorldTemplateManager() {
    }

    public static String saveNameFor(FightType type) {
        if (type == null) return LAW_FIGHT_SAVE_NAME;
        return switch (type) {
            case LAW_FIGHT -> LAW_FIGHT_SAVE_NAME;
            case NULL_FIGHT -> NULL_FIGHT_SAVE_NAME;
        };
    }

    public static String resourceFor(FightType type) {
        if (type == null) return "/assets/unstablesmppractice/worlds/law_fight.zip";
        return switch (type) {
            case LAW_FIGHT -> "/assets/unstablesmppractice/worlds/law_fight.zip";
            case NULL_FIGHT -> "/assets/unstablesmppractice/worlds/null_fight.zip";
        };
    }

    /**
     * Ensures the fight world template is extracted to saves. Returns true if ready.
     */
    public static boolean ensureFightWorld(FightType type) {
        String saveName = saveNameFor(type);
        String resourcePath = resourceFor(type);
        MinecraftClient client = MinecraftClient.getInstance();
        Path savesDir = client.getLevelStorage().getSavesDirectory();
        Path targetDir = savesDir.resolve(saveName);

        if (Files.exists(targetDir.resolve("level.dat"))) {
            LOGGER.info("[USP] Fight world already exists at {}", targetDir);
            return true;
        }

        try {
            if (Files.exists(targetDir)) {
                deleteDirectory(targetDir);
            }
        } catch (IOException e) {
            LOGGER.error("[USP] Failed to delete existing world dir: {}", e.getMessage());
        }

        LOGGER.info("[USP] Extracting fight world template {} to {}", resourcePath, targetDir);

        try (InputStream probe = WorldTemplateManager.class.getResourceAsStream(resourcePath)) {
            if (probe == null) {
                LOGGER.warn("[USP] No bundled world template for {} ({}). User must provide a save named '{}'.",
                        type, resourcePath, saveName);
                return false;
            }
        } catch (IOException ignored) {
        }

        try {
            extractResourceZip(resourcePath, savesDir);

            // Find the extracted folder: prefer one containing level.dat that isn't the target.
            Path extractedDir = findExtractedWorldDir(savesDir, saveName);
            if (extractedDir == null) {
                LOGGER.error("[USP] Could not locate extracted world folder for {}", resourcePath);
                return false;
            }

            if (!extractedDir.equals(targetDir)) {
                if (Files.exists(targetDir)) deleteDirectory(targetDir);
                Files.move(extractedDir, targetDir);
            }

            if (!Files.exists(targetDir.resolve("level.dat"))) {
                LOGGER.error("[USP] Extracted world missing level.dat: {}", targetDir);
                return false;
            }

            LOGGER.info("[USP] Fight world extracted successfully to {}", targetDir);
            return true;
        } catch (Exception e) {
            LOGGER.error("[USP] Failed to extract fight world {}: {}", resourcePath, e.getMessage(), e);
            return false;
        }
    }

    private static Path findExtractedWorldDir(Path savesDir, String saveName) throws IOException {
        Path direct = savesDir.resolve(saveName);
        if (Files.exists(direct.resolve("level.dat"))) return direct;
        // Look for any directory containing level.dat that was just extracted (heuristic: not target, contains "fight" or "unstable").
        try (var stream = Files.list(savesDir)) {
            for (Path p : (Iterable<Path>) stream::iterator) {
                if (!Files.isDirectory(p)) continue;
                if (p.getFileName().toString().equals(saveName)) continue;
                if (Files.exists(p.resolve("level.dat"))) {
                    String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
                    if (name.contains("law fight") || name.contains("null fight") || name.contains("unstablesmp")) {
                        return p;
                    }
                }
            }
        }
        // Fallback: any new dir with level.dat
        try (var stream = Files.list(savesDir)) {
            for (Path p : (Iterable<Path>) stream::iterator) {
                if (Files.isDirectory(p) && Files.exists(p.resolve("level.dat")) && !p.getFileName().toString().equals(saveName)) {
                    return p;
                }
            }
        }
        return null;
    }

    public static boolean ensureLawFightWorld() {
        return ensureFightWorld(FightType.LAW_FIGHT);
    }

    public static void loadFightWorld(FightType type) {
        MinecraftClient client = MinecraftClient.getInstance();
        String saveName = saveNameFor(type);
        LOGGER.info("[USP] Loading world: {}", saveName);
        client.createIntegratedServerLoader().start(saveName, () -> {
            LOGGER.warn("[USP] World load cancelled or failed for {}", saveName);
        });
    }

    public static void loadLawFightWorld() {
        loadFightWorld(FightType.LAW_FIGHT);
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
            walk.sorted(Comparator.reverseOrder())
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
