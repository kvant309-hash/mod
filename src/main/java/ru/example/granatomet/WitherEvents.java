package ru.example.granatomet;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public class WitherEvents {
    private static final String STAFF_SKULL = "GranatometWitherStaffSkull";
    private static final String STAFF_OWNER = "GranatometWitherStaffOwner";
    private static final String STAFF_EXPIRES = "GranatometWitherStaffExpires";

    @SubscribeEvent
    public static void onWitherDeath(LivingDeathEvent event) {
        var entity = event.getEntity();
        if (entity.getType() == EntityType.SNIFFER
                && entity.getPersistentData().getLong("GranatometDagonKillUntil") >= entity.level().getGameTime()
                && !entity.level().isClientSide) {
            entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(),
                    new ItemStack(GranatometMod.SNIFFER_SOUL.get())));
        }
        if (entity.getType() == EntityType.WITHER
                && entity.getPersistentData().getLong("GranatometDagonKillUntil") >= entity.level().getGameTime()) {
            entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), new ItemStack(GranatometMod.WITHER_RIB.get())));
        }
        if (entity.getType() == EntityType.WARDEN
                && entity.getPersistentData().getLong("GranatometDagonKillUntil") >= entity.level().getGameTime()
                && !entity.level().isClientSide) {
            entity.level().addFreshEntity(new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), new ItemStack(GranatometMod.WARDEN_SOUL.get())));
        }

        // Only a death caused by the Wither effect from a marked staff skull creates Guzlik.
        if (!event.getSource().getMsgId().equals("wither")
                || !entity.getPersistentData().hasUUID(STAFF_OWNER)
                || entity.getPersistentData().getLong(STAFF_EXPIRES) < entity.level().getGameTime()
                || entity.level().isClientSide) return;

        UUID ownerId = entity.getPersistentData().getUUID(STAFF_OWNER);
        WitherSkeleton guzlik = EntityType.WITHER_SKELETON.create(entity.level());
        if (guzlik == null) return;
        guzlik.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), 0.0F);
        guzlik.setCustomName(Component.literal("гузлик"));
        guzlik.setCustomNameVisible(true);
        guzlik.setPersistenceRequired();
        // Remove vanilla target-acquisition goals so Guzlik never turns on his owner.
        guzlik.targetSelector.removeAllGoals(goal -> true);
        guzlik.targetSelector.addGoal(1, new GuzlikTargetGoal(guzlik, ownerId));
        guzlik.goalSelector.addGoal(2, new MeleeAttackGoal(guzlik, 1.15D, true));
        guzlik.getPersistentData().putUUID(STAFF_OWNER, ownerId);
        entity.level().addFreshEntity(guzlik);
    }

    @SubscribeEvent
    public static void onSkullHit(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof WitherSkull skull)
                || !skull.getPersistentData().getBoolean(STAFF_SKULL)
                || skull.getOwner() == null || skull.level().isClientSide) return;

        var pos = event.getRayTraceResult().getLocation();
        var box = new net.minecraft.world.phys.AABB(pos, pos).inflate(1.5);
        UUID ownerId = skull.getOwner().getUUID();
        for (var target : skull.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box,
                e -> e != skull.getOwner() && e.isAlive())) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
            target.getPersistentData().putUUID(STAFF_OWNER, ownerId);
            target.getPersistentData().putLong(STAFF_EXPIRES, target.level().getGameTime() + 200L);
        }
    }
}
