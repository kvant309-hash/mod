package ru.example.granatomet;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class MagicDamage {
    public static final ResourceKey<DamageType> TYPE = ResourceKey.create(
            net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            new ResourceLocation(GranatometMod.MOD_ID, "magic"));
    public static final TagKey<DamageType> MAGIC_TAG = TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
            new ResourceLocation(GranatometMod.MOD_ID, "magic"));
    public static final String MARKER = "GranatometMagicDamage";
    private MagicDamage() {}

    public static DamageSource source(Level level, Entity attacker, Entity direct) {
        return new DamageSource(level.registryAccess()
                .registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(TYPE), direct, attacker);
    }

    public static boolean isMagic(DamageSource source) {
        if (source.is(TYPE) || source.is(MAGIC_TAG)) return true;
        Entity direct = source.getDirectEntity();
        Entity causing = source.getEntity();
        return direct instanceof KotletaEntity || causing instanceof KotletaEntity
                || (direct != null && direct.getPersistentData().getBoolean(MARKER))
                || (causing != null && causing.getPersistentData().getBoolean(MARKER));
    }

    public static Player getAttacker(DamageSource source) {
        if (source.getEntity() instanceof Player player) return player;
        if (source.getDirectEntity() instanceof Player player) return player;
        for (Entity candidate : new Entity[]{source.getEntity(), source.getDirectEntity()}) {
            if (candidate != null && candidate.getPersistentData().hasUUID("DuneSabreOwner")
                    && candidate.level() instanceof ServerLevel server) {
                return server.getServer().getPlayerList().getPlayer(candidate.getPersistentData().getUUID("DuneSabreOwner"));
            }
        }
        return null;
    }

    public static boolean hurt(LivingEntity target, Level level, Entity attacker, Entity direct, float amount) {
        return target.hurt(source(level, attacker, direct), amount);
    }

    public static void mark(Entity projectile) {
        if (projectile != null) projectile.getPersistentData().putBoolean(MARKER, true);
    }
}
