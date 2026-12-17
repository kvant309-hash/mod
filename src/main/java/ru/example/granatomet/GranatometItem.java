package ru.example.granatomet;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class GranatometItem extends Item implements CooldownEnchantedItem {
    private static final int RELOAD_TICKS = 30;
    private static final int SHOT_INTERVAL_TICKS = 5; // 0.25 seconds at 20 TPS
    protected float getLaunchSpeed() { return 1.5F; }
    protected boolean usesHoming() { return false; }

    public GranatometItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack launcher = player.getItemInHand(hand);
        if (CooldownToggle.isOnCooldown(player, this)) return InteractionResultHolder.fail(launcher);
        if (!player.getAbilities().instabuild && !hasAmmo(player)) return InteractionResultHolder.fail(launcher);

        if (level.isClientSide) {
            ClientSetup.triggerRecoil();
        } else {
            if (!player.getAbilities().instabuild) consumeAmmo(player);

            Vec3 look = player.getLookAngle();
            int secondShotLevel = EnchantmentHelper.getItemEnchantmentLevel(
                    GranatometMod.VTORIACHOK.get(), launcher);

            int projectileCount = 1 + Math.min(secondShotLevel, 2);
            for (int i = 0; i < projectileCount; i++) {
                float effectiveness = (float) Math.pow(0.5D, i);
                int delay = i * SHOT_INTERVAL_TICKS;
                SnaryadProjectile shot = new SnaryadProjectile(level, player, effectiveness, delay, getLaunchSpeed(), usesHoming());
                // The first round launches immediately. Later rounds are aimed when
                // their delay expires, using the player's then-current position and view.
                if (delay == 0) {
                    shot.shootFromRotation(player, player.getXRot(), player.getYRot(),
                            0.0F, getLaunchSpeed(), 1.0F);
                }
                level.addFreshEntity(shot);
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.85F);

            // Recoil pushes the shooter backwards, opposite to the complete view direction.
            player.setDeltaMovement(player.getDeltaMovement().add(-look.x * 2.0D, -look.y * 2.0D, -look.z * 2.0D));
            player.hurtMarked = true;
            CooldownToggle.addCooldown(player, this, RELOAD_TICKS);
            if (!player.getAbilities().instabuild) {
                launcher.hurtAndBreak(1, player, entity -> entity.broadcastBreakEvent(hand));
            }
        }
        return InteractionResultHolder.sidedSuccess(launcher, level.isClientSide);
    }

    private boolean hasAmmo(Player player) {
        // Loose ammunition always has priority over ammunition stored in pouches.
        for (ItemStack stack : player.getInventory().items)
            if (stack.is(GranatometMod.SNARYAD.get())) return true;
        for (ItemStack stack : player.getInventory().offhand)
            if (stack.is(GranatometMod.SNARYAD.get())) return true;
        for (ItemStack stack : player.getInventory().items)
            if (stack.is(GranatometMod.POUCH.get()) && PouchItem.hasAmmo(stack)) return true;
        for (ItemStack stack : player.getInventory().offhand)
            if (stack.is(GranatometMod.POUCH.get()) && PouchItem.hasAmmo(stack)) return true;
        return false;
    }

    private void consumeAmmo(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(GranatometMod.SNARYAD.get())) { stack.shrink(1); return; }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(GranatometMod.SNARYAD.get())) { stack.shrink(1); return; }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(GranatometMod.POUCH.get()) && PouchItem.consumeAmmo(stack)) return;
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (stack.is(GranatometMod.POUCH.get()) && PouchItem.consumeAmmo(stack)) return;
        }
    }

}
