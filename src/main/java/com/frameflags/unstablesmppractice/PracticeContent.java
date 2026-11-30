package com.frameflags.unstablesmppractice;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Loads and caches the bundled level/kit definitions. */
public final class PracticeContent {
    private static final Gson GSON = new Gson();
    private static final Map<String, ContentData.KitDef> KITS = new LinkedHashMap<>();
    private static final Map<Integer, ContentData.LevelDef> LEVELS = new LinkedHashMap<>();
    private static final List<String> ERRORS = new ArrayList<>();

    private PracticeContent() {
    }

    public static void load() {
        ContentData.KitFile kitFile = read("/unstablesmppractice/kits.json", ContentData.KitFile.class);
        ContentData.LevelFile levelFile = read("/unstablesmppractice/levels.json", ContentData.LevelFile.class);

        ERRORS.addAll(ContentData.validate(kitFile, levelFile));

        if (kitFile != null && kitFile.kits != null) {
            for (ContentData.KitDef kit : kitFile.kits) {
                if (kit != null && kit.id != null) {
                    KITS.put(kit.id, kit);
                }
            }
        }
        if (levelFile != null && levelFile.levels != null) {
            for (ContentData.LevelDef level : levelFile.levels) {
                if (level != null) {
                    LEVELS.put(level.id, level);
                }
            }
        }
    }

    private static <T> T read(String path, Class<T> type) {
        try (InputStream stream = PracticeContent.class.getResourceAsStream(path)) {
            if (stream == null) {
                ERRORS.add("missing resource " + path);
                return null;
            }
            return GSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), type);
        } catch (IOException e) {
            ERRORS.add("unreadable resource " + path + ": " + e.getMessage());
            return null;
        }
    }

    public static Collection<ContentData.KitDef> kits() {
        return Collections.unmodifiableCollection(KITS.values());
    }

    public static Collection<ContentData.LevelDef> levels() {
        return Collections.unmodifiableCollection(LEVELS.values());
    }

    public static ContentData.KitDef kit(String id) {
        return KITS.get(id);
    }

    public static ContentData.LevelDef level(int id) {
        return LEVELS.get(id);
    }

    public static List<String> errors() {
        return Collections.unmodifiableList(ERRORS);
    }
}
