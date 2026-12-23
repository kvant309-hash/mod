package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DagonBeamEntity extends Entity {
    public static final int THREAD_COUNT = 16;

    private static final EntityDataAccessor<Float> END_X =
            SynchedEntityData.defineId(DagonBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Y =
            SynchedEntityData.defineId(DagonBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z =
            SynchedEntityData.defineId(DagonBeamEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TIER =
            SynchedEntityData.defineId(DagonBeamEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> PHASE =
            SynchedEntityData.defineId(DagonBeamEntity.class, EntityDataSerializers.FLOAT);

    public DagonBeamEntity(EntityType<? extends DagonBeamEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public void configure(Vec3 start, Vec3 end, int tier, float phase) {
        setPos(start.x, start.y, start.z);
        Vec3 offset = end.subtract(start);
        entityData.set(END_X, (float) offset.x);
        entityData.set(END_Y, (float) offset.y);
        entityData.set(END_Z, (float) offset.z);
        entityData.set(TIER, tier);
        entityData.set(PHASE, phase);
    }

    public Vec3 getEndOffset() {
        return new Vec3(entityData.get(END_X), entityData.get(END_Y), entityData.get(END_Z));
    }

    public int getTier() {
        return entityData.get(TIER);
    }

    public float getPhase() {
        return entityData.get(PHASE);
    }

    public static Vec3 getThreadPoint(Vec3 axis, Vec3 side, Vec3 vertical,
                                      int strand, float phase, double progress) {
        double strandPhase = Math.PI * 2.0D * strand / THREAD_COUNT;
        double envelope = Math.sin(Math.PI * progress);
        double slowWave = Math.sin(progress * Math.PI * 2.0D * 1.45D
                - phase * 0.82D + strandPhase * 0.78D);
        double crossingWave = Math.sin(progress * Math.PI * 2.0D * 2.35D
                + phase * 0.57D - strandPhase * 1.16D);
        double fineWave = Math.sin(progress * Math.PI * 2.0D * 4.1D
                - phase * 0.31D + strandPhase * 0.42D);
        double sideOffset = envelope * (0.30D * slowWave + 0.105D * crossingWave);
        double verticalOffset = envelope * (0.22D * Math.cos(progress * Math.PI * 2.0D * 1.22D
                - phase * 0.64D + strandPhase * 0.91D) + 0.075D * fineWave);
        return axis.scale(progress)
                .add(side.scale(sideOffset))
                .add(vertical.scale(verticalOffset));
    }

    @Override
    public void tick() {
        super.tick();
        int lifetime = level().isClientSide && Boolean.getBoolean("granatomet.visualTest") ? 80 : 10;
        if (tickCount >= lifetime) {
            discard();
        }
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(END_X, 0.0F);
        entityData.define(END_Y, 0.0F);
        entityData.define(END_Z, 0.0F);
        entityData.define(TIER, 1);
        entityData.define(PHASE, 0.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(END_X, tag.getFloat("EndX"));
        entityData.set(END_Y, tag.getFloat("EndY"));
        entityData.set(END_Z, tag.getFloat("EndZ"));
        entityData.set(TIER, tag.getInt("Tier"));
        entityData.set(PHASE, tag.getFloat("Phase"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("EndX", entityData.get(END_X));
        tag.putFloat("EndY", entityData.get(END_Y));
        tag.putFloat("EndZ", entityData.get(END_Z));
        tag.putInt("Tier", entityData.get(TIER));
        tag.putFloat("Phase", entityData.get(PHASE));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
