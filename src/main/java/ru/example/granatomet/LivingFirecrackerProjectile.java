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
    private float damage = 10.0F;
    private int fuse = 40, age;
    private boolean homing, exploded;

    public LivingFirecrackerProjectile(EntityType<? extends LivingFirecrackerProjectile> type, Level level) {
        super(type, level);
        noPhysics = false;
        setNoGravity(false);
    }
    public void setOwner(Player player) { ownerId = player.getUUID(); }
    public void setTarget(LivingEntity target) { targetId = target.getUUID(); }
    public void setDamage(float value) { damage = value; }
    public void setFuse(int value) { fuse = value; }
    public void setHoming(boolean value) { homing = value; }
    private Player owner() { return ownerId == null ? null : level().getPlayerByUUID(ownerId); }

    @Override public void tick() {
        super.tick();
        age++;
        if (level().isClientSide || exploded) return;
        Vec3 velocity = getDeltaMovement();
        if (homing) {
            Player shooter = owner();
            if (shooter != null && (shooter.getMainHandItem().is(GranatometMod.LIVING_FIRECRACKERS.get())
                    || shooter.getOffhandItem().is(GranatometMod.LIVING_FIRECRACKERS.get()))) {
                LivingEntity currentLookTarget = LivingFirecrackersItem.findLookTarget(shooter, 80.0D);
                if (currentLookTarget != null) targetId = currentLookTarget.getUUID();
            }
            Entity target = targetId == null ? null : ((ServerLevel) level()).getEntity(targetId);
            if (target instanceof LivingEntity living && living.isAlive()) {
                Vec3 desired = living.getBoundingBox().getCenter().subtract(position()).normalize().scale(0.6D);
                velocity = velocity.scale(0.94D).add(desired.scale(0.06D)).normalize().scale(0.6D);
                if (living.getBoundingBox().inflate(0.5D).intersects(getBoundingBox().inflate(0.15D))) {
                    explode();
                    return;
                }
                if (age % 5 == 0) {
                    DustParticleOptions marker = new DustParticleOptions(new Vector3f(1.0F, 0.02F, 0.02F), 1.1F);
                    double ax = living.getX(), ay = living.getY() + living.getBbHeight() + 1.55D, az = living.getZ();
                    for (int step = 0; step < 4; step++)
                        ((ServerLevel) level()).sendParticles(marker, ax, ay - step * 0.22D, az, 1, 0, 0, 0, 0);
                    ((ServerLevel) level()).sendParticles(marker, ax - 0.20D, ay - 0.62D, az, 1, 0, 0, 0, 0);
                    ((ServerLevel) level()).sendParticles(marker, ax + 0.20D, ay - 0.62D, az, 1, 0, 0, 0, 0);
                }
            }
            Vec3 next = position().add(velocity);
            Vec3 collisionVelocity = velocity;
            AABB swept = getBoundingBox().expandTowards(collisionVelocity).inflate(0.25D);
            LivingEntity collision = level().getEntitiesOfClass(LivingEntity.class, swept,
                    e -> e != owner() && e.isAlive() && e.getBoundingBox().intersects(getBoundingBox().move(collisionVelocity)))
                    .stream().findFirst().orElse(null);
            if (collision != null) {
                explode();
                return;
            }
            if (level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.BLOCK) {
                explode();
                return;
            }
            setPos(next.x, next.y, next.z);
            setDeltaMovement(velocity);
        } else {
            // A real thrown object: gravity, collision response and surface friction (including ice).
            if (age > 10) velocity = new Vec3(velocity.x, velocity.y, velocity.z);
            if (!onGround()) velocity = velocity.add(0.0D, -0.035D, 0.0D);
            move(MoverType.SELF, velocity);
            if (horizontalCollision) velocity = new Vec3(0.0D, velocity.y, 0.0D);
            if (verticalCollision) velocity = new Vec3(velocity.x, 0.0D, velocity.z);
            if (onGround()) {
                net.minecraft.world.level.block.state.BlockState floor = level().getBlockState(blockPosition().below());
                double friction = floor.is(net.minecraft.world.level.block.Blocks.ICE)
                        || floor.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)
                        || floor.is(net.minecraft.world.level.block.Blocks.BLUE_ICE)
                        || floor.is(net.minecraft.world.level.block.Blocks.FROSTED_ICE) ? 0.985D : 0.60D;
                velocity = new Vec3(velocity.x * friction, velocity.y, velocity.z * friction);
            } else {
                velocity = new Vec3(velocity.x * 0.995D, velocity.y, velocity.z * 0.995D);
            }
            setDeltaMovement(velocity);
        }
        if (age >= fuse) explode();
        if (age > 240) discard();
    }

    private void explode() {
        if (exploded || !(level() instanceof ServerLevel server)) return;
        exploded = true;
        // Render a randomized firework-style burst directly; no firework rocket entity is spawned.
        int pattern = level().random.nextInt(5);
        int count = 48;
        for (int i = 0; i < count; i++) {
            double angle = level().random.nextDouble() * Math.PI * 2.0D;
            double vertical = level().random.nextDouble() * 2.0D - 1.0D;
            double horizontal = Math.sqrt(Math.max(0.0D, 1.0D - vertical * vertical));
            double shape = pattern == 0 ? 1.0D : pattern == 1 ? (i % 2 == 0 ? 1.0D : 0.45D)
                    : pattern == 2 ? Math.abs(Math.sin(angle * 3.0D)) + 0.25D
                    : pattern == 3 ? 0.7D + level().random.nextDouble() * 0.6D : 0.35D + level().random.nextDouble();
            double dx = Math.cos(angle) * horizontal * shape;
            double dy = vertical * shape;
            double dz = Math.sin(angle) * horizontal * shape;
            var dye = net.minecraft.world.item.DyeColor.values()[level().random.nextInt(16)];
            DustParticleOptions color = new DustParticleOptions(new Vector3f(
                    ((dye.getFireworkColor() >> 16) & 255) / 255.0F,
                    ((dye.getFireworkColor() >> 8) & 255) / 255.0F,
                    (dye.getFireworkColor() & 255) / 255.0F), 1.25F);
            server.sendParticles(color, getX(), getY(), getZ(), 1, dx, dy, dz, 0.18D);
        }
        server.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        Player owner = owner();
        if (homing) {
            // Creeper-strength blast; vanilla entity damage is suppressed so all damage remains magical.
            getPersistentData().putBoolean("LivingFirecrackerCreeperBlast", true);
            server.explode(this, getX(), getY(), getZ(), 3.0F, Level.ExplosionInteraction.MOB);
        }
        double radius = homing ? 3.0D : 1.5D;
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class,
                new AABB(getX()-radius,getY()-radius,getZ()-radius,getX()+radius,getY()+radius,getZ()+radius),
                e -> e.isAlive() && e != owner && e.distanceToSqr(position()) <= radius * radius))
            MagicDamage.hurt(target, level(), owner, this, damage);
        discard();
    }

    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {
        if(ownerId!=null)t.putUUID("Owner",ownerId);
        if(targetId!=null)t.putUUID("Target",targetId);
        t.putFloat("Damage",damage);t.putInt("Fuse",fuse);t.putInt("Age",age);t.putBoolean("Homing",homing);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if(t.hasUUID("Owner"))ownerId=t.getUUID("Owner");
        if(t.hasUUID("Target"))targetId=t.getUUID("Target");
        damage=t.getFloat("Damage");fuse=t.getInt("Fuse");age=t.getInt("Age");homing=t.getBoolean("Homing");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
