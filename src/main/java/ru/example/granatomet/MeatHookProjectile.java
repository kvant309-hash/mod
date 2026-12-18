package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Optional;
import java.util.UUID;

public class MeatHookProjectile extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(MeatHookProjectile.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Optional<UUID>> VICTIM = SynchedEntityData.defineId(MeatHookProjectile.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> RETURNING = SynchedEntityData.defineId(MeatHookProjectile.class, EntityDataSerializers.BOOLEAN);
    private Vec3 origin = Vec3.ZERO;
    private Vec3 outboundDirection = Vec3.ZERO;
    private net.minecraft.world.item.ItemStack originalStack = ItemStack.EMPTY;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private int launchSlot = -1;
    private int flightTicks;

    public MeatHookProjectile(EntityType<? extends MeatHookProjectile> type, Level level) { super(type, level); noPhysics = true; MagicDamage.mark(this); }

    @Override protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
        entityData.define(VICTIM, Optional.empty());
        entityData.define(RETURNING, false);
    }

    public void setOwner(Player player) { entityData.set(OWNER, Optional.of(player.getUUID())); }
    public boolean isOwnedBy(Player player) { return entityData.get(OWNER).filter(player.getUUID()::equals).isPresent(); }
    public Player getOwnerPlayer() { return entityData.get(OWNER).map(level()::getPlayerByUUID).orElse(null); }
    public void setVictim(LivingEntity victim) { entityData.set(VICTIM, Optional.of(victim.getUUID())); }
    private LivingEntity getVictim() {
        UUID id = entityData.get(VICTIM).orElse(null);
        if (id == null) return null;
        Entity found = level() instanceof ServerLevel server ? server.getEntity(id) : null;
        return found instanceof LivingEntity living ? living : null;
    }
    public void setOrigin(Vec3 value) { origin = value; }
    public Vec3 getOrigin() { return origin; }
    public void setOutboundDirection(Vec3 value) {
        outboundDirection = value.normalize();
        // Lock the projectile model's orientation to the thrower's view direction at launch.
        float yaw = (float)(Math.atan2(outboundDirection.x, outboundDirection.z) * (180.0D / Math.PI));
        float pitch = (float)(Math.atan2(outboundDirection.y,
                Math.sqrt(outboundDirection.x * outboundDirection.x + outboundDirection.z * outboundDirection.z))
                * (180.0D / Math.PI));
        setYRot(yaw);
        setXRot(-pitch);
        yRotO = yaw;
        xRotO = -pitch;
    }
    public void setOriginalStack(net.minecraft.world.item.ItemStack value) { originalStack = value.copy(); }
    public void setHand(InteractionHand value) { hand = value; }
    public void setLaunchSlot(int value) { launchSlot = value; }
    public InteractionHand getLaunchHand() { return hand; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) return;
        Player owner = getOwnerPlayer();
        if (owner == null || !owner.isAlive()) { discard(); return; }
        flightTicks++;
        if (!entityData.get(RETURNING)) {
            Vec3 next = position().add(outboundDirection);
            BlockHitResult block = level().clip(new net.minecraft.world.level.ClipContext(position(), next,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (block.getType() == HitResult.Type.BLOCK) {
                setPos(block.getLocation().x, block.getLocation().y, block.getLocation().z);
                entityData.set(RETURNING, true);
            } else {
                LivingEntity target = findHit(position(), next, owner);
                setPos(next.x, next.y, next.z);
                if (target != null) {
                    target.hurt(level().damageSources().thrown(this, owner), 4.0F);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
                    setVictim(target);
                    entityData.set(RETURNING, true);
                } else if (flightTicks >= 20) {
                    entityData.set(RETURNING, true);
                }
            }
        } else {
            Vec3 delta = origin.subtract(position());
            double distance = delta.length();
            if (distance <= 1.0D) {
                setPos(origin.x, origin.y, origin.z);
                LivingEntity victim = getVictim();
                if (victim != null && victim.isAlive()) victim.setPos(origin.x, origin.y, origin.z);
                restoreHook(owner);
                discard();
                return;
            }
            Vec3 step = delta.normalize().scale(Math.min(1.0D, distance));
            setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
            LivingEntity victim = getVictim();
            if (victim != null && victim.isAlive()) {
                Vec3 pullPos = position().add(0.0D, -0.15D, 0.0D);
                victim.teleportTo(pullPos.x, pullPos.y, pullPos.z);
                victim.setDeltaMovement(Vec3.ZERO);
                victim.hurtMarked = true;
            }
        }
        if (flightTicks > 100) { restoreHook(owner); discard(); }
    }

    private LivingEntity findHit(Vec3 from, Vec3 to, Player owner) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.60D),
                entity -> entity != owner && entity.isAlive() && entity.getBoundingBox().inflate(0.20D).clip(from, to).isPresent())
                .stream().min((a, b) -> Double.compare(a.distanceToSqr(from), b.distanceToSqr(from))).orElse(null);
    }

    private void restoreHook(Player owner) {
        if (level().isClientSide || originalStack.isEmpty()) return;
        if(owner.containerMenu!=null&&owner.containerMenu.getCarried().is(GranatometMod.HOOK_CHAIN.get())) owner.containerMenu.setCarried(ItemStack.EMPTY);
        for(int i=0;i<owner.getInventory().items.size();i++) if(owner.getInventory().items.get(i).is(GranatometMod.HOOK_CHAIN.get())) owner.getInventory().items.set(i,ItemStack.EMPTY);
        for(int i=0;i<owner.getInventory().offhand.size();i++) if(owner.getInventory().offhand.get(i).is(GranatometMod.HOOK_CHAIN.get())) owner.getInventory().offhand.set(i,ItemStack.EMPTY);
        ItemStack displaced;
        if(hand==InteractionHand.OFF_HAND){
            displaced=owner.getOffhandItem();
            owner.setItemInHand(InteractionHand.OFF_HAND,originalStack.copy());
        }else if(launchSlot>=0&&launchSlot<owner.getInventory().items.size()){
            displaced=owner.getInventory().items.get(launchSlot);
            owner.getInventory().items.set(launchSlot,originalStack.copy());
        }else{
            displaced=ItemStack.EMPTY;
            if(!owner.getInventory().add(originalStack.copy())) owner.drop(originalStack.copy(),false);
        }
        if(!displaced.isEmpty()&&!displaced.is(GranatometMod.HOOK_CHAIN.get())){
            if(!owner.getInventory().add(displaced.copy())) owner.drop(displaced.copy(),false);
        }
        originalStack=ItemStack.EMPTY;
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("OriginX", origin.x); tag.putDouble("OriginY", origin.y); tag.putDouble("OriginZ", origin.z);
        tag.putDouble("DirX", outboundDirection.x); tag.putDouble("DirY", outboundDirection.y); tag.putDouble("DirZ", outboundDirection.z);
        tag.putInt("FlightTicks", flightTicks); tag.putBoolean("HandOff", hand == InteractionHand.OFF_HAND); tag.putInt("LaunchSlot", launchSlot);
        if (!originalStack.isEmpty()) tag.put("OriginalStack", originalStack.save(new CompoundTag()));
        entityData.get(OWNER).ifPresent(id -> tag.putUUID("Owner", id));
        entityData.get(VICTIM).ifPresent(id -> tag.putUUID("Victim", id));
        tag.putBoolean("Returning", entityData.get(RETURNING));
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        origin = new Vec3(tag.getDouble("OriginX"), tag.getDouble("OriginY"), tag.getDouble("OriginZ"));
        outboundDirection = new Vec3(tag.getDouble("DirX"), tag.getDouble("DirY"), tag.getDouble("DirZ"));
        flightTicks = tag.getInt("FlightTicks"); hand = tag.getBoolean("HandOff") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND; launchSlot = tag.contains("LaunchSlot") ? tag.getInt("LaunchSlot") : -1;
        if (tag.contains("OriginalStack")) originalStack = net.minecraft.world.item.ItemStack.of(tag.getCompound("OriginalStack"));
        if (tag.hasUUID("Owner")) entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        if (tag.hasUUID("Victim")) entityData.set(VICTIM, Optional.of(tag.getUUID("Victim")));
        entityData.set(RETURNING, tag.getBoolean("Returning"));
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
