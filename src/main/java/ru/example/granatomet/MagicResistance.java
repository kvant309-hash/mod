package ru.example.granatomet;

import net.minecraft.world.entity.Mob;

/**
 * Mod-owned magic resistance, independent of vanilla potion resistance.
 * Stored on each mob so later effects/upgrades can change it persistently.
 */
public final class MagicResistance {
    private static final String KEY = "GranatometMagicResistance";
    public static final double DEFAULT = 0.20D;

    private MagicResistance() {}

    public static void ensure(Mob mob) {
        if (!mob.getPersistentData().contains(KEY)) mob.getPersistentData().putDouble(KEY, DEFAULT);
    }

    public static double get(Mob mob) {
        ensure(mob);
        return clamp(mob.getPersistentData().getDouble(KEY));
    }

    public static void set(Mob mob, double value) {
        mob.getPersistentData().putDouble(KEY, clamp(value));
    }

    public static void add(Mob mob, double amount) {
        set(mob, get(mob) + amount);
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
