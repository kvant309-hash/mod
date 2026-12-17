package ru.example.granatomet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SerenadeEvents {
    private static final String PARRY_UNTIL = "SerenadeParryUntil";
    private static final String PARRY_HIT = "SerenadeParryHit";
    private static final String COOLDOWN_SET = "SerenadeParryCooldownSet";
    private static final String COUNTER_TARGET = "SerenadeCounterTarget";
    private static final String COUNTER_LEFT = "SerenadeCounterLeft";
    private static final String COUNTER_NEXT = "SerenadeCounterNext";
    private static final String STUN_UNTIL = "SerenadeStunUntil";
    private static final String STUN_NO_AI = "SerenadeStunNoAi";
    private static final String DASH_UNTIL = "SerenadeDashInvulnerableUntil";
    private static final String DASH_COOLDOWN_UNTIL = "SerenadeDashCooldownUntil";
    private SerenadeEvents() {}

    @SubscribeEvent public static void onHurt(LivingHurtEvent event) {
        // Serenade dash grants brief server-authoritative invulnerability.
        if (event.getEntity() instanceof Player dashPlayer && !dashPlayer.level().isClientSide
                && dashPlayer.getPersistentData().getLong(DASH_UNTIL) > dashPlayer.level().getGameTime()) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getEntity() instanceof Player swordUser
                && swordUser.getMainHandItem().getItem() instanceof SerenadeItem) {
            float normalDamage = Math.max(0.0F, 10.0F - swordUser.getArmorValue() * 0.2F);
            boolean dashHit = event.getEntity().getPersistentData().getBoolean("SerenadeDashHit");
            event.setAmount(dashHit ? normalDamage * 1.5F : normalDamage);
        }
        // Slash visual for every successful Serenade hit: normal attacks, dash strikes,
        // and the three counterattacks all use the player's attack damage source.
        if (event.getEntity().level() instanceof ServerLevel hitLevel
                && event.getSource().getEntity() instanceof Player attacker
                && attacker.getMainHandItem().getItem() instanceof SerenadeItem
                && event.getAmount() > 0.0F) {
            LivingEntity victim = event.getEntity();
            double x = victim.getX();
            double y = victim.getY() + victim.getBbHeight() * 0.55D;
            double z = victim.getZ();
            hitLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK,
                    x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            // A pair of slightly offset sweeps makes the slash more visible on fast hits.
            hitLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SWEEP_ATTACK,
                    x + 0.18D, y + 0.12D, z + 0.08D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        if (!(player.getMainHandItem().getItem() instanceof SerenadeItem) && !(player.getOffhandItem().getItem() instanceof SerenadeItem)) return;
        long now = player.level().getGameTime();
        if (player.getPersistentData().getLong(PARRY_UNTIL) <= now || player.getPersistentData().getLong(PARRY_UNTIL) == 0L) return;
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity target) || !target.isAlive()) return;
        event.setCanceled(true);
        var data = player.getPersistentData();
        data.putBoolean(PARRY_HIT, true);
        data.putLong(PARRY_UNTIL, now);
        data.putBoolean(COOLDOWN_SET, true);
        net.minecraft.world.item.ItemStack parryStack = player.getMainHandItem().getItem() instanceof SerenadeItem
                ? player.getMainHandItem() : player.getOffhandItem();
        CooldownToggle.addCooldown(player, GranatometMod.SERENADE.get(), SusloManager.getApexCooldownTicks(4, parryStack));
        data.putUUID(COUNTER_TARGET, target.getUUID());
        data.putInt(COUNTER_LEFT, 3);
        data.putLong(COUNTER_NEXT, now);
        var targetData = target.getPersistentData();
        if (!targetData.contains(STUN_UNTIL) && target instanceof Mob mob)
            targetData.putBoolean(STUN_NO_AI, mob.isNoAi());
        targetData.putLong(STUN_UNTIL, now + 20L);
        if (target instanceof Mob mob) mob.setNoAi(true);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
    }

    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        long now = player.level().getGameTime();
        var data = player.getPersistentData();
        if (player.getMainHandItem().getItem() instanceof SerenadeItem || player.getOffhandItem().getItem() instanceof SerenadeItem) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 3, 1, true, false, true));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.JUMP, 3, 0, true, false, true));
        }
        if (player.onGround()) data.putBoolean("SerenadeDashUsed", false);
        if (data.getLong(PARRY_UNTIL) > 0L && now >= data.getLong(PARRY_UNTIL) && !data.getBoolean(COOLDOWN_SET)) {
            ItemStackHolder holder = findSerenade(player);
            net.minecraft.world.item.ItemStack cooldownStack = holder.stack != null ? holder.stack : new net.minecraft.world.item.ItemStack(GranatometMod.SERENADE.get());
            int base = data.getBoolean(PARRY_HIT) ? 4 : 40;
            CooldownToggle.addCooldown(player, GranatometMod.SERENADE.get(), SusloManager.getApexCooldownTicks(base, cooldownStack));
            data.putBoolean(COOLDOWN_SET, true);
            data.putLong(PARRY_UNTIL, 0L);
        }
        if (data.getInt(COUNTER_LEFT) > 0 && now >= data.getLong(COUNTER_NEXT)) {
            if (player.level() instanceof ServerLevel level && data.hasUUID(COUNTER_TARGET)) {
                Entity entity = level.getEntity(data.getUUID(COUNTER_TARGET));
                if (entity instanceof LivingEntity target && target.isAlive()) {
                    target.invulnerableTime = 0;
                    target.hurt(player.damageSources().playerAttack(player), 5.0F);
                }
            }
            int left = data.getInt(COUNTER_LEFT) - 1;
            data.putInt(COUNTER_LEFT, left);
            data.putLong(COUNTER_NEXT, now + 2L);
        }
    }

    @SubscribeEvent public static void livingTick(net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        long until = entity.getPersistentData().getLong(STUN_UNTIL);
        if (until <= 0L) return;
        if (entity.level().getGameTime() < until) {
            entity.setDeltaMovement(Vec3.ZERO);
            entity.hurtMarked = true;
        } else {
            if (entity instanceof Mob mob) mob.setNoAi(entity.getPersistentData().getBoolean(STUN_NO_AI));
            entity.getPersistentData().remove(STUN_UNTIL);
            entity.getPersistentData().remove(STUN_NO_AI);
        }
    }

    private static ItemStackHolder findSerenade(Player player) {
        if (player.getMainHandItem().getItem() instanceof SerenadeItem) return new ItemStackHolder(player.getMainHandItem());
        if (player.getOffhandItem().getItem() instanceof SerenadeItem) return new ItemStackHolder(player.getOffhandItem());
        return new ItemStackHolder(null);
    }
    private record ItemStackHolder(net.minecraft.world.item.ItemStack stack) {}

    public static void dash(ServerPlayer player) {
        if (player.onGround() || player.getPersistentData().getBoolean("SerenadeDashUsed")
                || player.level().getGameTime() < player.getPersistentData().getLong(DASH_COOLDOWN_UNTIL)
                || !(player.getMainHandItem().getItem() instanceof SerenadeItem)) return;
        if (player.getXRot() < 30.0F) return;
        if (player.getFoodData().getFoodLevel() <= 0) return;
        player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - 1);
        player.getPersistentData().putBoolean("SerenadeDashUsed", true);
        player.getPersistentData().putLong(DASH_COOLDOWN_UNTIL, player.level().getGameTime() + 5L);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        AABB scan = player.getBoundingBox().expandTowards(look.scale(1.9D)).inflate(0.8D);
        LivingEntity hit = player.level().getEntitiesOfClass(LivingEntity.class, scan,
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e.getBoundingBox().getCenter().subtract(start).normalize().dot(look) > 0.78D)
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        Vec3 dashMotion;
        // Protect the player for the full short dash window, including collision frames.
        player.getPersistentData().putLong(DASH_UNTIL, player.level().getGameTime() + 6L);
        if (hit == null) {
            dashMotion = look.scale(1.45D);
        } else {
            // Stop horizontal travel immediately on a confirmed hit and launch
            // upward to roughly two blocks.
            dashMotion = new Vec3(0.0D, 0.62D, 0.0D);
        }
        player.setDeltaMovement(dashMotion);
        player.hasImpulse = true;
        player.hurtMarked = true;
        player.fallDistance = 0.0F;
        // Explicitly synchronize the velocity to the owning client.
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
        if (hit != null) {
            hit.invulnerableTime = 0;
            // Mark this synchronous hurt call so the normal Serenade damage formula
            // is multiplied by 1.5 for the dash strike only.
            hit.getPersistentData().putBoolean("SerenadeDashHit", true);
            try {
                hit.hurt(player.damageSources().playerAttack(player), 7.5F);
            } finally {
                hit.getPersistentData().remove("SerenadeDashHit");
            }
            // Re-send after collision handling so the client cannot continue the dash drift.
            player.setDeltaMovement(0.0D, 0.62D, 0.0D);
            player.hasImpulse = true;
            player.hurtMarked = true;
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(player));
            player.getPersistentData().putBoolean("SerenadeDashUsed", false);
            SusloNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                    new SusloNetwork.SerenadeDashReadyPacket());
        }
    }
}
