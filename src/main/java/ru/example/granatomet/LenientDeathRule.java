package ru.example.granatomet;

import net.minecraft.world.level.GameRules;

public final class LenientDeathRule {
    public static final GameRules.Key<GameRules.BooleanValue> LENIENT_DEATH =
            GameRules.register("lenientdeath", GameRules.Category.PLAYER, GameRules.BooleanValue.create(false));
    private LenientDeathRule() {}
    public static void register() { /* Referencing this class forces GameRules registration. */ }
}
