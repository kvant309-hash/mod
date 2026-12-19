package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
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

    public InfernoBladeItem(Properties properties) { super(Tiers.DIAMOND, 6, -2.4F, properties.durability(2200)); }
    @Override public Component getName(ItemStack stack) { return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.RED); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (!SusloManager.trySpend(player, 1.0D, stack)) {
            player.getCooldowns().addCooldown(this, SusloManager.getApexCooldownTicks(EXHAUSTION_COOLDOWN_TICKS, stack));
            player.stopUsingItem();
            return;
        }

        Vec3 desired = player.getLookAngle().normalize().scale(FLIGHT_SPEED);
        Vec3 velocity = player.getDeltaMovement().lerp(desired, 0.28D);
        if (velocity.lengthSqr() > 1.0E-8D) velocity = velocity.normalize().scale(FLIGHT_SPEED);
        player.setNoGravity(true);
        player.setDeltaMovement(velocity);
        player.move(MoverType.SELF, velocity);
        player.hasImpulse = true;
        player.fallDistance = 0.0F;

        if (player.horizontalCollision || player.verticalCollision) {
            player.stopUsingItem();
            return;
        }
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY()+0.8D, player.getZ(), 24, 0.34D, 0.45D, 0.34D, 0.035D);
            server.sendParticles(ParticleTypes.LAVA, player.getX(), player.getY()+0.8D, player.getZ(), 3, 0.24D, 0.3D, 0.24D, 0.0D);
        }
        AABB swept = player.getBoundingBox().inflate(0.45D);
        for (Mob target : level.getEntitiesOfClass(Mob.class, swept, Mob::isAlive)) target.setSecondsOnFire(4);
    }

    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            player.setNoGravity(false);
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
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