package com.frameflags.unstablesmppractice;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContentTest {
    private static final Gson GSON = new Gson();

    private static <T> T read(String path, Class<T> type) {
        InputStream stream = ContentTest.class.getResourceAsStream(path);
        assertNotNull(stream, "missing resource " + path);
        return GSON.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), type);
    }

    @Test
    void bundledContentIsValid() {
        ContentData.KitFile kits = read("/unstablesmppractice/kits.json", ContentData.KitFile.class);
        ContentData.LevelFile levels = read("/unstablesmppractice/levels.json", ContentData.LevelFile.class);
        List<String> errors = ContentData.validate(kits, levels);
        assertTrue(errors.isEmpty(), () -> "content errors: " + errors);
    }

    @Test
    void hasTenLevelsAndFourKits() {
        ContentData.KitFile kits = read("/unstablesmppractice/kits.json", ContentData.KitFile.class);
        ContentData.LevelFile levels = read("/unstablesmppractice/levels.json", ContentData.LevelFile.class);
        assertEquals(4, kits.kits.size());
        assertEquals(10, levels.levels.size());
    }

    @Test
    void firstFourLevelsMatchTheBrief() {
        ContentData.LevelFile levels = read("/unstablesmppractice/levels.json", ContentData.LevelFile.class);
        assertEquals("normal", levels.levels.get(0).waves.get(0).kind);
        assertEquals(1, levels.levels.get(0).waves.get(0).count);
        assertEquals("elite", levels.levels.get(1).waves.get(0).kind);
        assertEquals(1, levels.levels.get(1).waves.get(0).count);
        assertEquals(10, levels.levels.get(2).waves.get(0).count);
        assertEquals(5, levels.levels.get(3).waves.get(0).count);
    }

    @Test
    void rejectsInvalidContent() {
        ContentData.KitFile kits = new ContentData.KitFile();
        ContentData.LevelFile levels = new ContentData.LevelFile();
        ContentData.LevelDef bad = new ContentData.LevelDef();
        bad.id = 99;
        bad.waves.add(new ContentData.WaveDef());
        bad.waves.get(0).kind = "dragon";
        bad.waves.get(0).count = 0;
        levels.levels.add(bad);
        List<String> errors = ContentData.validate(kits, levels);
        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.contains("invalid wave kind")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("id out of range")));
    }
}
