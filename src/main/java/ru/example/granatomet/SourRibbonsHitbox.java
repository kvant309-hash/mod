package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import java.util.UUID;

/** Invisible, genuinely attackable living weak point so ordinary mob melee goals can hit it. */
public class SourRibbonsHitbox extends ArmorStand {
    private UUID ownerId, tentacleId;
    private float weakPointHealth = 8.0F;

    public SourRibbonsHitbox(EntityType<? extends ArmorStand> type, Level level) {
        super(type, level);
        setInvisible(true);
        setSmall(true);
        setNoBasePlate(true);
        setShowArms(false);
        setNoGravity(true);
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
        if (tickCount > 200 || (tentacleId != null && level() instanceof ServerLevel s && s.getEntity(tentacleId) == null)) discard();
    }
    @Override protected void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putFloat("WeakPointHealth", weakPointHealth);
        if (ownerId != null) t.putUUID("Owner", ownerId);
        if (tentacleId != null) t.putUUID("Tentacle", tentacleId);
    }
    @Override protected void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        weakPointHealth = t.getFloat("WeakPointHealth");
        if (t.hasUUID("Owner")) ownerId = t.getUUID("Owner");
        if (t.hasUUID("Tentacle")) tentacleId = t.getUUID("Tentacle");
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}