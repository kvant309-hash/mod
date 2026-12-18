package ru.example.granatomet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;
import java.util.function.Consumer;

public class StaffOfExtinctionItem extends Item implements GeoItem, SusloEnchantedItem, CooldownEnchantedItem {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("cast");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public StaffOfExtinctionItem(Properties properties) {
        super(properties.stacksTo(1).durability(1561));
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private StaffOfExtinctionRenderer renderer;
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new StaffOfExtinctionRenderer();
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0,
                state -> state.setAndContinue(IDLE)).triggerableAnim("cast", CAST));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (CooldownToggle.isOnCooldown(player, this)) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide && level instanceof ServerLevel server) {
            if (!SusloManager.trySpend(player, 120.0D, stack)) return InteractionResultHolder.fail(stack);
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle().normalize();
            Vec3 end = eye.add(look.scale(64.0D));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, player));
            Vec3 target = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : end;
            long id = GeoItem.getOrAssignId(stack, server);
            triggerAnim(player, id, "controller", "cast");
            KotletaEntity meteor = new KotletaEntity(GranatometMod.KOTLETA.get(), level);
            meteor.setOwner(player);
            meteor.setTarget(target);
            meteor.setRollDirection(new Vec3(look.x, 0.0D, look.z));
            meteor.setYRot(player.getYRot());
            meteor.setXRot(player.getXRot());
            meteor.yRotO = player.getYRot();
            meteor.xRotO = player.getXRot();
            meteor.setPos(target.x, target.y + 20.0D, target.z);
            level.addFreshEntity(meteor);
            int cooldown = SusloManager.getApexCooldownTicks(400, stack);
            CooldownToggle.addCooldown(player, this, cooldown);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 10; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get()
                || enchantment == Enchantments.UNBREAKING || enchantment == Enchantments.MENDING;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.literal("Расход маны: 120").withStyle(ChatFormatting.DARK_GRAY));
        double cooldownSeconds = SusloManager.getApexCooldownTicks(400, stack) / 20.0D;
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Перезарядка: %.1f сек.", cooldownSeconds))
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
