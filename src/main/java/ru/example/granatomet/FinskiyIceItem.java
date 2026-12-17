package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class FinskiyIceItem extends Item implements GeoItem, SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID REACH_ID = UUID.fromString("a42b4ad7-0e22-4fd8-9d8b-000000000001");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SCOPE = RawAnimation.begin().thenPlay("scope");
    private static final RawAnimation UNSCOPE = RawAnimation.begin().thenPlay("unscope");
    private static final RawAnimation SHOT = RawAnimation.begin().thenPlay("shot");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public FinskiyIceItem(Properties properties) { super(properties.stacksTo(1).durability(2048)); SingletonGeoAnimatable.registerSyncedAnimatable(this); }
    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() { private FinskiyIceRenderer renderer;
            @Override public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() { if (renderer == null) renderer = new FinskiyIceRenderer(); return renderer; }
            @Override public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return hand == InteractionHand.MAIN_HAND ? HumanoidModel.ArmPose.CROSSBOW_HOLD : HumanoidModel.ArmPose.EMPTY;
            }
        });
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Keep the user's authored idle sway as the base animation; authored action
        // animations (scope/unscope/shot) temporarily override it when triggered.
        controllers.add(new AnimationController<>(this, "controller", 0, state -> {
            // Rifle animations are first-person presentation only. In third person
            // keep the model static; vanilla handles the player's crossbow-like pose.
            if (!net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson()
                    || net.minecraft.client.Minecraft.getInstance().screen != null
                    || FinskiyIceClient.isRenderingScreen())
                return software.bernie.geckolib.core.object.PlayState.STOP;
            return state.setAndContinue(IDLE);
        }).triggerableAnim("scope", SCOPE).triggerableAnim("unscope", UNSCOPE).triggerableAnim("shot", SHOT));
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }
    @Override public int getUseDuration(ItemStack stack) { return 0; }
    @Override public boolean canEquip(ItemStack stack, EquipmentSlot slot, Entity entity) { return slot != EquipmentSlot.OFFHAND; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide && hand == InteractionHand.MAIN_HAND) {
            boolean scoped = stack.getOrCreateTag().getBoolean("FinskiyScoped");
            stack.getOrCreateTag().putBoolean("FinskiyScoped", !scoped);
            FinskiyIceClient.setScoped(!scoped);
            SusloNetwork.CHANNEL.sendToServer(new SusloNetwork.FinskiyScopeTogglePacket());
        }
        // PASS prevents vanilla from entering its item-use pose/animation. The
        // custom packet above performs the authoritative server-side scope toggle.
        return InteractionResultHolder.pass(stack);
    }

    public static void toggleScopeServer(net.minecraft.server.level.ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FinskiyIceItem)) return;
        boolean scoped = stack.getOrCreateTag().getBoolean("FinskiyScoped");
        stack.getOrCreateTag().putBoolean("FinskiyScoped", !scoped);
        long id = GeoItem.getOrAssignId(stack, (ServerLevel) player.level());
        ((FinskiyIceItem) stack.getItem()).triggerAnim(player, id, "controller", scoped ? "unscope" : "scope");
        player.getInventory().setChanged();
    }
    public static void fire(ServerLevel level, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof FinskiyIceItem) || CooldownToggle.isOnCooldown(player, GranatometMod.FINSKIY_ICE.get())) return;
        if (!SusloManager.trySpend(player, 40.0D, stack)) return;
        boolean scoped = stack.getOrCreateTag().getBoolean("FinskiyScoped");
        if (scoped) { stack.getOrCreateTag().putBoolean("FinskiyScoped", false); if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) SusloNetwork.syncFinskiyScopeOff(serverPlayer); }
        spawnShot(level, player, stack, 1.0D, scoped);
        int enchant = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.VTORIACHOK.get(), stack);
        if (enchant > 0) {
            player.getPersistentData().putInt("FinskiyPendingShots", enchant);
            player.getPersistentData().putInt("FinskiyNextShotScale", 50);
            player.getPersistentData().putLong("FinskiyNextShotAt", level.getGameTime() + 5L);
        }
        CooldownToggle.addCooldown(player, GranatometMod.FINSKIY_ICE.get(), SusloManager.getApexCooldownTicks(100, stack));
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
    }
    public static void fireDelayed(ServerLevel level, Player player, ItemStack stack) {
        int pending = player.getPersistentData().getInt("FinskiyPendingShots");
        if (pending <= 0) return;
        int percent = player.getPersistentData().getInt("FinskiyNextShotScale");
        boolean scoped = stack.getOrCreateTag().getBoolean("FinskiyScoped");
        spawnShot(level, player, stack, percent / 100.0D, scoped);
        pending--;
        player.getPersistentData().putInt("FinskiyPendingShots", pending);
        player.getPersistentData().putInt("FinskiyNextShotScale", percent / 2);
        player.getPersistentData().putLong("FinskiyNextShotAt", level.getGameTime() + 5L);
    }
    private static void spawnShot(ServerLevel level, Player player, ItemStack stack, double damageScale, boolean scoped) {
        Vec3 direction = player.getLookAngle().normalize();
        if (!scoped) {
            double angle = level.random.nextDouble() * Math.toRadians(8.0D);
            double azimuth = level.random.nextDouble() * Math.PI * 2.0D;
            Vec3 reference = Math.abs(direction.y) < 0.99D ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
            Vec3 u = direction.cross(reference).normalize();
            Vec3 v = direction.cross(u).normalize();
            Vec3 axis = u.scale(Math.cos(azimuth)).add(v.scale(Math.sin(azimuth)));
            direction = direction.scale(Math.cos(angle)).add(axis.cross(direction).scale(Math.sin(angle))).normalize();
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
        long id = GeoItem.getOrAssignId(stack, level);
        ((FinskiyIceItem)stack.getItem()).triggerAnim(player, id, "controller", "shot");
        FinskiyBulletEntity bullet = new FinskiyBulletEntity(GranatometMod.FINSKIY_BULLET.get(), level);
        bullet.setOwner(player); bullet.setSmall(false); bullet.setDamageScale(damageScale);
        bullet.setPos(player.getEyePosition().add(direction.scale(0.45D)));
        bullet.setDeltaMovement(direction.scale(5.0D));
        level.addFreshEntity(bullet);
    }
    @Override public Component getName(ItemStack stack) { return super.getName(stack).copy().withStyle(ChatFormatting.RED); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("ЛКМ: выстрел | ПКМ: прицеливание").withStyle(ChatFormatting.DARK_GRAY));
        double cost = SusloManager.getEffectiveCost(40.0D, stack);
        int cooldown = SusloManager.getApexCooldownTicks(100, stack);
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход: %.1f сусла | Перезарядка: %.1f сек.", cost, cooldown / 20.0D)).withStyle(ChatFormatting.DARK_GRAY));
        int arcane = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(), stack);
        int apex = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(), stack);
        if (arcane > 0) tooltip.add(Component.literal("Аркан: снижение затрат сусла " + Math.round((1.0D - cost / 40.0D) * 100.0D) + "%").withStyle(ChatFormatting.DARK_PURPLE));
        if (apex > 0) tooltip.add(Component.literal("Апекс: снижение перезарядки " + Math.round((1.0D - cooldown / 100.0D) * 100.0D) + "%").withStyle(ChatFormatting.DARK_PURPLE));
    }
    @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        builder.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_ID, "Finskiy ICE reach", 0.0D, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
}
