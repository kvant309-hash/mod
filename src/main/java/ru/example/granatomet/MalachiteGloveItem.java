package ru.example.granatomet;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

public class MalachiteGloveItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    private static final UUID DAMAGE_ID = UUID.fromString("6d3ac9f0-04e0-4b1b-9c31-7a4c1e111001");
    private static final UUID SPEED_ID = UUID.fromString("6d3ac9f0-04e0-4b1b-9c31-7a4c1e111002");
    private static final String OWNER = "MalachiteDecoyOwner";
    private static final String EXPIRES = "MalachiteDecoyExpires";
    private static final String WANDER = "MalachiteDecoyWander";
    public MalachiteGloveItem(Properties properties) { super(properties.stacksTo(1)); }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.putAll(super.getDefaultAttributeModifiers(slot));
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(DAMAGE_ID, "Malachite glove damage", 3.0D, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(SPEED_ID, "Malachite glove speed", 4.0D, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer owner) || !(level instanceof ServerLevel server))
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        ServerPlayer decoy = findDecoy(server, owner);
        if (decoy != null) {
            double ox = owner.getX(), oy = owner.getY(), oz = owner.getZ();
            owner.setPos(decoy.getX(), decoy.getY(), decoy.getZ());
            decoy.setPos(ox, oy, oz);
            removeDecoy(server, decoy, owner, true);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
        if (CooldownToggle.isOnCooldown(owner, this) || !SusloManager.trySpend(owner, 100.0D, stack))
            return InteractionResultHolder.fail(stack);
        UUID id = UUID.randomUUID();
        GameProfile profile = new GameProfile(id, owner.getGameProfile().getName());
        profile.getProperties().putAll(owner.getGameProfile().getProperties());
        ServerPlayer copy = FakePlayerFactory.get(server, profile);
        if (copy.isAddedToLevel()) copy = FakePlayerFactory.get(server, new GameProfile(UUID.randomUUID(), owner.getGameProfile().getName()));
        copy.setPos(owner.getX(), owner.getY(), owner.getZ());
        copy.setYRot(owner.getYRot());
        copy.setXRot(owner.getXRot());
        copy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(owner.getMaxHealth());
        copy.setHealth(owner.getHealth());
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET})
            copy.setItemSlot(slot, owner.getItemBySlot(slot).copy());
        copy.setItemSlot(EquipmentSlot.OFFHAND, owner.getOffhandItem().copy());
        copy.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(this));
        copy.setInvulnerable(true);
        copy.getPersistentData().putUUID(OWNER, owner.getUUID());
        copy.getPersistentData().putLong(EXPIRES, level.getGameTime() + 160L);
        copy.getPersistentData().putInt(WANDER, 0);
        copy.getPersistentData().put("GloveStack", stack.save(new net.minecraft.nbt.CompoundTag()));
        server.addFreshEntity(copy);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    private static ServerPlayer findDecoy(ServerLevel level, ServerPlayer owner) {
        return level.getEntitiesOfClass(ServerPlayer.class, owner.getBoundingBox().inflate(128.0D),
                p -> p != owner && p.getPersistentData().hasUUID(OWNER)
                        && owner.getUUID().equals(p.getPersistentData().getUUID(OWNER))).stream().findFirst().orElse(null);
    }

    private static void removeDecoy(ServerLevel level, ServerPlayer decoy, ServerPlayer owner, boolean cooldown) {
        spawnSmoke(level, decoy);
        decoy.discard();
        if (cooldown && owner != null && owner.isAlive()) {
            ItemStack glove = ItemStack.of(decoy.getPersistentData().getCompound("GloveStack"));
            CooldownToggle.addCooldown(owner, GranatometMod.MALACHITE_GLOVE.get(),
                    SusloManager.getApexCooldownTicks(200, glove));
        }
    }

    private static void spawnSmoke(ServerLevel level, ServerPlayer decoy) {
        double height = Math.max(0.5D, decoy.getBbHeight());
        for (int i = 0; i < 18; i++) {
            double y = decoy.getY() + height * i / 17.0D;
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, decoy.getX(), y, decoy.getZ(), 2,
                    0.18D, 0.04D, 0.18D, 0.01D);
        }
    }

    @Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
    public static final class Events {
        @SubscribeEvent
        public static void tick(TickEvent.LevelTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
            for (ServerPlayer decoy : new ArrayList<>(level.players())) {
                if (!decoy.getPersistentData().hasUUID(OWNER)) continue;
                UUID ownerId = decoy.getPersistentData().getUUID(OWNER);
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(ownerId);
                if (owner == null || !owner.isAlive() || level.getGameTime() >= decoy.getPersistentData().getLong(EXPIRES)) {
                    removeDecoy(level, decoy, owner, true);
                    continue;
                }
                for (Mob mob : level.getEntitiesOfClass(Mob.class, decoy.getBoundingBox().inflate(40.0D))) {
                    if (mob.getTarget() == owner) mob.setTarget(decoy);
                }
                int ticks = decoy.getPersistentData().getInt(WANDER) + 1;
                decoy.getPersistentData().putInt(WANDER, ticks);
                if (ticks % 12 == 0) {
                    double angle = level.random.nextDouble() * Math.PI * 2.0D;
                    Vec3 move = new Vec3(Math.cos(angle) * 0.18D, 0.0D, Math.sin(angle) * 0.18D);
                    decoy.setDeltaMovement(move.x, decoy.getDeltaMovement().y, move.z);
                    decoy.setYRot((float)Math.toDegrees(-angle));
                    if (level.random.nextFloat() < 0.45F && decoy.onGround()) decoy.jumpFromGround();
                    decoy.hasImpulse = true;
                }
            }
        }

        @SubscribeEvent
        public static void onDeath(LivingDeathEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer decoy) || !decoy.getPersistentData().hasUUID(OWNER)) return;
            event.setCanceled(true);
            ServerPlayer owner = decoy.getServer().getPlayerList().getPlayer(decoy.getPersistentData().getUUID(OWNER));
            removeDecoy((ServerLevel)decoy.level(), decoy, owner, true);
        }
    }

    @Override public boolean isEnchantable(ItemStack stack) { return true; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == GranatometMod.ARCANE.get() || enchantment == GranatometMod.APEX.get()
                || enchantment == GranatometMod.MEAT_MOUNTAIN.get() || enchantment == GranatometMod.SUSLOVAR.get();
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.literal("4 урона | скорость атаки ×2").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("ПКМ: копия на 8 сек. | 100 сусла").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Повторный ПКМ: поменяться местами").withStyle(ChatFormatting.GRAY));
    }
}
