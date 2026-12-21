package ru.example.granatomet;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import java.util.UUID;

public class LivingFirecrackerProjectile extends Entity {
    private UUID ownerId, targetId;
    private float damage = 6.0F;
    private int fuse = 40, age;
    private boolean homing, exploded;
    public LivingFirecrackerProjectile(EntityType<? extends LivingFirecrackerProjectile> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); }
    public void setOwner(Player player) { ownerId = player.getUUID(); }
    public void setTarget(LivingEntity target) { targetId = target.getUUID(); }
    public void setDamage(float value) { damage = value; }
    public void setFuse(int value) { fuse = value; }
    public void setHoming(boolean value) { homing = value; }
    private Player owner() { return ownerId == null ? null : level().getPlayerByUUID(ownerId); }
    @Override public void tick() {
        super.tick(); age++;
        if (level().isClientSide || exploded) return;
        Vec3 velocity = getDeltaMovement();
        if (!homing && age > 10) velocity = Vec3.ZERO;
        if (homing && targetId != null && level() instanceof ServerLevel server) {
            Entity target = server.getEntity(targetId);
            if (target instanceof LivingEntity living && living.isAlive()) {
                Vec3 desired = living.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.6D);
                velocity = velocity.scale(0.94D).add(desired.scale(0.06D)).normalize().scale(0.6D);
            }
            if (target instanceof LivingEntity living && living.isAlive() && living.getBoundingBox().inflate(0.5D).contains(position())) { explode(); return; }
            if (target instanceof LivingEntity living && living.isAlive() && age % 5 == 0) {
                DustParticleOptions marker = new DustParticleOptions(new Vector3f(1.0F, 0.02F, 0.02F), 1.1F);
                double ax = living.getX(), ay = living.getY() + living.getBbHeight() + 1.55D, az = living.getZ();
                for (int step = 0; step < 4; step++)
                    server.sendParticles(marker, ax, ay - step * 0.22D, az, 1, 0, 0, 0, 0);
                server.sendParticles(marker, ax - 0.20D, ay - 0.62D, az, 1, 0, 0, 0, 0);
                server.sendParticles(marker, ax + 0.20D, ay - 0.62D, az, 1, 0, 0, 0, 0);
            }
        }
        Vec3 next = position().add(velocity);
        if (level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK) { explode(); return; }
        LivingEntity hit = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.25D),
                e -> e != owner() && e.isAlive()).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
        if (hit != null) { explode(); return; }
        setPos(next.x, next.y, next.z); setDeltaMovement(velocity);
        if (age >= fuse) explode();
        if (age > 240) discard();
    }
    private void explode() {
        if (exploded || !(level() instanceof ServerLevel server)) return;
        exploded = true;
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        CompoundTag explosion = new CompoundTag();
        explosion.putByte("Type", (byte) level().random.nextInt(5));
        int[] colors = new int[1 + level().random.nextInt(4)];
        int[] fades = new int[level().random.nextInt(3)];
        for (int i = 0; i < colors.length; i++) colors[i] = net.minecraft.world.item.DyeColor.values()[level().random.nextInt(16)].getFireworkColor();
        for (int i = 0; i < fades.length; i++) fades[i] = net.minecraft.world.item.DyeColor.values()[level().random.nextInt(16)].getFireworkColor();
        explosion.putIntArray("Colors", colors); if (fades.length > 0) explosion.putIntArray("FadeColors", fades);
        CompoundTag fireworks = new CompoundTag(); fireworks.putByte("Flight", (byte) 0);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag(); list.add(explosion); fireworks.put("Explosions", list);
        rocket.getOrCreateTag().put("Fireworks", fireworks);
        FireworkRocketEntity visual = new FireworkRocketEntity(level(), getX(), getY(), getZ(), rocket);
        visual.getPersistentData().putBoolean("LivingFirecrackerVisualOnly", true);
        server.addFreshEntity(visual);
        Player owner = owner();
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, new AABB(getX()-1.5D,getY()-1.5D,getZ()-1.5D,getX()+1.5D,getY()+1.5D,getZ()+1.5D), e -> e.isAlive() && e != owner))
            MagicDamage.hurt(target, level(), owner, this, damage);
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        discard();
    }
    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag t) { if(ownerId!=null)t.putUUID("Owner",ownerId); if(targetId!=null)t.putUUID("Target",targetId);t.putFloat("Damage",damage);t.putInt("Fuse",fuse);t.putInt("Age",age);t.putBoolean("Homing",homing); }
    @Override protected void readAdditionalSaveData(CompoundTag t) { if(t.hasUUID("Owner"))ownerId=t.getUUID("Owner");if(t.hasUUID("Target"))targetId=t.getUUID("Target");damage=t.getFloat("Damage");fuse=t.getInt("Fuse");age=t.getInt("Age");homing=t.getBoolean("Homing"); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
