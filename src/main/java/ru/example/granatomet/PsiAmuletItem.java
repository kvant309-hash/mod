package ru.example.granatomet;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;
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
import java.util.List;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class PsiAmuletItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    public PsiAmuletItem(Properties properties) { super(properties.stacksTo(1).durability(8)); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getDamageValue() >= 8 || CooldownToggle.isOnCooldown(player, this))
            return InteractionResultHolder.fail(stack);
        if (!level.isClientSide && !SusloManager.trySpend(player, 40.0D, stack))
            return InteractionResultHolder.fail(stack);
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 fullEnd = start.add(direction.scale(30.0D));
        BlockHitResult blockHit = level.clip(new ClipContext(start, fullEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : fullEnd;
        final Vec3 rayEnd = end;
        AABB search = new AABB(start, rayEnd).inflate(1.0D);
        Optional<EntityHitResult> entityHit = level.getEntities(player, search,
                e -> e instanceof LivingEntity living && living.isAlive() && living != player)
                .stream().map(e -> {
                    Optional<Vec3> hit = e.getBoundingBox().inflate(0.25D).clip(start, rayEnd);
                    return hit.map(vec -> new EntityHitResult(e, vec)).orElse(null);
                }).filter(java.util.Objects::nonNull)
                .min((a, b) -> Double.compare(start.distanceToSqr(a.getLocation()), start.distanceToSqr(b.getLocation())));
        if (entityHit.isPresent()) end = entityHit.get().getLocation();

        // The vanilla Warden sonic-boom particle is spawned at the impact point and oriented along the shot.
        if (level.isClientSide) {
            level.addParticle(ParticleTypes.SONIC_BOOM, end.x, end.y, end.z,
                    direction.x, direction.y, direction.z);
            // A thin turquoise trace layered over the Warden sonic boom.
            double length = start.distanceTo(end);
            int count = Math.max(2, (int)(length * 5.0D));
            DustParticleOptions turquoise = new DustParticleOptions(new Vector3f(0.08F, 0.95F, 0.88F), 0.48F);
            for (int i = 1; i <= count; i++) {
                Vec3 point = start.add(end.subtract(start).scale(i / (double) count));
                level.addParticle(turquoise, point.x, point.y, point.z, 0.0D, 0.0D, 0.0D);
            }
        } else {
            if (entityHit.isPresent()) {
                LivingEntity victim = (LivingEntity) entityHit.get().getEntity();
                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        GranatometMod.PSY_TERROR.get(), 200, 0, false, true, true));
                victim.getPersistentData().putUUID("GranatometPsyCaster", player.getUUID());
                victim.getPersistentData().putLong("GranatometPsyTerrorUntil", level.getGameTime() + 200L);
            }
            // A fired shot always triggers cooldown, even if it hits no entity.
            CooldownToggle.addCooldown(player, this, SusloManager.getApexCooldownTicks(200, stack));
            level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F, 1.0F);
            // Manual durability: reaching 8 disables the amulet but never destroys it.
            stack.setDamageValue(Math.min(8, stack.getDamageValue() + 1));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        double susloCost = SusloManager.getEffectiveCost(40.0D, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход сусла: %.1f", susloCost))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(GranatometMod.MALACHITE_INGOT.get());
    }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get();
    }
}
