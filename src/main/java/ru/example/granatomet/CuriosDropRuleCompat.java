package ru.example.granatomet;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.event.DropRulesEvent;
import top.theillusivec4.curios.api.type.capability.ICurio;
public final class CuriosDropRuleCompat {
    private CuriosDropRuleCompat() {}
    public static void register() { MinecraftForge.EVENT_BUS.register(CuriosDropRuleCompat.class); }
    @SubscribeEvent
    public static void onCurioDropRules(DropRulesEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                && player.level().getGameRules().getBoolean(LenientDeathRule.LENIENT_DEATH)) {
            event.addOverride(stack -> true, ICurio.DropRule.ALWAYS_KEEP);
        }
    }
}
