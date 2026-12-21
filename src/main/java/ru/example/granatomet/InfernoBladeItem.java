package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public class InfernoBladeItem extends SwordItem implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final int EXHAUSTION_COOLDOWN_TICKS = 6;
    private static final double FLIGHT_SPEED = 0.35D;
    private static final String FLIGHT_STARTED_TAG = "GranatometInfernoFlightStarted";

    public InfernoBladeItem(Properties properties) { super(Tiers.DIAMOND, 6, -2.4F, properties.durability(2200)); }
    @Override public Component getName(ItemStack stack) { return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.RED); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CooldownToggle.isOnCooldown(player, this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof Player player)) return;

        // The server spends Suslo; both sides apply the same view-directed velocity.
        boolean firstFlightTick = !stack.getOrCreateTag().getBoolean(FLIGHT_STARTED_TAG);
        double susloCost = firstFlightTick ? 3.0D : 1.0D;
        if (!level.isClientSide && !SusloManager.trySpend(player, susloCost, stack)) {
            player.setNoGravity(false);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(EXHAUSTION_COOLDOWN_TICKS, stack));
            player.stopUsingItem();
            return;
        }

        if (!level.isClientSide && firstFlightTick) stack.getOrCreateTag().putBoolean(FLIGHT_STARTED_TAG, true);

        // Let vanilla travel integrate this velocity and resolve swept block collisions.
        // Replacing velocity every tick removes inertia while keeping movement smooth.
        Vec3 movement = player.getLookAngle().normalize().scale(FLIGHT_SPEED);
        player.setNoGravity(true);
        player.setDeltaMovement(movement);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;

        if (!level.isClientSide) {
            AABB swept = player.getBoundingBox().inflate(0.45D);
            for (Mob target : level.getEntitiesOfClass(Mob.class, swept, Mob::isAlive)) {
                target.setSecondsOnFire(4);
            }
            if (level instanceof net.minecraft.server.level.ServerLevel server) {
                server.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.8D, player.getZ(), 12, 0.28D, 0.35D, 0.28D, 0.025D);
                server.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY() + 0.8D, player.getZ(), 2, 0.18D, 0.22D, 0.18D, 0.0D);
            }
        }
    }

    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            player.setNoGravity(false);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
            stack.getOrCreateTag().remove(FLIGHT_STARTED_TAG);
        }
    }

    @Override public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            target.setSecondsOnFire(6);
            int bx = target.blockPosition().getX(), by = target.blockPosition().getY(), bz = target.blockPosition().getZ();
            AABB pillar = new AABB(bx-1, by, bz-1, bx+1, by+4, bz+1);
            for (Mob entity : attacker.level().getEntitiesOfClass(Mob.class, pillar, Mob::isAlive)) {
                entity.setSecondsOnFire(6);
                entity.setDeltaMovement(entity.getDeltaMovement().x, Math.max(entity.getDeltaMovement().y, 0.60D), entity.getDeltaMovement().z);
                entity.hasImpulse = true;
            }
            if (attacker.level() instanceof net.minecraft.server.level.ServerLevel server) {
                for (int dx=-1; dx<=0; dx++) for (int dz=-1; dz<=0; dz++) for (int dy=0; dy<4; dy++)
                    server.sendParticles(ParticleTypes.FLAME, bx+dx+0.5D, by+dy+0.45D, bz+dz+0.5D, 6, 0.08D, 0.10D, 0.08D, 0.025D);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("ПКМ: полёт по взгляду — 7 блоков/с, расход 20 сусла/с.").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Удар: огненный столп 2×2×4, подбрасывает и поджигает мобов.").withStyle(ChatFormatting.GRAY));
    }
}