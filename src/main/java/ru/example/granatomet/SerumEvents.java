package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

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
    private static final String MINE_TARGET = "granatomet_serum_mine_target";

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
        double cost = SerumItem.getSusloCostPerSecond(player.getMainHandItem()) / 20.0D;
        if (!SusloManager.trySpend(player, cost, player.getMainHandItem())) {
            player.getPersistentData().putBoolean(ACTIVE, false);
            return;
        }

        if (wave == 0) {
            attack(player, amplitude, unison);
        } else {
            mine(player, amplitude, octave, unison);
        }
    }

    private static void attack(ServerPlayer player, int amplitude, int unison) {
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLong(LAST_ACTION);
        int interval = SusloManager.getEffectiveCooldownTicks(
                SerumItem.getBaseAttackIntervalTicks(player.getMainHandItem()),
                player.getMainHandItem(), player);
        if (now - last < interval) return;
        player.getPersistentData().putLong(LAST_ACTION, now);

        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle().normalize();
        AABB search = player.getBoundingBox().expandTowards(direction.scale(24.0D)).inflate(1.5D);
        List<LivingEntity> candidates = player.level().getEntitiesOfClass(LivingEntity.class, search,
                target -> target != player && target.isAlive() && !target.isSpectator());
        candidates.sort(Comparator.comparingDouble(target -> distanceToRaySquared(
                target.getBoundingBox().getCenter(), start, direction)));
        Set<LivingEntity> hit = new HashSet<>();
        int[] pierceByUnison = {1, 2, 4};
        int pierceCount = pierceByUnison[unison - 1];
        float damage = (float)(3.0D + (amplitude - 1) * (10.0D / 9.0D));

        for (LivingEntity target : candidates) {
            double along = target.getBoundingBox().getCenter().subtract(start).dot(direction);
            if (along < 0.0D || along > 24.0D
                    || distanceToRaySquared(target.getBoundingBox().getCenter(), start, direction) > 1.1D) {
                continue;
            }
            if (hit.size() >= pierceCount) break;
            MagicDamage.hurt(target, player.level(), player, player, damage);
            hit.add(target);
        }

        LivingEntity previous = candidates.stream().filter(hit::contains).reduce((first, second) -> second).orElse(null);
        for (int jump = 0; jump < unison && previous != null; jump++) {
            LivingEntity chainOrigin = previous;
            AABB chainArea = chainOrigin.getBoundingBox().inflate(8.0D);
            LivingEntity next = player.level().getEntitiesOfClass(LivingEntity.class, chainArea,
                            target -> target != player && target.isAlive() && !target.isSpectator()
                                    && !hit.contains(target))
                    .stream()
                    .min(Comparator.comparingDouble(chainOrigin::distanceToSqr))
                    .orElse(null);
            if (next == null) break;
            MagicDamage.hurt(next, player.level(), player, player, damage);
            hit.add(next);
            previous = next;
        }
    }

    private static void destroyWithHarvestTool(ServerPlayer player, BlockPos pos) {
        BlockState state = player.level().getBlockState(pos);
        ItemStack harvestTool;
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            harvestTool = new ItemStack(Items.NETHERITE_PICKAXE);
        } else if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            harvestTool = new ItemStack(Items.NETHERITE_AXE);
        } else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            harvestTool = new ItemStack(Items.NETHERITE_SHOVEL);
        } else if (state.is(BlockTags.MINEABLE_WITH_HOE)) {
            harvestTool = new ItemStack(Items.NETHERITE_HOE);
        } else {
            harvestTool = ItemStack.EMPTY;
        }

        if (player.getAbilities().instabuild) {
            Block.dropResources(state, player.level(), pos, player.level().getBlockEntity(pos),
                    player, harvestTool);
            player.level().destroyBlock(pos, false, player);
            return;
        }

        ItemStack serum = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, harvestTool);
        try {
            player.gameMode.destroyBlock(pos);
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, serum);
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
            player.getPersistentData().putLong(MINE_TARGET, 0L);
            return;
        }
        BlockPos pos = hit.getBlockPos();
        long targetKey = pos.asLong();
        if (player.getPersistentData().getLong(MINE_TARGET) != targetKey) {
            player.getPersistentData().putLong(MINE_TARGET, targetKey);
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
        }
        var state = player.level().getBlockState(pos);
        float hardness = state.getDestroySpeed(player.level(), pos);
        float miningCapability = 0.5F + (amplitude - 1) * 5.5F;
        if (hardness < 0.0F || hardness > miningCapability) {
            player.getPersistentData().putInt(MINE_PROGRESS, 0);
            return;
        }
        double[] toolSpeeds = {4.0D, 6.5D, 9.0D, 11.5D, 14.0D};
        int requiredTicks = Math.max(1,
                (int)Math.ceil(hardness * 1.5D / toolSpeeds[octave + 2] * 20.0D));
        int areaRadius = unison - 1;
        int progress = player.getPersistentData().getInt(MINE_PROGRESS) + 1;
        player.getPersistentData().putInt(MINE_PROGRESS, progress);
        if (progress < requiredTicks) {
            return;
        }
        player.getPersistentData().putInt(MINE_PROGRESS, 0);
        net.minecraft.core.Direction.Axis faceAxis = hit.getDirection().getAxis();
        for (int first = -areaRadius; first <= areaRadius; first++) {
            for (int second = -areaRadius; second <= areaRadius; second++) {
                BlockPos targetPos = switch (faceAxis) {
                    case X -> pos.offset(0, first, second);
                    case Y -> pos.offset(first, 0, second);
                    case Z -> pos.offset(first, second, 0);
                };
                var targetState = player.level().getBlockState(targetPos);
                float targetHardness = targetState.getDestroySpeed(player.level(), targetPos);
                if (targetHardness >= 0.0F && targetHardness <= miningCapability) {
                    destroyWithHarvestTool(player, targetPos);
                }
            }
        }
    }

}
