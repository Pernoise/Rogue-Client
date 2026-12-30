package com.rogueclient.hud.core;

import java.util.Collections;
import java.util.List;

/**
 * Read-only game state supplied by the platform layer. Modules never touch Minecraft classes directly,
 * which keeps every module plain Java (testable offline) and isolates version-specific code in {@code mc/}.
 * Everything except the first three has a harmless default so tests and new platforms stay small.
 */
public interface HudContext {
    int fps();
    long millis();
    boolean inWorld();

    /** True while the HUD menu / editor is open: modules show sample content so they can be placed. */
    default boolean preview() { return false; }
    /** Latency in ms, or -1 when unknown. */
    default int ping() { return -1; }
    default double x() { return 0; }
    default double y() { return 0; }
    default double z() { return 0; }
    default float yaw() { return 0; }
    /** Whether sprint is currently toggled on (toggle-sprint option), held, or off. */
    default SprintKeyState sprintKey() { return SprintKeyState.OFF; }
    /** Armor piece for slot 0=head, 1=chest, 2=legs, 3=feet; null when the slot is empty. */
    default ItemView armor(int slot) { return null; }
    default List<EffectView> effects() { return Collections.<EffectView>emptyList(); }
    /** Number of the given item (registry id, e.g. "minecraft:totem_of_undying") in the inventory. */
    default int itemCount(String id) { return 0; }
    /** Drawable icon handle for an item id, or null if unknown. */
    default Object itemIcon(String id) { return null; }
    /** See {@link InputKeys}. */
    default boolean keyDown(int key) { return false; }
}
