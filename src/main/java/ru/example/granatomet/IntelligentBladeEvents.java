package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class IntelligentBladeEvents {
    private IntelligentBladeEvents() {}

    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || player.level().isClientSide) return;
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof IntelligentBladeItem)) return;
        boolean offhand = false;
        String path = EntityType.getKey(event.getEntity().getType()).getPath();
        CompoundTag tag = held.getOrCreateTag();
        if (isDesertMob(path)) {
            int kills = tag.getInt("DesertGroupKills") + 1;
            tag.putInt("DesertGroupKills", kills);
            tag.putString("KillHudGroup", "desert"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) { tag.putString("EvolutionMessageGroup", "desert"); tag.putInt("EvolutionMessageTicks", 100); transform(player, held, offhand, GranatometMod.DUNE_SABRE.get()); }
        } else if (isRoyalMob(path)) {
            int kills = tag.getInt("RoyalGroupKills") + 1;
            tag.putInt("RoyalGroupKills", kills);
            tag.putString("KillHudGroup", "royal"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) { tag.putString("EvolutionMessageGroup", "royal"); tag.putInt("EvolutionMessageTicks", 100); transform(player, held, offhand, GranatometMod.SERENADE.get()); }
        } else if (isPurebloodMob(path)) {
            int kills = tag.getInt("PurebloodGroupKills") + 1;
            tag.putInt("PurebloodGroupKills", kills);
            tag.putString("KillHudGroup", "pureblood"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) { tag.putString("EvolutionMessageGroup", "pureblood"); tag.putInt("EvolutionMessageTicks", 100); transform(player, held, offhand, GranatometMod.ARTER.get()); }
        } else if (isSeaMob(path)) {
            int kills = tag.getInt("SeaGroupKills") + 1;
            tag.putInt("SeaGroupKills", kills);
            tag.putString("KillHudGroup", "sea"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) { tag.putString("EvolutionMessageGroup", "sea"); tag.putInt("EvolutionMessageTicks", 100); transform(player, held, offhand, GranatometMod.MEGAGANDON.get()); }
        } else if (isEnderMob(path)) {
            int kills=tag.getInt("EnderGroupKills")+1;
            tag.putInt("EnderGroupKills",kills);
            tag.putString("KillHudGroup","ender");tag.putInt("KillHudTicks",100);
            if(kills==100){tag.putString("EvolutionMessageGroup","ender");tag.putInt("EvolutionMessageTicks",100);transform(player,held,offhand,GranatometMod.END_DAGGER.get());}
        } else if (isZombifiedMob(path)) {
            int kills = tag.getInt("ZombifiedGroupKills") + 1;
            tag.putInt("ZombifiedGroupKills", kills);
            tag.putString("KillHudGroup", "zombified"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) { tag.putString("EvolutionMessageGroup", "zombified"); tag.putInt("EvolutionMessageTicks", 100); transform(player, held, offhand, GranatometMod.RADIANCE.get()); }
        } else if (isInfernalMob(path)) {
            int kills = tag.getInt("InfernalGroupKills") + 1;
            tag.putInt("InfernalGroupKills", kills);
            tag.putString("KillHudGroup", "infernal"); tag.putInt("KillHudTicks", 100);
            if (kills == 100) {
                tag.putString("EvolutionMessageGroup", "infernal"); tag.putInt("EvolutionMessageTicks", 100);
                transform(player, held, offhand, GranatometMod.INFERNO_BLADE.get());
            }
        }
    }


    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        ItemStack held = event.player.getMainHandItem();
        if (!held.hasTag() || held.getTag() == null || (held.getTag().getInt("KillHudTicks") <= 0 && held.getTag().getInt("EvolutionMessageTicks") <= 0)) held = event.player.getOffhandItem();
        if (!held.hasTag()) return;
        CompoundTag tag = held.getTag();
        int ticks = tag.getInt("KillHudTicks");
        int messageTicks = tag.getInt("EvolutionMessageTicks");
        if (ticks > 0) tag.putInt("KillHudTicks", ticks - 1);
        if (messageTicks > 0) tag.putInt("EvolutionMessageTicks", messageTicks - 1);
        if (ticks > 0 || messageTicks > 0) event.player.getInventory().setChanged();
    }
    private static boolean isDesertMob(String path) {
        return path.equals("cadavr") || path.equals("cadaver") || path.equals("rabbit") || path.equals("skeleton") || path.equals("creeper");
    }
    private static boolean isRoyalMob(String path) {
        return path.equals("pillager") || path.equals("vindicator") || path.equals("witch")
                || path.equals("vex") || path.equals("evoker") || path.equals("ravager");
    }
    private static boolean isPurebloodMob(String path) {
        return path.equals("villager") || path.equals("iron_golem") || path.equals("player");
    }
    private static boolean isSeaMob(String path) {
        return path.equals("mozgoeb") || path.equals("drowned") || path.equals("squidward")
                || path.equals("guardian") || path.equals("elder_guardian");
    }
    private static boolean isEnderMob(String path) {
        return path.equals("enderman")||path.equals("ender_dragon")||path.equals("endermite")||path.equals("shulker")||path.equals("phantom");
    }
    private static boolean isInfernalMob(String path) {
        return path.equals("blaze") || path.equals("ifrit") || path.equals("piglin") || path.equals("piglin_brute")
                || path.equals("hoglin") || path.equals("zoglin") || path.equals("magma_cube") || path.equals("wither_skeleton");
    }
    private static boolean isZombifiedMob(String path) {
        return path.equals("zombie") || path.equals("zombified_piglin") || path.equals("zoglin");
    }
    private static void transform(Player player, ItemStack old, boolean offhand, net.minecraft.world.item.Item result) {
        ItemStack replacement = new ItemStack(result);
        if (old.hasTag()) replacement.setTag(old.getTag().copy());
        if (!replacement.hasCustomHoverName()) {
            replacement.setHoverName(net.minecraft.network.chat.Component.translatable(result.getDescriptionId())
                    .withStyle(net.minecraft.ChatFormatting.RED));
        }
        replacement.setDamageValue(Math.min(old.getDamageValue(), Math.max(0, replacement.getMaxDamage() - 1)));
        if (offhand) player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, replacement);
        else player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, replacement);
        player.level().playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.15F);

    }
}
