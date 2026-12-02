package com.frameflags.unstablesmppractice.primebot.tuning;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Objects;

/**
 * Serialises a {@link KitDefinition} back to the same schema the datapack
 * parser accepts.
 */
public final class KitWriter {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    private KitWriter() {}

    public static String write(KitDefinition kit) {
        Objects.requireNonNull(kit, "kit");

        JsonObject root = new JsonObject();
        root.addProperty("id", kit.id());
        root.addProperty("selected_hotbar", kit.selectedHotbar());

        JsonArray items = new JsonArray();
        for (KitEntry entry : kit.entries()) {
            JsonObject item = new JsonObject();
            item.addProperty("slot", entry.slot().token());
            item.addProperty("item", entry.itemId());
            if (entry.count() != 1) {
                item.addProperty("count", entry.count());
            }
            if (entry.hasComponents()) {
                item.add("components", entry.components());
            }
            items.add(item);
        }
        root.add("items", items);

        return GSON.toJson(root) + "\n";
    }
}
