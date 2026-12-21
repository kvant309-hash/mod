package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import java.util.List;

public class LivingFirecrackersItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final String MODE = "LivingFirecrackersMode";
    public LivingFirecrackersItem(Properties properties) { super(properties.stacksTo(1)); }
    public static int mode(ItemStack stack) { return Math.floorMod(stack.getOrCreateTag().getInt(MODE), 3); }
    private static String cooldownKey(int mode) { return "LivingFirecrackersCooldown" + mode; }
    public static boolean isModeOnCooldown(Player player, int mode) {
        return !CooldownToggle.disabled(player)
                && player.level().getGameTime() < player.getPersistentData().getLong(cooldownKey(mode));
    }
    private static void startModeCooldown(Player player, ItemStack stack, int mode) {
        if (CooldownToggle.disabled(player)) return;
        int base = mode == 2 ? 2400 : 20;
        int ticks = SusloManager.getEffectiveCooldownTicks(base, stack, player);
        player.getPersistentData().putLong(cooldownKey(mode), player.level().getGameTime() + ticks);
    }
    public static void clearCooldowns(Player player) {
        for (int i = 0; i < 3; i++) player.getPersistentData().putLong(cooldownKey(i), 0L);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                int next = (mode(stack) + 1) % 3;
                stack.getOrCreateTag().putInt(MODE, next);
                SusloNetwork.sendFirecrackerModeToast((ServerPlayer) player, next);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (mode(stack) == 2) {
            player.startUsingItem(hand);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!level.isClientSide) {
            int currentMode = mode(stack);\n            if (isModeOnCooldown(player, currentMode)) return InteractionResultHolder.fail(stack);
            if (mode(stack) == 0) {
                if (!SusloManager.trySpend(player, 15.0D, stack)) return InteractionResultHolder.fail(stack);
                LivingFirecrackerProjectile rocket = new LivingFirecrackerProjectile(GranatometMod.LIVING_FIRECRACKER.get(), level);
                rocket.setOwner(player); rocket.setDamage(10.0F); rocket.setFuse(40); rocket.setHoming(false);
                rocket.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                rocket.setDeltaMovement(player.getLookAngle().normalize().scale(0.15D));
                level.addFreshEntity(rocket);
                startModeCooldown(player, stack, 0);
            } else {
                if (!SusloManager.trySpend(player, SusloManager.getMax(player) * 0.25D, stack)) return InteractionResultHolder.fail(stack);
                LivingEntity target = findLookTarget(player, 80.0D);
                LivingFirecrackerProjectile rocket = new LivingFirecrackerProjectile(GranatometMod.LIVING_FIRECRACKER.get(), level);
                rocket.setOwner(player); rocket.setDamage(23.0F); rocket.setFuse(200); rocket.setHoming(true);
                if (target != null) rocket.setTarget(target);
                rocket.setPos(player.getX(), player.getEyeY() - 0.1D, player.getZ());
                rocket.setDeltaMovement(player.getLookAngle().normalize().scale(0.6D));
                level.addFreshEntity(rocket);
                startModeCooldown(player, stack, 1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    public static LivingEntity findLookTarget(Player player, double range) {
        Vec3 start = player.getEyePosition(), end = start.add(player.getLookAngle().scale(range));
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(3.0D),
                e -> e != player && e.isAlive() && e.getBoundingBox().inflate(0.3D).clip(start, end).isPresent())
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(start))).orElse(null);
    }
    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }
    @Override public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || mode(stack) != 2) return;
        if (isModeOnCooldown(player, 2)) return;
        double max = SusloManager.getMax(player);
        if (!SusloManager.trySpend(player, max, stack)) return;
        Vec3 start = player.getEyePosition(), end = start.add(player.getLookAngle().scale(200.0D));
        var hit = level.clip(new net.minecraft.world.level.ClipContext(start, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        Vec3 point = hit.getLocation();
        boolean hadAimLight = player.getPersistentData().contains("LivingFirecrackersAimLight");
        net.minecraft.core.BlockPos oldLight = net.minecraft.core.BlockPos.of(player.getPersistentData().getLong("LivingFirecrackersAimLight"));
        net.minecraft.core.BlockPos newLight = net.minecraft.core.BlockPos.containing(point).above();
        if (hadAimLight && !oldLight.equals(newLight) && level.getBlockState(oldLight).is(net.minecraft.world.level.block.Blocks.LIGHT))
            level.setBlock(oldLight, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        player.getPersistentData().remove("LivingFirecrackersAimLight");
        NuclearFirecrackerEntity bomb = new NuclearFirecrackerEntity(GranatometMod.NUCLEAR_FIRECRACKER.get(), level);
        bomb.setOwner(player); bomb.setTarget(point);
        bomb.setPos(point.x, point.y + 100.0D, point.z);
        level.addFreshEntity(bomb);
        player.getPersistentData().putLong("LivingFirecrackersNoRegenUntil", level.getGameTime() + 100L);
        startModeCooldown(player, stack, 2);
    }
    @Override public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide && mode(stack) == 2 && entity instanceof Player player && remaining % 2 == 0) {
            Vec3 start = player.getEyePosition(), end = start.add(player.getLookAngle().scale(200.0D));
            var hit = level.clip(new net.minecraft.world.level.ClipContext(start, end,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            Vec3 p = hit.getLocation();
            DustParticleOptions red = new DustParticleOptions(new Vector3f(1.0F, 0.015F, 0.02F), 1.2F);
            for (int i = -3; i <= 3; i++) {
                level.addParticle(red, p.x + i * 0.22D, p.y + 0.03D, p.z, 0, 0, 0);
                level.addParticle(red, p.x, p.y + 0.03D, p.z + i * 0.22D, 0, 0, 0);
            }
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, p.x, p.y + 0.2D, p.z, 0, 0, 0);
            if (remaining % 5 == 0) SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.FirecrackerAimPacket(p.x, p.y, p.z));
            if (remaining % 5 == 0) SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.FirecrackerAimPacket(p.x, p.y, p.z));
        }
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.granatomet.firecrackers.mode",
                Component.translatable("tooltip.granatomet.firecrackers.mode." + mode(stack))).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.granatomet.firecrackers.controls").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.granatomet.firecrackers.info." + mode(stack)).withStyle(ChatFormatting.DARK_GRAY));
    }
}
