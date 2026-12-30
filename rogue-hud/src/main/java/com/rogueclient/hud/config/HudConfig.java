package com.rogueclient.hud.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.HudModule;
import com.rogueclient.hud.core.HudOption;
import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudTheme;
import com.rogueclient.hud.style.StyleKey;
import com.rogueclient.hud.style.StyleValues;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * Reads and writes the single HUD config file. Loading is deliberately forgiving:
 *  - missing settings keep their defaults, invalid ones are ignored one by one (never the whole file)
 *  - settings for modules that are not registered (e.g. removed/disabled) are preserved on save
 *  - a corrupt file is backed up and replaced by defaults instead of crashing the game
 *  - older versions are migrated, newer versions are backed up before being rewritten
 */
public final class HudConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final HudManager manager;
    /** Module sections found in the file that no registered module claimed; written back unchanged. */
    private final JsonObject unclaimedModules = new JsonObject();

    public HudConfig(Path file, HudManager manager) {
        this.file = file;
        this.manager = manager;
    }

    // ---------------------------------------------------------------- load

    /** Call AFTER all modules are registered. Never throws. */
    public void load() {
        if (!Files.exists(file)) return;
        JsonObject root;
        try {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            JsonElement parsed = JsonParser.parseString(text);
            if (!parsed.isJsonObject()) throw new IllegalStateException("root is not an object");
            root = parsed.getAsJsonObject();
        } catch (Exception e) {
            backup("corrupt");
            return; // defaults stay in place; the next save writes a clean file
        }

        int version = HudConfigMigrations.versionOf(root);
        if (version > HudConfigMigrations.CURRENT) {
            backup("v" + version); // written by a newer client: keep their data safe before we rewrite
        } else if (version < HudConfigMigrations.CURRENT) {
            backup("v" + version);
            try {
                HudConfigMigrations.migrate(root);
            } catch (RuntimeException e) {
                return; // a failed migration must never destroy the user's file: leave it and use defaults
            }
        }

        try {
            apply(root);
        } catch (RuntimeException ignored) {
            // apply() guards each setting, this is a last line of defence
        }
        manager.clearDirty();
    }

    private void apply(JsonObject root) {
        HudTheme theme = HudTheme.byId(str(root, "themeId", HudTheme.ROGUE_DARK.id));
        manager.setTheme(theme); // sets the complete global style from the theme...

        if (isBool(root.get("showCharacter"))) manager.setShowCharacter(root.get("showCharacter").getAsBoolean());
        if (isNum(root.get("menuKey"))) manager.setMenuKey(root.get("menuKey").getAsInt());

        JsonObject global = obj(root, "global");
        if (global != null) readStyle(global, manager.globalStyle()); // ...then the saved global values on top

        JsonObject modules = obj(root, "modules");
        if (modules == null) return;
        for (Map.Entry<String, JsonElement> e : modules.entrySet()) {
            HudModule m = manager.module(e.getKey());
            if (m == null || !e.getValue().isJsonObject()) {
                unclaimedModules.add(e.getKey(), e.getValue());
                continue;
            }
            readModule(e.getValue().getAsJsonObject(), m);
        }
    }

    private void readModule(JsonObject o, HudModule m) {
        if (o.has("enabled") && isBool(o.get("enabled"))) m.setEnabled(o.get("enabled").getAsBoolean());
        if (isNum(o.get("x")) && isNum(o.get("y"))) {
            m.setPosition(clampPos(o.get("x").getAsInt()), clampPos(o.get("y").getAsInt()));
        }
        JsonObject style = obj(o, "style");
        if (style != null) readStyle(style, m.overrides());
        JsonObject opts = obj(o, "options");
        if (opts != null) {
            for (HudOption opt : m.options()) {
                JsonElement v = opts.get(opt.id);
                if (v != null && v.isJsonPrimitive()) opt.set(primitive(v.getAsJsonPrimitive()));
            }
        }
    }

    private static void readStyle(JsonObject o, StyleValues target) {
        for (Map.Entry<String, JsonElement> e : o.entrySet()) {
            StyleKey k = StyleKey.fromJson(e.getKey());
            if (k == null || !e.getValue().isJsonPrimitive()) continue; // unknown key from a newer version: ignore
            target.set(k, primitive(e.getValue().getAsJsonPrimitive())); // invalid values are rejected by set()
        }
    }

    // ---------------------------------------------------------------- save

    public void save() {
        JsonObject root = new JsonObject();
        root.addProperty("configVersion", HudConfigMigrations.CURRENT);
        root.addProperty("themeId", manager.theme().id);
        root.addProperty("menuKey", manager.menuKey());
        root.addProperty("showCharacter", manager.showCharacter());
        root.add("global", writeStyle(manager.globalStyle()));

        JsonObject modules = new JsonObject();
        for (Map.Entry<String, JsonElement> e : unclaimedModules.entrySet()) modules.add(e.getKey(), e.getValue());
        for (HudModule m : manager.modules()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled());
            o.addProperty("x", m.getX());
            o.addProperty("y", m.getY());
            o.add("style", writeStyle(m.overrides()));
            JsonObject opts = new JsonObject();
            for (HudOption opt : m.options()) {
                opts.add(opt.id, opt.kind == HudOption.Kind.COLOR ? new JsonPrimitive(HudColors.toHex(opt.getColor())) : toJson(opt.get()));
            }
            o.add("options", opts);
            modules.add(m.id, o);
        }
        root.add("modules", modules);

        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            manager.clearDirty();
        } catch (IOException e) {
            // Leave the dirty flag set so the next autosave retries.
        }
    }

    private static JsonObject writeStyle(StyleValues v) {
        JsonObject o = new JsonObject();
        for (StyleKey k : v.keys()) {
            Object val = v.get(k);
            o.add(k.json, k.kind == StyleKey.Kind.COLOR ? new JsonPrimitive(HudColors.toHex((Integer) val)) : toJson(val));
        }
        return o;
    }

    // ---------------------------------------------------------------- helpers

    private void backup(String tag) {
        try {
            Path bak = file.resolveSibling(file.getFileName() + "." + tag + "-" + System.currentTimeMillis() + ".bak");
            Files.copy(file, bak, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {}
    }

    /** Negative values are valid: they anchor a module to the right/bottom edge (-4 = 4px from the edge). */
    private static int clampPos(int v) { return Math.max(-4096, Math.min(v, 16384)); }

    private static JsonObject obj(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }
    private static String str(JsonObject o, String key, String def) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : def;
    }
    private static boolean isBool(JsonElement e) { return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean(); }
    private static boolean isNum(JsonElement e) { return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber(); }

    private static Object primitive(JsonPrimitive p) {
        if (p.isBoolean()) return p.getAsBoolean();
        if (p.isNumber()) return p.getAsNumber().doubleValue();
        return p.getAsString();
    }

    private static JsonElement toJson(Object o) {
        if (o instanceof Boolean b) return new JsonPrimitive(b);
        if (o instanceof Number n) return new JsonPrimitive(n);
        return new JsonPrimitive(String.valueOf(o));
    }
}
