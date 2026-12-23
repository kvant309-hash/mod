package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

/** Invisible, genuinely attackable living weak point so ordinary mob melee goals can hit it. */
public class SourRibbonsHitbox extends ArmorStand {
    private UUID ownerId, tentacleId;
    private float weakPointHealth = 21.0F;

    public SourRibbonsHitbox(EntityType<? extends ArmorStand> type, Level level) {
        super(type, level);
        setInvisible(true);
        setNoBasePlate(true);
        setShowArms(false);
        setNoGravity(true);
    }

    /** Register the attributes required by LivingEntity/ArmorStand during construction. */
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        AttributeSupplier.Builder attributes = Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 21.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
        event.put(GranatometMod.SOUR_RIBBONS_HITBOX.get(), attributes.build());
    }

    public void setOwner(Player p) { if (p != null) ownerId = p.getUUID(); }
    public void setTentacle(SourRibbonsEntity e) { tentacleId = e.getUUID(); }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || amount <= 0.0F || isRemoved()) return false;
        weakPointHealth -= amount;
        if (weakPointHealth <= 0.0F) {
            if (level() instanceof ServerLevel server && tentacleId != null) {
                Entity e = server.getEntity(tentacleId);
                if (e instanceof SourRibbonsEntity tentacle) tentacle.releaseWithVelocity();
            }
            Player owner = ownerId == null ? null : level().getPlayerByUUID(ownerId);
            if (owner != null) {
                ItemStack held = owner.getMainHandItem().is(GranatometMod.SOUR_RIBBONS.get()) ? owner.getMainHandItem()
                        : owner.getOffhandItem().is(GranatometMod.SOUR_RIBBONS.get()) ? owner.getOffhandItem() : ItemStack.EMPTY;
                owner.getCooldowns().addCooldown(GranatometMod.SOUR_RIBBONS.get(), SusloManager.getEffectiveCooldownTicks(200, held, owner));
            }
            discard();
        }
        return true;
    }

    @Override public boolean isPickable() { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public void tick() {
        super.tick();
        setNoGravity(true);
        if (level() instanceof ServerLevel server) {
            Entity tether = tentacleId == null ? null : server.getEntity(tentacleId);
            // The weak point exists for the entire active grab. It is cleaned up when
            // the tether is gone or no longer holds a target, not after an arbitrary
            // ten-second timer that could silently make the captured mob invulnerable.
            if (!(tether instanceof SourRibbonsEntity ribbons) || !ribbons.isHoldingTarget()) {
                discard();
            }
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putFloat("WeakPointHealth", weakPointHealth);
        t.putInt("WeakPointHealthVersion", 3);
        if (ownerId != null) t.putUUID("Owner", ownerId);
        if (tentacleId != null) t.putUUID("Tentacle", tentacleId);
    }
    @Override public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        if (t.contains("WeakPointHealth")) {
            weakPointHealth = t.getFloat("WeakPointHealth");
            // Version 1 used 8 HP; version 2 used 16 HP. Preserve damage already
            // taken when upgrading either saved format to the new 21 HP maximum.
            int healthVersion = t.getInt("WeakPointHealthVersion");
            if (healthVersion < 2) weakPointHealth *= 2.0F;
            if (healthVersion < 3) weakPointHealth += 5.0F;
            weakPointHealth = Math.min(21.0F, Math.max(0.0F, weakPointHealth));
        } else {
            weakPointHealth = 21.0F;
        }
        if (t.hasUUID("Owner")) ownerId = t.getUUID("Owner");
        if (t.hasUUID("Tentacle")) tentacleId = t.getUUID("Tentacle");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}