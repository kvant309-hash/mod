package ru.example.granatomet;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;
import java.util.UUID;

public class ArterProjectile extends Entity {
    private UUID ownerId;
    private double damage = 1.0D;
    private int meatMountainLevel;
    private int suslovarLevel;
    private float curveSeed;
    private double curveAmplitude = 0.08D;
    private int age;
    public ArterProjectile(EntityType<? extends ArterProjectile> type, Level level) { super(type, level); noPhysics = true; setNoGravity(true); MagicDamage.mark(this); }
    public void setOwner(Player player) { ownerId = player.getUUID(); }
    public void setDamage(double value) { damage = value; }
    public void setMeatMountainLevel(int value) { meatMountainLevel = value; }
    public void setSuslovarLevel(int value) { suslovarLevel = value; }
    public void setCurveSeed(float value) { curveSeed = value; }
    public void setCurveAmplitude(double value) { curveAmplitude = value; }
    public boolean isArterDroplet() { return true; }
    public int meatMountainLevel() { return meatMountainLevel; }
    private Player owner() { return ownerId == null ? null : level().getPlayerByUUID(ownerId); }
    @Override public void tick() {
        super.tick(); age++;
        if (age > 100) { discard(); return; }
        Player owner = owner();
        if (!level().isClientSide) {
            LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.0D),
                    e -> e.isAlive() && e instanceof Enemy && e != owner).stream()
                    .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
            Vec3 velocity = getDeltaMovement();
            if (target != null) {
                Vec3 desired = target.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.4D);
                velocity = velocity.scale(0.78D).add(desired.scale(0.22D)).normalize().scale(0.4D);
            }
            Vec3 forward = velocity.normalize();
            Vec3 side = forward.cross(new Vec3(0, 1, 0));
            if (side.lengthSqr() < 1.0E-5D) side = forward.cross(new Vec3(1, 0, 0));
            side = side.normalize();
            double wave = Math.sin(age * 0.35D + curveSeed) * curveAmplitude;
            double previousWave = Math.sin((age - 1) * 0.35D + curveSeed) * curveAmplitude;
            Vec3 next = position().add(velocity).add(side.scale(wave - previousWave));
            BlockHitResult blockHit = level().clip(new ClipContext(position(), next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (blockHit.getType() == HitResult.Type.BLOCK) { discard(); return; }
            setDeltaMovement(velocity);
            setPos(next.x, next.y, next.z);
            for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.22D),
                    e -> e.isAlive() && e != owner && e instanceof Enemy)) {
                hit.getPersistentData().putInt("ArterMeatMountain", meatMountainLevel);
                // Clear vanilla hurt resistance so separate droplets can damage during the usual invulnerability window.
                hit.invulnerableTime = 0;
                hit.hurtTime = 0;
                boolean damaged = hit.hurt(level().damageSources().indirectMagic(this, owner), (float)damage);
                if (damaged && owner != null) {
                    SusloManager.restoreFromDamageLevel(owner, (float)damage, suslovarLevel);
                }
                discard();
                break;
            }
            if (level() instanceof ServerLevel server) {
                DustParticleOptions red = new DustParticleOptions(new Vector3f(1.0F, 0.015F, 0.025F), 1.15F);
                server.sendParticles(red, getX(), getY(), getZ(), 4, 0.035D, 0.035D, 0.035D, 0.005D);
                for (int i=1;i<=3;i++) server.sendParticles(red, getX()-velocity.x*i*0.35D, getY()-velocity.y*i*0.35D, getZ()-velocity.z*i*0.35D, 1, 0,0,0,0);
            }
        }
    }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) { if(tag.hasUUID("Owner")) ownerId=tag.getUUID("Owner"); damage=tag.getDouble("Damage"); meatMountainLevel=tag.getInt("MeatMountain"); suslovarLevel=tag.getInt("Suslovar"); curveSeed=tag.getFloat("CurveSeed"); curveAmplitude=tag.getDouble("CurveAmplitude"); age=tag.getInt("Age"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { if(ownerId!=null)tag.putUUID("Owner",ownerId); tag.putDouble("Damage",damage); tag.putInt("MeatMountain",meatMountainLevel); tag.putInt("Suslovar",suslovarLevel); tag.putFloat("CurveSeed",curveSeed); tag.putDouble("CurveAmplitude",curveAmplitude); tag.putInt("Age",age); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
