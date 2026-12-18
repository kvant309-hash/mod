package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RespawnMessageEvents {
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(new ResourceLocation(GranatometMod.MOD_ID, "respawn_placeholder"));
    private RespawnMessageEvents() {}

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.displayClientMessage(Component.literal("я пьяный?"), true);
        player.level().playSound(null, player.blockPosition(), SOUND, SoundSource.PLAYERS, 0.8F, 1.0F);
    }
}
