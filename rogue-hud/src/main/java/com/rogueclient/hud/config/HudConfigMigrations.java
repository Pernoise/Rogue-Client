package com.rogueclient.hud.config;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.function.Consumer;

/**
 * Version migrations. {@code STEPS.get(i)} upgrades a config from version i+1 to i+2 in place.
 * To change the on-disk format: append a step here (it must only touch what changed - never delete
 * unrelated user data) and bump {@link #CURRENT}. Version 1 is the baseline, so there are no steps yet.
 */
final class HudConfigMigrations {
    private HudConfigMigrations() {}

    static final int CURRENT = 1;

    private static final List<Consumer<JsonObject>> STEPS = List.of(
            // (v1 -> v2) example:  root -> { rename a key, add a default, ... }
    );

    /** Upgrades {@code root} to {@link #CURRENT}. Newer-than-known files are returned untouched. */
    static void migrate(JsonObject root) {
        int v = root.has("configVersion") && root.get("configVersion").isJsonPrimitive()
                ? root.get("configVersion").getAsInt() : 1;
        while (v < CURRENT) {
            STEPS.get(v - 1).accept(root);
            v++;
            root.addProperty("configVersion", v);
        }
    }

    static int versionOf(JsonObject root) {
        try {
            return root.has("configVersion") ? root.get("configVersion").getAsInt() : 1;
        } catch (RuntimeException e) {
            return 1;
        }
    }
}
