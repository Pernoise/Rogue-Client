package com.rogueclient;

import java.io.InputStream;
import java.nio.file.*;
import java.util.function.Consumer;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Copies the bundled pack at /defaultmodpack/{mcVersion}/{mods,config} into the game
 * directory before every launch. The bundled copy is the source of truth.
 */
public class DefaultModpackManager {

    private static final String RESOURCE_ROOT = "defaultmodpack";

    /** 1.21.11 mods replaced by the Rogue HUD, plus older builds of the HUD itself. */
    private static final String[] RETIRED = {
        "hudmanager-*.jar", "simple-hud-enhanced*.jar", "ukus-armor-hud-*.jar",
        "inventoryhud.fabric*.jar", "RogueClient-HUD-*.jar"
    };

    public static void installFor(String mcVersion, Path gameDir, Consumer<String> log) {
        try {
            String prefix = RESOURCE_ROOT + "/" + mcVersion + "/";
            java.net.URL root = DefaultModpackManager.class.getClassLoader().getResource(prefix);
            if (root == null) return;

            log.accept("Syncing default modpack for " + mcVersion + "...");
            removeRetired(mcVersion, gameDir, log);

            if ("jar".equals(root.getProtocol())) {
                installFromJar(prefix, gameDir, log);
            } else {
                installFromDirectory(root, gameDir, log);
            }

            log.accept("Default modpack synced.");
        } catch (Exception e) {
            log.accept("Could not sync default modpack: " + e.getMessage());
        }
    }

    private static void removeRetired(String mcVersion, Path gameDir, Consumer<String> log) throws Exception {
        Path mods = gameDir.resolve("mods");
        if (!mcVersion.equals("1.21.11") || !Files.isDirectory(mods)) return;
        for (String glob : RETIRED) {
            try (var files = Files.newDirectoryStream(mods, glob)) {
                for (Path file : files) {
                    Files.delete(file);
                    log.accept("  removed " + file.getFileName());
                }
            }
        }
    }

    private static void installFromJar(String prefix, Path gameDir, Consumer<String> log) throws Exception {
        Path jarPath = Paths.get(DefaultModpackManager.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());

        try (JarFile jar = new JarFile(jarPath.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().startsWith(prefix)) continue;

                String relative = entry.getName().substring(prefix.length());
                Path dest = resolveDest(gameDir, relative);
                if (dest == null) continue;

                Files.createDirectories(dest.getParent());
                try (InputStream in = jar.getInputStream(entry)) {
                    Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                }
                log.accept("  -> " + relative);
            }
        }
    }

    private static void installFromDirectory(java.net.URL root, Path gameDir, Consumer<String> log) throws Exception {
        Path rootPath = Paths.get(root.toURI());
        try (var walk = Files.walk(rootPath)) {
            for (Path source : (Iterable<Path>) walk::iterator) {
                if (Files.isDirectory(source)) continue;
                String relative = rootPath.relativize(source).toString().replace('\\', '/');
                Path dest = resolveDest(gameDir, relative);
                if (dest == null) continue;

                Files.createDirectories(dest.getParent());
                Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);
                log.accept("  -> " + relative);
            }
        }
    }

    /** Only "mods/" and "config/" are recognized inside a pack. */
    private static Path resolveDest(Path gameDir, String relative) {
        if (relative.startsWith("mods/") || relative.startsWith("config/")) return gameDir.resolve(relative);
        return null;
    }
}
