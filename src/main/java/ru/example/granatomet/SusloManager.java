package ru.example.granatomet;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class SusloManager {
    private static final String KEY = "GranatometSuslo";
    public static final double MAX_SUSLO = 100.0D;
    private static final String SHOW_UNTIL = "GranatometSusloShowUntil";
    private static final String LAST_SYNC = "GranatometSusloLastSync";
    private SusloManager() {}

    private static boolean nowBlocked(Player player, long until) { return player.level().getGameTime() < until; }

    public static double getMax(Player player) {
        double capacity = MAX_SUSLO;
        double reduction = 0.0D;
        for (ItemStack armor : player.getArmorSlots()) {
            int capacityLevel = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLOEMKOST.get(), armor);
            if (capacityLevel > 0) capacity += 20.0D + 10.0D * capacityLevel;
            int asuslanLevel = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ASUSLAN.get(), armor);
            if (asuslanLevel > 0) reduction += 10.0D + 5.0D * asuslanLevel;
        }
        return Math.max(1.0D, capacity * Math.max(0.0D, 1.0D - reduction / 100.0D));
    }

    public static double getRegeneration(Player player) {
        double regeneration = 3.0D;
        for (ItemStack armor : player.getArmorSlots()) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLYARI.get(), armor);
            if (level > 0) regeneration += 1.0D + level;
        }
        if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            int udavRings = CuriosCompat.countItem(player, "ring", GranatometMod.UDAV_RING.get());
            regeneration *= 1.0D + 0.04D * udavRings;
        }
        return regeneration;
    }

    public static double getAsuslanDamageBonus(Player player) {
        double bonus = 0.0D;
        for (ItemStack armor : player.getArmorSlots()) {
            int level = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ASUSLAN.get(), armor);
            if (level > 0) bonus += 5.0D + 5.0D * level;
        }
        return bonus;
    }

    public static double get(Player player) {
        double max = getMax(player);
        if (!player.getPersistentData().contains(KEY)) player.getPersistentData().putDouble(KEY, max);
        double value = Math.max(0.0D, Math.min(max, player.getPersistentData().getDouble(KEY)));
        if (value != player.getPersistentData().getDouble(KEY)) player.getPersistentData().putDouble(KEY, value);
        return value;
    }

    public static double getEffectiveCost(double baseCost, ItemStack stack) {
        int arcane = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.ARCANE.get(), stack);
        double reduction = arcane > 0 ? 0.15D + 0.05D * arcane : 0.0D;
        return baseCost * (1.0D - reduction);
    }

    private static double getCuriosCostMultiplier(Player player) {
        if (player == null || !net.minecraftforge.fml.ModList.get().isLoaded("curios")) return 1.0D;
        int reductions = CuriosCompat.countItem(player, "ring", GranatometMod.POOR_SORCERER_RING.get());
        if (CuriosCompat.hasItem(player, "head", GranatometMod.FIRST_SORCERER_REGALIA.get())) reductions++;
        return Math.max(0.0D, 1.0D - 0.15D * reductions);
    }

    public static double getEffectiveCost(double baseCost, ItemStack stack, Player player) {
        double multiplier = getCuriosCostMultiplier(player);
        if (player != null && net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            int yosypRings = CuriosCompat.countItem(player, "ring", GranatometMod.YOSYP_RING.get());
            multiplier *= Math.pow(1.05D, yosypRings);
        }
        return getEffectiveCost(baseCost, stack) * multiplier;
    }

    public static double getBaseCost(ItemStack stack) {
        if (stack.getItem() instanceof SerumItem) return SerumItem.getSusloCostPerSecond(stack);
        if (stack.getItem() instanceof DagonItem) return 80.0D + 20.0D * DagonItem.getLevel(stack);
        if (stack.getItem() instanceof PsiAmuletItem) return 40.0D;
        if (stack.getItem() instanceof WitherStaffItem) return 60.0D;
        if (stack.getItem() instanceof StaffOfExtinctionItem) return 120.0D;
        if (stack.getItem() instanceof MeatHookItem) return 75.0D;
        if (stack.getItem() instanceof DuneSabreItem) return 50.0D;
        if (stack.getItem() instanceof IntelligentBladeItem) return 30.0D;
        if (stack.getItem() instanceof SerenadeItem) return 30.0D;
        if (stack.getItem() instanceof MicArmourHeartItem) return 30.0D;
        if (stack.getItem() instanceof LivingFirecrackersItem) return switch (LivingFirecrackersItem.mode(stack)) { case 1 -> 25.0D; case 2 -> 100.0D; default -> 15.0D; };
        if (stack.getItem() instanceof LivingFirecrackersItem) return 15.0D;
        if (stack.getItem() instanceof MegagandonItem) return 30.0D;
        if (stack.getItem() instanceof MalachiteGloveItem) return 100.0D;
        if (stack.getItem() instanceof EndDaggerItem) return 50.0D;
        if (stack.getItem() instanceof ArterItem) return 5.0D;
        if (stack.getItem() instanceof ManaganItem) return 4.0D;
        if (stack.getItem() instanceof ManagawkItem) return 6.0D;
        if (stack.getItem() instanceof InfernoBladeItem) return 1.0D;
        return 0.0D;
    }

    public static int getBaseCooldownTicks(ItemStack stack) {
        if (stack.getItem() instanceof SerumItem) return SerumItem.getBaseAttackIntervalTicks(stack);
        if (stack.getItem() instanceof DagonItem) return (20 - 2 * DagonItem.getLevel(stack)) * 20;
        if (stack.getItem() instanceof PsiAmuletItem) return 200;
        if (stack.getItem() instanceof WitherStaffItem) return 5;
        if (stack.getItem() instanceof StaffOfExtinctionItem) return 400;
        if (stack.getItem() instanceof MeatHookItem) return 200;
        if (stack.getItem() instanceof DuneSabreItem) return 200;
        if (stack.getItem() instanceof IntelligentBladeItem) return 160;
        if (stack.getItem() instanceof SerenadeItem) return 40;
        if (stack.getItem() instanceof MegagandonItem) return 20;
        if (stack.getItem() instanceof MalachiteGloveItem) return 200;
        if (stack.getItem() instanceof EndDaggerItem) return 200;
        if (stack.getItem() instanceof ManaganItem) return 4;
        if (stack.getItem() instanceof MalachiteAxeItem) return 60;
        if (stack.getItem() instanceof ManagawkItem) return 4;
        if (stack.getItem() instanceof LivingFirecrackersItem) return LivingFirecrackersItem.mode(stack) == 2 ? 2400 : 20;
        return 0;
    }

    public static int getEffectiveCooldownTicks(int baseTicks, ItemStack stack, Player player) {
        if (player != null && CooldownToggle.disabled(player)) return 0;
        int ticks = getApexCooldownTicks(baseTicks, stack);
        if (player != null && net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            int rings = CuriosCompat.countItem(player, "ring", GranatometMod.QUICK_SORCERER_RING.get());
            double reduction = Math.min(0.90D, rings * 0.10D);
            if (CuriosCompat.hasItem(player, "head", GranatometMod.FIRST_SORCERER_REGALIA.get()))
                reduction = 1.0D - (1.0D - reduction) * 0.85D;
            ticks = Math.max(1, (int)Math.ceil(ticks * (1.0D - reduction)));
        }
        return ticks;
    }

    public static int getApexCooldownTicks(int baseTicks, ItemStack stack) {
        int apex = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.APEX.get(), stack);
        double reduction = apex > 0 ? 0.10D + 0.05D * apex : 0.0D;
        return Math.max(1, (int)Math.round(baseTicks * (1.0D - reduction)));
    }

    public static boolean trySpend(Player player, double baseCost, ItemStack stack) {
        if (player.getAbilities().instabuild) return true;
        double cost = getEffectiveCost(baseCost, stack, player);
        double current = get(player);
        if (current + 1.0E-6D < cost) {
            show(player);
            if (player instanceof ServerPlayer serverPlayer)
                SusloNetwork.sync(serverPlayer, current, true, true);
            return false;
        }
        player.getPersistentData().putDouble(KEY, Math.max(0.0D, current - cost));
        show(player);
        sync(player, true);
        return true;
    }

    public static void add(Player player, double amount) {
        if (player.level().isClientSide || amount <= 0) return;
        double current = get(player);
        player.getPersistentData().putDouble(KEY, Math.min(getMax(player), current + amount));
        // A gain greater than 40 units in one second triggers the meter.
        if (amount > 2.0D) show(player);
        sync(player, amount > 2.0D);
    }

    public static void restoreFromDamage(Player player, ItemStack weapon, float damage) {
        if (player == null || weapon == null || damage <= 0.0F || player.level().isClientSide) return;
        int level = EnchantmentHelper.getItemEnchantmentLevel(GranatometMod.SUSLOVAR.get(), weapon);
        restoreFromDamageLevel(player, damage, level);
    }

    public static void restoreFromDamageLevel(Player player, float damage, int level) {
        if (player == null || damage <= 0.0F || player.level().isClientSide || level <= 0) return;
        double percent = 0.30D + 0.30D * level;
        add(player, damage * percent);
    }

    private static boolean holdsSusloItem(Player player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof DagonItem || stack.getItem() instanceof MeatHookItem
                    || stack.getItem() instanceof PsiAmuletItem || stack.getItem() instanceof WitherStaffItem
                    || stack.getItem() instanceof StaffOfExtinctionItem || stack.getItem() instanceof ArterItem
                    || stack.getItem() instanceof DuneSabreItem || stack.getItem() instanceof ManaganItem || stack.getItem() instanceof IntelligentBladeItem
                    || stack.getItem() instanceof SerenadeItem || stack.getItem() instanceof MicArmourHeartItem || stack.getItem() instanceof MegagandonItem || stack.getItem() instanceof MalachiteGloveItem || stack.getItem() instanceof EndDaggerItem || stack.getItem() instanceof ManagawkItem || stack.getItem() instanceof InfernoBladeItem || stack.getItem() instanceof LivingFirecrackersItem || stack.getItem() instanceof SerumItem) return true;
        }
        return false;
    }

    private static void show(Player player) {
        player.getPersistentData().putLong(SHOW_UNTIL, player.level().getGameTime() + 40L);
    }

    private static void sync(Player player, boolean show) {
        if (player instanceof ServerPlayer serverPlayer) SusloNetwork.sync(serverPlayer, get(player), show, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        double before = get(player);
        long blockedUntil = player.getPersistentData().getLong("LivingFirecrackersNoRegenUntil");
        double after = nowBlocked(player, blockedUntil) ? before : Math.min(getMax(player), before + getRegeneration(player) / 20.0D);
        if (after != before) player.getPersistentData().putDouble(KEY, after);
        long now = player.level().getGameTime();
        if (holdsSusloItem(player)) show(player);
        long last = player.getPersistentData().getLong(LAST_SYNC);
        if (now - last >= 5L) {
            player.getPersistentData().putLong(LAST_SYNC, now);
            boolean visible = now <= player.getPersistentData().getLong(SHOW_UNTIL);
            sync(player, visible);
        }
    }
}
