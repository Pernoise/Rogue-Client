package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ItemCounterModule extends IconTextHudModule {
    /** Selectable items (label -> registry id). Add entries here to offer more. */
    static final Map<String, String> ITEMS = new LinkedHashMap<>();
    static {
        ITEMS.put("End Crystal", "minecraft:end_crystal");
        ITEMS.put("Ender Pearl", "minecraft:ender_pearl");
        ITEMS.put("Golden Apple", "minecraft:golden_apple");
        ITEMS.put("Enchanted Golden Apple", "minecraft:enchanted_golden_apple");
        ITEMS.put("Arrow", "minecraft:arrow");
        ITEMS.put("Obsidian", "minecraft:obsidian");
        ITEMS.put("Respawn Anchor", "minecraft:respawn_anchor");
        ITEMS.put("Glowstone", "minecraft:glowstone");
        ITEMS.put("Cobweb", "minecraft:cobweb");
        ITEMS.put("TNT", "minecraft:tnt");
        ITEMS.put("Experience Bottle", "minecraft:experience_bottle");
        ITEMS.put("Fire Charge", "minecraft:fire_charge");
        ITEMS.put("Water Bucket", "minecraft:water_bucket");
        ITEMS.put("Cooked Beef", "minecraft:cooked_beef");
    }

    private final HudOption item = addOption(HudOption.choice("item", "Item", "End Crystal", ITEMS.keySet().toArray(new String[0])));
    private final HudOption showIcon = addOption(HudOption.bool("icon", "Show icon", true));
    private int last = -1; private String lastItem = ""; private String cached = "";

    public ItemCounterModule() {
        super("items", "Item Counter", "Counts a chosen item in your inventory.", HudCategory.PLAYER, false, 62, 224);
    }

    private String id() { return ITEMS.get(item.getChoice()); }

    @Override
    protected String text(HudContext ctx) {
        int n = ctx.itemCount(id());
        String it = item.getChoice();
        if (n != last || !it.equals(lastItem)) { last = n; lastItem = it; cached = "x" + n; }
        return cached;
    }

    @Override protected Object icon(HudContext ctx) { return showIcon.getBool() ? ctx.itemIcon(id()) : null; }
}
