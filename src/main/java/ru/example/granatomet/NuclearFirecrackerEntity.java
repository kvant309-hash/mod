package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

public class NuclearFirecrackerEntity extends Entity {
    private UUID ownerId;
    private Vec3 target = Vec3.ZERO;
    private int age;
    private BlockPos lightPos = BlockPos.ZERO;
    public NuclearFirecrackerEntity(EntityType<? extends NuclearFirecrackerEntity> type, Level level) { super(type, level); }
    public void setOwner(Player player) { ownerId = player.getUUID(); }
    public Player getOwnerPlayer() { return ownerId == null ? null : level().getPlayerByUUID(ownerId); }
    public void setTarget(Vec3 point) {
        target = point;
        lightPos = BlockPos.containing(point).above();
        if (level().isEmptyBlock(lightPos))
            level().setBlock(lightPos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 5), 3);
    }
    @Override public void tick() {
        super.tick(); age++;
        if (level().isClientSide) return;
        Vec3 destination = target.add(0, 0.7D, 0);
        Vec3 delta = destination.subtract(position());
        if (level() instanceof ServerLevel markerWorld && age % 2 == 0) {
            var marker = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.01F, 0.02F), 1.3F);
            for (int n = -4; n <= 4; n++) {
                markerWorld.sendParticles(marker, target.x + n * 0.25D, target.y + 0.05D, target.z, 1, 0, 0, 0, 0);
                markerWorld.sendParticles(marker, target.x, target.y + 0.05D, target.z + n * 0.25D, 1, 0, 0, 0, 0);
            }
        }
        if (age >= 100 || delta.length() < 1.2D) detonate();
        else {
            Vec3 motion = delta.scale(1.0D / Math.max(1.0D, 101 - age));
            setDeltaMovement(motion); setPos(position().add(motion));
            if (level() instanceof ServerLevel server && age % 2 == 0)
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, getX(), getY(), getZ(), 8, 0.25D, 0.25D, 0.25D, 0.01D);
        }
    }
    private void detonate() {
        if (!(level() instanceof ServerLevel server)) return;
        Player owner = getOwnerPlayer();
        for (net.minecraft.world.entity.LivingEntity living : server.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                new net.minecraft.world.phys.AABB(target.x - (240.0D / 7.0D), target.y - (240.0D / 7.0D), target.z - (240.0D / 7.0D),
                        target.x + (240.0D / 7.0D), target.y + (240.0D / 7.0D), target.z + (240.0D / 7.0D)),
                entity -> entity.isAlive() && entity.distanceToSqr(target) <= (240.0D / 7.0D) * (240.0D / 7.0D)))
            MagicDamage.hurt(living, level(), owner, this, 200.0F);
        server.explode(this, target.x, target.y, target.z, 240.0F / 7.0F, Level.ExplosionInteraction.TNT);
        if (server.getBlockState(lightPos).is(Blocks.LIGHT)) server.setBlock(lightPos, Blocks.AIR.defaultBlockState(), 3);
        // Turn the visible surface and exposed crater walls into netherrack.
        BlockPos center = BlockPos.containing(target);
        int radius = 5;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            if (pos.distToCenterSqr(target) > radius * radius) continue;
            if (server.isEmptyBlock(pos) && !server.isEmptyBlock(pos.below()))
                server.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.NETHERRACK.defaultBlockState(), 3);
        }
        discard();
    }
    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag t) { if(ownerId!=null)t.putUUID("Owner",ownerId);t.putDouble("TX",target.x);t.putDouble("TY",target.y);t.putDouble("TZ",target.z);t.putInt("Age",age);t.putLong("LightPos",lightPos.asLong()); }
    @Override protected void readAdditionalSaveData(CompoundTag t) { if(t.hasUUID("Owner"))ownerId=t.getUUID("Owner");target=new Vec3(t.getDouble("TX"),t.getDouble("TY"),t.getDouble("TZ"));age=t.getInt("Age");lightPos=BlockPos.of(t.getLong("LightPos")); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
