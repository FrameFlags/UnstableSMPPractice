package com.frameflags.unstablesmppractice.primebot.tuning;

import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Reads profile and kit JSON from the server data pack and builds the next
 * immutable {@link TuningRegistry}.
 */
public final class TuningLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger("primebot");
    private static final String NAMESPACE = "primebot";

    private final SavedKitStore savedKitStore;

    private Map<String, BotProfile> goodProfiles = Map.of();
    private Map<String, KitDefinition> goodKits = Map.of();
    private Map<String, BotDefinition> goodBots = Map.of();

    public TuningLoader() {
        this(null);
    }

    public TuningLoader(SavedKitStore savedKitStore) {
        this.savedKitStore = savedKitStore;
    }

    public synchronized TuningRegistry reload(ResourceManager manager) {
        Objects.requireNonNull(manager, "manager");
        try {
            Map<String, String> profiles = readJson(manager, "profiles");
            Map<String, String> kits = readJson(manager, "kits");
            Map<String, String> bots = readJson(manager, "bots");
            Map<String, KitDefinition> savedKits = savedKitStore == null
                    ? Map.of()
                    : savedKitStore.load();
            return reloadFrom(profiles, kits, savedKits, bots);
        } catch (RuntimeException e) {
            LOGGER.error("[PrimeBot] tuning reload failed; keeping active registry", e);
            return TuningRegistry.active();
        }
    }

    public synchronized TuningRegistry reloadFrom(Map<String, String> profileJson,
                                                   Map<String, String> kitJson) {
        return reloadFrom(profileJson, kitJson, Map.of(), Map.of());
    }

    public synchronized TuningRegistry reloadFrom(Map<String, String> profileJson,
                                                   Map<String, String> kitJson,
                                                   Map<String, KitDefinition> savedKits) {
        return reloadFrom(profileJson, kitJson, savedKits, Map.of());
    }

    public synchronized TuningRegistry reloadFrom(Map<String, String> profileJson,
                                                   Map<String, String> kitJson,
                                                   Map<String, KitDefinition> savedKits,
                                                   Map<String, String> botJson) {
        Objects.requireNonNull(profileJson, "profileJson");
        Objects.requireNonNull(kitJson, "kitJson");
        Objects.requireNonNull(savedKits, "savedKits");
        Objects.requireNonNull(botJson, "botJson");

        Map<String, BotProfile> nextProfiles = new LinkedHashMap<>();
        Map<String, KitDefinition> nextKits = new LinkedHashMap<>();
        int rejected = 0;

        for (Map.Entry<String, String> entry : profileJson.entrySet()) {
            String id = entry.getKey();
            String json = entry.getValue();
            if (json == null) {
                rejected++;
                keepPreviousProfile(id, nextProfiles, "resource could not be read");
                continue;
            }
            try {
                nextProfiles.put(id, ProfileParser.parse(id, json));
            } catch (TuningValidationException | RuntimeException e) {
                rejected++;
                keepPreviousProfile(id, nextProfiles, e.getMessage());
            }
        }

        for (Map.Entry<String, String> entry : kitJson.entrySet()) {
            String id = entry.getKey();
            String json = entry.getValue();
            if (json == null) {
                rejected++;
                keepPreviousKit(id, nextKits, "resource could not be read");
                continue;
            }
            try {
                nextKits.put(id, KitParser.parse(id, json));
            } catch (TuningValidationException | RuntimeException e) {
                rejected++;
                keepPreviousKit(id, nextKits, e.getMessage());
            }
        }

        TuningRegistry base = TuningRegistry.overlay(nextProfiles, nextKits, savedKits);
        Map<String, BotDefinition> nextBots = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : botJson.entrySet()) {
            String id = entry.getKey();
            String json = entry.getValue();
            if (json == null) {
                rejected++;
                keepPreviousBot(id, nextBots, base, "resource could not be read");
                continue;
            }
            try {
                BotDefinition definition = BotDefinitionParser.parse(id, json);
                if (base.profile(definition.profileId()).isEmpty()) {
                    throw new TuningValidationException(
                            "unknown profile '" + definition.profileId() + "'");
                }
                if (base.kit(definition.kitId()).isEmpty()) {
                    throw new TuningValidationException(
                            "unknown kit '" + definition.kitId() + "'");
                }
                nextBots.put(id, definition);
            } catch (TuningValidationException | RuntimeException e) {
                rejected++;
                keepPreviousBot(id, nextBots, base, e.getMessage());
            }
        }

        goodProfiles = Map.copyOf(nextProfiles);
        goodKits = Map.copyOf(nextKits);
        goodBots = Map.copyOf(nextBots);

        TuningRegistry registry = TuningRegistry.overlay(
                nextProfiles, nextKits, savedKits, nextBots);
        LOGGER.info("[PrimeBot] tuning reload: {} profiles, {} kits, {} bots, {} rejected",
                registry.profileIds().size(), registry.kitIds().size(),
                registry.botIds().size(), rejected);
        return registry;
    }

    public synchronized boolean saveKit(KitDefinition kit) throws IOException {
        Objects.requireNonNull(kit, "kit");
        if (savedKitStore == null) {
            throw new IllegalStateException("saved kit store is not configured");
        }

        savedKitStore.save(kit);
        if (goodKits.containsKey(kit.id())) {
            LOGGER.info("[PrimeBot] saved kit '{}' is shadowed by the active datapack kit", kit.id());
            return false;
        }
        TuningRegistry.install(TuningRegistry.active().withKit(kit));
        return true;
    }

    public boolean hasSavedKit(String id) {
        return savedKitStore != null && savedKitStore.exists(id);
    }

    public Path savedKitDirectory() {
        return savedKitStore == null ? null : savedKitStore.directory();
    }

    private void keepPreviousProfile(String id, Map<String, BotProfile> next, String reason) {
        BotProfile previous = goodProfiles.get(id);
        if (previous != null) {
            next.put(id, previous);
            LOGGER.warn("[PrimeBot] profile '{}' rejected, keeping previous good: {}", id, reason);
        } else {
            LOGGER.warn("[PrimeBot] profile '{}' rejected, using built-in: {}", id, reason);
        }
    }

    private void keepPreviousKit(String id, Map<String, KitDefinition> next, String reason) {
        KitDefinition previous = goodKits.get(id);
        if (previous != null) {
            next.put(id, previous);
            LOGGER.warn("[PrimeBot] kit '{}' rejected, keeping previous good: {}", id, reason);
        } else {
            LOGGER.warn("[PrimeBot] kit '{}' rejected, using built-in: {}", id, reason);
        }
    }

    private void keepPreviousBot(String id,
                                 Map<String, BotDefinition> next,
                                 TuningRegistry base,
                                 String reason) {
        BotDefinition previous = goodBots.get(id);
        if (previous == null) {
            LOGGER.warn("[PrimeBot] bot '{}' rejected, no previous definition: {}", id, reason);
            return;
        }
        if (base.profile(previous.profileId()).isEmpty()
                || base.kit(previous.kitId()).isEmpty()) {
            LOGGER.warn("[PrimeBot] bot '{}' rejected and last good dropped, "
                    + "its profile or kit is gone: {}", id, reason);
            return;
        }
        next.put(id, previous);
        LOGGER.warn("[PrimeBot] bot '{}' rejected, keeping previous good: {}", id, reason);
    }

    private static Map<String, String> readJson(ResourceManager manager, String directory) {
        Map<String, String> out = new TreeMap<>();
        manager.findResources(directory, id -> NAMESPACE.equals(id.getNamespace())
                        && id.getPath().endsWith(".json"))
                .forEach((id, resource) -> {
                    String stem = stem(directory, id);
                    try {
                        out.put(stem, read(resource));
                    } catch (IOException e) {
                        LOGGER.warn("[PrimeBot] could not read {}: {}", id, e.getMessage());
                        out.put(stem, null);
                    }
                });
        return out;
    }

    private static String stem(String directory, Identifier id) {
        String path = id.getPath();
        int start = directory.length() + 1;
        return path.substring(start, path.length() - ".json".length());
    }

    private static String read(Resource resource) throws IOException {
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
