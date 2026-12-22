package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class DagonItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final int THREAD_COUNT = 6;
    private final int tier;

    public DagonItem(Properties properties, int tier) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }

    public static int getLevel(ItemStack stack) {
        if (stack.is(GranatometMod.DAGON.get())) return 1;
        if (stack.is(GranatometMod.DAGON_II.get())) return 2;
        if (stack.is(GranatometMod.DAGON_III.get())) return 3;
        if (stack.is(GranatometMod.DAGON_IV.get())) return 4;
        if (stack.is(GranatometMod.DAGON_V.get())) return 5;
        return 1;
    }

    private int cooldownTicks(ItemStack stack) {
        return SusloManager.getApexCooldownTicks((20 - 2 * tier) * 20, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Огранитель душ").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.granatomet.dagon.level", tier, 5).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.granatomet.dagon.damage", tier * 25, 125).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.granatomet.dagon.cooldown", cooldownTicks(stack) / 20.0).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        double susloCost = SusloManager.getEffectiveCost(80.0D + 20.0D * tier, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход сусла: %.1f", susloCost))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        if (tier < 5) {
            String template = tier < 3 ? "Незеритовый шаблон улучшения" : "Малафитовый шаблон улучшения";
            tooltip.add(Component.literal("Для улучшения: " + template + " + Ядро Дагона").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CooldownToggle.isOnCooldown(player, this)) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide && level instanceof ServerLevel server) {
            double susloCost = 80.0D + 20.0D * tier;
            if (!SusloManager.trySpend(player, susloCost, stack)) return InteractionResultHolder.fail(stack);

            Vec3 start = player.getEyePosition();
            Vec3 direction = player.getLookAngle().normalize();
            Vec3 maxEnd = start.add(direction.scale(15.0D));
            BlockHitResult blockHit = level.clip(new ClipContext(start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 end = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : maxEnd;
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.65F);

            double distance = start.distanceTo(end);
            int steps = Math.max(1, (int) Math.ceil(distance * 10.0D));
            Vec3 side = direction.cross(new Vec3(0.0D, 1.0D, 0.0D));
            if (side.lengthSqr() < 1.0E-5D) side = direction.cross(new Vec3(1.0D, 0.0D, 0.0D));
            side = side.normalize();
            Vec3 vertical = side.cross(direction).normalize();

            List<List<Vec3>> threadPoints = new ArrayList<>(THREAD_COUNT);
            double animationPhase = player.tickCount * 0.32D;
            DustParticleOptions hotCore = new DustParticleOptions(new Vector3f(1.0F, 0.19F, 0.015F), 1.22F);
            DustParticleOptions orangeGlow = new DustParticleOptions(new Vector3f(1.0F, 0.48F, 0.035F), 1.02F);
            DustParticleOptions goldenCore = new DustParticleOptions(new Vector3f(1.0F, 0.82F, 0.20F), 0.68F);

            for (int strand = 0; strand < THREAD_COUNT; strand++) {
                List<Vec3> points = new ArrayList<>(steps + 1);
                double strandPhase = Math.PI * 2.0D * strand / THREAD_COUNT;
                for (int i = 0; i <= steps; i++) {
                    double t = i / (double) steps;
                    double envelope = Math.sin(Math.PI * t);
                    double slowChaos = Math.sin(t * 11.7D + animationPhase * 0.43D + strandPhase * 1.7D);
                    double fastChaos = Math.sin(t * 29.0D - animationPhase * 0.71D + strandPhase * 2.3D);
                    double amplitude = (0.13D + 0.24D * (0.5D + 0.5D * slowChaos)
                            + 0.12D * (0.5D + 0.5D * fastChaos)) * envelope;
                    double twist = t * (Math.PI * 5.2D + strand * 0.31D)
                            + strandPhase
                            + Math.sin(t * 8.3D + animationPhase * 0.55D + strandPhase) * 0.92D
                            + Math.sin(t * 21.0D - animationPhase * 0.38D + strandPhase * 1.9D) * 0.31D;
                    double sideOffset = Math.cos(twist) * amplitude;
                    double verticalOffset = Math.sin(twist) * amplitude * 0.82D;
                    Vec3 base = start.add(end.subtract(start).scale(t));
                    Vec3 point = base.add(side.scale(sideOffset)).add(vertical.scale(verticalOffset));
                    points.add(point);

                    if (i > 0) {
                        server.sendParticles(hotCore, point.x, point.y, point.z, 1 + tier / 2, 0.012D, 0.012D, 0.012D, 0.0D);
                        server.sendParticles(orangeGlow, point.x, point.y, point.z, 1, 0.025D, 0.025D, 0.025D, 0.0D);
                        if ((i + strand) % 3 == 0) {
                            server.sendParticles(goldenCore, point.x, point.y, point.z, 1, 0.008D, 0.008D, 0.008D, 0.0D);
                        }
                    }
                }
                threadPoints.add(points);
            }

            AABB corridor = new AABB(start, end).inflate(1.25D);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, corridor,
                    entity -> entity.isAlive() && entity != player && start.distanceTo(entity.position()) <= distance + 1.0D)) {
                AABB targetBox = target.getBoundingBox().inflate(0.22D);
                boolean touched = false;
                for (List<Vec3> points : threadPoints) {
                    for (int i = 1; i < points.size(); i++) {
                        if (targetBox.clip(points.get(i - 1), points.get(i)).isPresent()) {
                            touched = true;
                            break;
                        }
                    }
                    if (touched) break;
                }
                if (touched) {
                    target.getPersistentData().putLong("GranatometDagonKillUntil", level.getGameTime());
                    MagicDamage.hurt(target, level, player, player, tier * 25.0F);
                    target.setSecondsOnFire(5);
                }
            }

            int lightLevel = 4 + (int) Math.round((tier - 1) * 11.0 / 4.0);
            for (double d = 1.0D; d < distance - 0.5D; d += 2.0D) {
                BlockPos pos = BlockPos.containing(start.add(direction.scale(d)));
                if (level.isEmptyBlock(pos)) {
                    level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel), 3);
                    DagonLightHandler.add(server, pos, 8);
                }
            }
            if (blockHit.getType() == HitResult.Type.BLOCK) {
                BlockPos firePos = blockHit.getBlockPos().relative(blockHit.getDirection());
                if (level.isEmptyBlock(firePos) && Blocks.FIRE.defaultBlockState().canSurvive(level, firePos)) {
                    level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                }
            }
            CooldownToggle.addCooldown(player, this, cooldownTicks(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 18;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }
}
