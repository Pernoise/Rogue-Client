package com.rogueclient.hud.mc;

import com.rogueclient.hud.core.EffectView;
import com.rogueclient.hud.core.HudContext;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.InputKeys;
import com.rogueclient.hud.core.ItemView;
import com.rogueclient.hud.core.PlayerState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Game data for the HUD. Anything that changes at most once per tick (armor, effects, ping, inventory counts)
 * is sampled in {@link #refresh()} from the client tick and cached, so rendering a frame only reads fields.
 * This is, together with McCanvas, the version-specific layer (written against 1.21.11 / Yarn).
 */
public final class McContext implements HudContext {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int COUNT_REFRESH_TICKS = 10;

    private final MinecraftClient mc = MinecraftClient.getInstance();
    private final ItemView[] armor = new ItemView[4];
    private List<EffectView> effects = List.of();
    private int ping = -1;
    private long tick;
    private final Map<String, int[]> counts = new HashMap<>();   // id -> {count, tick sampled}
    private final Map<String, ItemStack> icons = new HashMap<>();

    @Override public int fps() { return mc.getCurrentFps(); } // already computed by the game; no extra work
    @Override public long millis() { return System.currentTimeMillis(); }
    @Override public boolean inWorld() { return mc.world != null && mc.player != null; }
    @Override public boolean preview() { return HudManager.get().isPreview(); }

    /** Samples per-tick data. Called from END_CLIENT_TICK. */
    void refresh() {
        tick++;
        PlayerEntity p = mc.player;
        if (p == null) { effects = List.of(); ping = -1; for (int i = 0; i < 4; i++) armor[i] = null; return; }

        for (int i = 0; i < 4; i++) {
            ItemStack st = p.getEquippedStack(ARMOR[i]);
            armor[i] = st.isEmpty() ? null : new ItemView(st, st.getDamage(), st.getMaxDamage(), st.isDamageable());
        }

        if (p.getStatusEffects().isEmpty()) {
            if (!effects.isEmpty()) effects = List.of();
        } else {
            List<EffectView> list = new ArrayList<>();
            for (StatusEffectInstance e : p.getStatusEffects()) {
                StatusEffect type = e.getEffectType().value();
                list.add(new EffectView(type.getName().getString(), e.getAmplifier(), e.getDuration(), e.isInfinite(), type.getColor()));
            }
            effects = list;
        }

        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        PlayerListEntry entry = nh == null ? null : nh.getPlayerListEntry(p.getUuid());
        ping = entry == null ? -1 : entry.getLatency();
    }

    @Override public int ping() { return ping; }
    @Override public double x() { return mc.player == null ? 0 : mc.player.getX(); }
    @Override public double y() { return mc.player == null ? 0 : mc.player.getY(); }
    @Override public double z() { return mc.player == null ? 0 : mc.player.getZ(); }
    @Override public float yaw() { return mc.player == null ? 0 : mc.player.getYaw(); }

    @Override
    public PlayerState playerState() {
        PlayerEntity p = mc.player;
        if (p == null) return PlayerState.STANDING;
        if (p.getAbilities().flying) return PlayerState.FLYING;
        if (p.isSneaking()) return PlayerState.SNEAKING;
        if (p.isSprinting()) return PlayerState.SPRINTING;
        Vec3d v = p.getVelocity();
        return v.x * v.x + v.z * v.z > 1.0E-4 ? PlayerState.WALKING : PlayerState.STANDING;
    }

    @Override public ItemView armor(int slot) { return slot >= 0 && slot < 4 ? armor[slot] : null; }
    @Override public List<EffectView> effects() { return effects; }

    @Override
    public int itemCount(String id) {
        int[] c = counts.get(id);
        if (c == null) { c = new int[]{0, (int) tick - COUNT_REFRESH_TICKS}; counts.put(id, c); } // forces an immediate first count
        if (tick - c[1] >= COUNT_REFRESH_TICKS) { // recount at most every half second
            c[1] = (int) tick;
            c[0] = count(id);
        }
        return c[0];
    }

    private int count(String id) {
        PlayerEntity p = mc.player;
        Identifier ident = Identifier.tryParse(id);
        if (p == null || ident == null) return 0;
        Item item = Registries.ITEM.get(ident);
        PlayerInventory inv = p.getInventory();
        int n = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) n += st.getCount();
        }
        return n;
    }

    @Override
    public Object itemIcon(String id) {
        ItemStack st = icons.get(id);
        if (st == null) {
            Identifier ident = Identifier.tryParse(id);
            if (ident == null) return null;
            st = new ItemStack(Registries.ITEM.get(ident));
            icons.put(id, st);
        }
        return st.isEmpty() ? null : st;
    }

    @Override
    public boolean keyDown(int key) {
        if (mc.currentScreen != null || mc.player == null) return false;
        return switch (key) {
            case InputKeys.FORWARD -> mc.options.forwardKey.isPressed();
            case InputKeys.LEFT -> mc.options.leftKey.isPressed();
            case InputKeys.BACK -> mc.options.backKey.isPressed();
            case InputKeys.RIGHT -> mc.options.rightKey.isPressed();
            case InputKeys.JUMP -> mc.options.jumpKey.isPressed();
            case InputKeys.LMB -> HudManager.get().input().lmb;
            case InputKeys.RMB -> HudManager.get().input().rmb;
            default -> false;
        };
    }
}
