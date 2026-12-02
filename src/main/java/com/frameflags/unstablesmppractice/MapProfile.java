package com.frameflags.unstablesmppractice;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Per-fight-type map/profile metadata. Allows real map coordinates and kit defaults without hardcoding. */
public record MapProfile(
        FightType fightType,
        String saveName,
        String templateResource,
        String downloadUrl,
        int playerSpawnX, int playerSpawnY, int playerSpawnZ,
        int botSpawnX, int botSpawnY, int botSpawnZ,
        boolean useWorldSpawnFallback,
        String defaultKitId,
        String botKitId,
        List<String> allowedKitIds
) {
    private static final Gson GSON = new Gson();
    private static final Map<FightType, MapProfile> PROFILES = new EnumMap<>(FightType.class);
    private static final List<String> ERRORS = new ArrayList<>();

    public static void load() {
        PROFILES.clear();
        ERRORS.clear();
        for (FightType type : FightType.values()) {
            PROFILES.put(type, defaultFor(type));
        }
        String path = "/unstablesmppractice/map_profiles.json";
        try (InputStream in = MapProfile.class.getResourceAsStream(path)) {
            if (in == null) return;
            JsonObject root = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
            JsonArray arr = root != null && root.has("profiles") && root.get("profiles").isJsonArray()
                    ? root.getAsJsonArray("profiles") : null;
            if (arr == null) return;
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                String typeId = getString(o, "fight_type");
                FightType type = parseFightType(typeId);
                if (type == null) {
                    ERRORS.add("map_profiles: unknown fight_type " + typeId);
                    continue;
                }
                MapProfile base = PROFILES.get(type);
                PROFILES.put(type, merge(base, o));
            }
        } catch (Exception e) {
            ERRORS.add("map_profiles: failed to load " + path + ": " + e.getMessage());
        }
    }

    public static MapProfile forType(FightType type) {
        if (PROFILES.isEmpty()) load();
        return PROFILES.getOrDefault(type, defaultFor(type == null ? FightType.LAW_FIGHT : type));
    }

    public static List<String> errors() {
        return ERRORS;
    }

    private static FightType parseFightType(String raw) {
        if (raw == null) return null;
        String norm = raw.trim().toUpperCase();
        for (FightType t : FightType.values()) {
            if (t.name().equals(norm)) return t;
        }
        // Accept legacy names.
        if ("LAW_FIGHT".equals(norm) || "LAW".equals(norm)) return FightType.LAW_FIGHT;
        if ("NULL_FIGHT".equals(norm) || "NULL".equals(norm)) return FightType.LAW_FIGHT; // legacy alias
        return null;
    }

    private static MapProfile merge(MapProfile base, JsonObject o) {
        String saveName = getString(o, "save_name", base.saveName());
        String template = getString(o, "template_resource", base.templateResource());
        String download = getString(o, "download_url", base.downloadUrl());
        boolean fallback = getBool(o, "use_world_spawn_fallback", base.useWorldSpawnFallback());
        int psx = getInt(o, "player_spawn_x", base.playerSpawnX());
        int psy = getInt(o, "player_spawn_y", base.playerSpawnY());
        int psz = getInt(o, "player_spawn_z", base.playerSpawnZ());
        int bsx = getInt(o, "bot_spawn_x", base.botSpawnX());
        int bsy = getInt(o, "bot_spawn_y", base.botSpawnY());
        int bsz = getInt(o, "bot_spawn_z", base.botSpawnZ());
        String defaultKit = getString(o, "default_kit", base.defaultKitId());
        String botKit = getString(o, "bot_kit", base.botKitId());
        List<String> allowed = base.allowedKitIds();
        if (o.has("allowed_kits") && o.get("allowed_kits").isJsonArray()) {
            allowed = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("allowed_kits")) {
                if (e.isJsonPrimitive()) allowed.add(e.getAsString());
            }
        }
        return new MapProfile(base.fightType(), saveName, template, download, psx, psy, psz, bsx, bsy, bsz, fallback, defaultKit, botKit, allowed);
    }

    private static MapProfile defaultFor(FightType type) {
        return switch (type) {
            case LAW_FIGHT -> new MapProfile(type, WorldTemplateManager.LAW_FIGHT_SAVE_NAME,
                    "/assets/unstablesmppractice/worlds/law_fight.zip",
                    "https://www.mediafire.com/file/cbjbm2lg7ljw0l8/Law_Practice_map.zip/file",
                    0, 80, -8, 0, 80, 8, true,
                    "smp", "nethpot", List.of("smp", "nethpot", "diamondpot", "crystal"));
            case UHC_FIGHT -> new MapProfile(type, "UnstableSMP_UHCFight",
                    "/assets/unstablesmppractice/worlds/uhc_fight.zip",
                    "",
                    0, 100, -8, 0, 100, 8, true,
                    "uhc", "uhc", List.of("uhc", "diamondpot", "duelist"));
            case MACE_FIGHT -> new MapProfile(type, "UnstableSMP_MaceFight",
                    "/assets/unstablesmppractice/worlds/mace_fight.zip",
                    "",
                    0, 120, -8, 0, 120, 8, true,
                    "mace", "mace", List.of("mace", "elytra_mace", "smp"));
            case ELYTRA_MACE_FIGHT -> new MapProfile(type, "UnstableSMP_ElytraMaceFight",
                    "/assets/unstablesmppractice/worlds/elytra_mace_fight.zip",
                    "",
                    0, 160, -8, 0, 160, 8, true,
                    "elytra_mace", "elytra_mace", List.of("elytra_mace", "mace"));
        };
    }

    private static String getString(JsonObject o, String key) { return getString(o, key, null); }
    private static String getString(JsonObject o, String key, String def) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : def;
    }
    private static int getInt(JsonObject o, String key, int def) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsInt() : def;
    }
    private static boolean getBool(JsonObject o, String key, boolean def) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsBoolean() : def;
    }
}
