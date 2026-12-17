package ru.example.granatomet;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class AdidasJacketEvents {
    private AdidasJacketEvents() {}

    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob mob = event.getEntity();
        if (!(mob instanceof Zombie) && !(mob instanceof Skeleton)) return;
        // Similar rarity to naturally equipped iron chest armor on hostile mobs.
        if (mob.getRandom().nextFloat() < 0.085F) {
            mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(GranatometMod.ADIDAS_JACKET.get()));
            mob.setDropChance(EquipmentSlot.CHEST, 0.0F);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack worn = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!worn.is(GranatometMod.ADIDAS_JACKET.get()) && !worn.is(GranatometMod.ADIDAS_JACKET_MALACHITE.get())) return;
        if (entity.getRandom().nextFloat() >= 0.15F) return;
        event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(entity.level(),
                entity.getX(), entity.getY(), entity.getZ(), worn.copy()));
    }

    @SubscribeEvent
    public static void onPlayerTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.player.level().isClientSide) return;
        net.minecraft.world.entity.player.Player player = event.player;
        if (player.onGround()) {
            player.getPersistentData().putInt("granatomet_adidas_jumps", 0);
            player.getPersistentData().putInt("granatomet_adidas_air_ticks", 0);
            player.getPersistentData().putBoolean("granatomet_adidas_landing_cloud", false);
        } else {
            int airTicks = player.getPersistentData().getInt("granatomet_adidas_air_ticks");
            player.getPersistentData().putInt("granatomet_adidas_air_ticks", airTicks + 1);

            // Spawn a brief cloud just before the upgraded-jacket wearer reaches the ground.
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(GranatometMod.ADIDAS_JACKET_MALACHITE.get())
                    && !player.getPersistentData().getBoolean("granatomet_adidas_landing_cloud")
                    && player.getDeltaMovement().y < -0.05D) {
                double feetY = player.getBoundingBox().minY + 0.04D;
                Vec3 start = new Vec3(player.getX(), feetY, player.getZ());
                // Trigger when the ground is within one full block below the feet,
                // rather than waiting until the last few ticks of a fast fall.
                Vec3 end = start.add(0.0D, -1.05D, 0.0D);
                BlockHitResult hit = player.level().clip(new ClipContext(start, end,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (hit.getType() == HitResult.Type.BLOCK) {
                    if (hit.getLocation().distanceTo(start) <= 1.0D) {
                        if (player.level() instanceof ServerLevel serverLevel) {
                            Vec3 at = hit.getLocation().add(0.0D, 0.04D, 0.0D);
                            serverLevel.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z,
                                    12, 0.28D, 0.04D, 0.28D, 0.025D);
                        }
                        // Cushion the landing by reducing downward speed and clearing accumulated fall distance.
                        // A tiny downward velocity keeps the player descending naturally instead of hovering.
                        Vec3 motion = player.getDeltaMovement();
                        player.setDeltaMovement(motion.x, -0.08D, motion.z);
                        player.resetFallDistance();
                        player.getPersistentData().putBoolean("granatomet_adidas_landing_cloud", true);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if ((chest.is(GranatometMod.ADIDAS_JACKET.get()) || chest.is(GranatometMod.ADIDAS_JACKET_MALACHITE.get()))
                && event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }
}
