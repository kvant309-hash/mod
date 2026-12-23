package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SerumEvents {
    private static final String ACTIVE = "granatomet_serum_active";
    private static final String WAVE = "granatomet_serum_wave";
    private static final String AMPLITUDE = "granatomet_serum_amplitude";
    private static final String OCTAVE = "granatomet_serum_octave";
    private static final String UNISON = "granatomet_serum_unison";
    private static final String LAST_ACTION = "granatomet_serum_last_action";
    private static final String MINE_PROGRESS = "granatomet_serum_mine_progress";

    private SerumEvents() {
    }

    public static void setControl(ServerPlayer player, boolean active, int wave,
                                  int amplitude, int octave, int unison) {
        player.getPersistentData().putBoolean(ACTIVE, active);
        player.getPersistentData().putInt(WAVE, wave == 1 ? 1 : 0);
        player.getPersistentData().putInt(AMPLITUDE, Math.max(1, Math.min(10, amplitude)));
        player.getPersistentData().putInt(OCTAVE, Math.max(-2, Math.min(2, octave)));
        player.getPersistentData().putInt(UNISON, Math.max(1, Math.min(3, unison)));
        if (!active) {
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide
                || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.getMainHandItem().getItem() instanceof SerumItem) 
                || !player.getPersistentData().getBoolean(ACTIVE)) {
            player.getPersistentData().putBoolean(ACTIVE, false);
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
            return;
        }

        int wave = player.getPersistentData().getInt(WAVE);
        int amplitude = Math.max(1, Math.min(10, player.getPersistentData().getInt(AMPLITUDE)));
        int octave = Math.max(-2, Math.min(2, player.getPersistentData().getInt(OCTAVE)));
        int unison = Math.max(1, Math.min(3, player.getPersistentData().getInt(UNISON)));
        ItemStackAccess stack = new ItemStackAccess(player.getMainHandItem());
        double cost = (amplitude * 5.0D + Math.max(0, octave) * 10.0D)
                * (unison == 1 ? 1.0D : unison == 2 ? 1.3D : 1.6D) / 20.0D;
        if (!SusloManager.trySpend(player, cost, stack.stack())) {
            player.getPersistentData().putBoolean(ACTIVE, false);
            return;
        }

        if (wave == 0) {
            attack(player, amplitude, octave, unison);
        } else {
            mine(player, amplitude, octave, unison);
        }
    }

    private static void attack(ServerPlayer player, int amplitude, int octave, int unison) {
        int[] intervals = {40, 30, 20, 15, 10};
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLong(LAST_ACTION);
        if (now - last < intervals[octave + 2]) {
            return;
        }
        player.getPersistentData().putLong(LAST_ACTION, now);

        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 end = start.add(direction.scale(24.0D));
        AABB search = player.getBoundingBox().expandTowards(direction.scale(24.0D)).inflate(1.5D);
        List<LivingEntity> candidates = player.level().getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive() && !target.isSpectator());
        candidates.sort(Comparator.comparingDouble(target -> distanceToRaySquared(
                target.getBoundingBox().getCenter(), start, direction)));
        Set<LivingEntity> hit = new HashSet<>();
        LivingEntity previous = null;
        int pierceCount = unison + 1;
        int jumpCount = unison;
        float damage = 2.0F + amplitude;
        for (LivingEntity target : candidates) {
            double along = target.getBoundingBox().getCenter().subtract(start).dot(direction);
            if (along < 0.0D || along > 24.0D
                    || distanceToRaySquared(target.getBoundingBox().getCenter(), start, direction) > 1.1D) {
                continue;
            }
            if (previous != null) {
                if (jumpCount <= 0 || target.distanceToSqr(previous) > 64.0D) {
                    continue;
                }
                jumpCount--;
            }
            if (hit.size() >= pierceCount) {
                break;
            }
            target.hurt(player.damageSources().magic(), damage);
            hit.add(target);
            previous = target;
        }
    }

    private static double distanceToRaySquared(Vec3 point, Vec3 origin, Vec3 direction) {
        Vec3 offset = point.subtract(origin);
        double along = Math.max(0.0D, offset.dot(direction));
        return offset.subtract(direction.scale(along)).lengthSqr();
    }

    private static void mine(ServerPlayer player, int amplitude, int octave, int unison) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().normalize().scale(8.0D));
        net.minecraft.world.level.ClipContext context = new net.minecraft.world.level.ClipContext(
                start, end, net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player);
        net.minecraft.world.phys.BlockHitResult hit = player.level().clip(context);
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
            return;
        }
        BlockPos pos = hit.getBlockPos();
        var state = player.level().getBlockState(pos);
        float hardness = state.getDestroySpeed(player.level(), pos);
        if (hardness < 0.0F || hardness > 0.5F + amplitude * 0.85F) {
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
            return;
        }
        int[] speeds = {12, 9, 6, 4, 2};
        int areaRadius = unison - 1;
        int progress = player.getPersistentData().getInt(MINE_PROGRESS) + 1;
        player.getPersistentData().putInt(MINE_PROGRESS, progress);
        if (progress < speeds[octave + 2]) {
            return;
        }
        player.getPersistentData().putInt(MINE_PROGRESS, 0);
        int horizontal = areaRadius;
        int vertical = areaRadius;
        for (int x = -horizontal; x <= horizontal; x++) {
            for (int y = -vertical; y <= vertical; y++) {
                for (int z = -horizontal; z <= horizontal; z++) {
                    BlockPos targetPos = pos.offset(x, y, z);
                    var targetState = player.level().getBlockState(targetPos);
                    float targetHardness = targetState.getDestroySpeed(player.level(), targetPos);
                    if (targetHardness >= 0.0F && targetHardness <= 0.5F + amplitude * 0.85F
                            && player.mayUseItemAt(targetPos, net.minecraft.core.Direction.UP,
                            player.getMainHandItem())) {
                        player.gameMode.destroyBlock(targetPos);
                    }
                }
            }
        }
    }

    private static final class ItemStackAccess {
        private final net.minecraft.world.item.ItemStack value;
        private ItemStackAccess(net.minecraft.world.item.ItemStack value) { this.value = value; }
        private net.minecraft.world.item.ItemStack stack() { return value; }
    }
}
