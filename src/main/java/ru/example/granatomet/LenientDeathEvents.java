package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class LenientDeathEvents {
    private static final String SAVE_KEY = "GranatometLenientDeath";
    private LenientDeathEvents() {}

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !player.level().getGameRules().getBoolean(LenientDeathRule.LENIENT_DEATH)) return;
        CompoundTag save = new CompoundTag();
        ListTag items = new ListTag();
        for (int i = 0; i < 9; i++) saveStack(items, player.getInventory().getItem(i), "main", i);
        for (int i = 0; i < 4; i++) saveStack(items, player.getInventory().armor.get(i), "armor", i);
        for (CompoundTag curios : CuriosCompat.saveAll(player)) {
            curios.putString("Type", "curios");
            items.add(curios);
        }
        save.put("Items", items);
        save.putInt("XpTotal", totalExperience(player));
        player.getPersistentData().put(SAVE_KEY, save);
    }

    private static void saveStack(ListTag list, ItemStack stack, String type, int slot) {
        if (stack.isEmpty()) return;
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", type);
        tag.putInt("Slot", slot);
        tag.put("Stack", stack.save(new CompoundTag()));
        list.add(tag);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !player.level().getGameRules().getBoolean(LenientDeathRule.LENIENT_DEATH)) return;
        CompoundTag save = player.getPersistentData().getCompound(SAVE_KEY);
        ListTag items = save.getList("Items", 10);
        List<ItemStack> protectedStacks = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) protectedStacks.add(ItemStack.of(items.getCompound(i).getCompound("Stack")));
        for (ItemStack protectedStack : protectedStacks) {
            int remaining = protectedStack.getCount();
            Iterator<net.minecraft.world.entity.item.ItemEntity> iterator = event.getDrops().iterator();
            while (iterator.hasNext() && remaining > 0) {
                var drop = iterator.next();
                ItemStack dropped = drop.getItem();
                if (!ItemStack.isSameItemSameTags(dropped, protectedStack)) continue;
                int take = Math.min(remaining, dropped.getCount());
                remaining -= take;
                if (take == dropped.getCount()) iterator.remove();
                else dropped.shrink(take);
            }
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.level().getGameRules().getBoolean(LenientDeathRule.LENIENT_DEATH))
            event.setDroppedExperience((int)Math.floor(event.getDroppedExperience() * 0.70D));
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        Player oldPlayer = event.getOriginal();
        Player newPlayer = event.getEntity();
        CompoundTag save = oldPlayer.getPersistentData().getCompound(SAVE_KEY);
        if (save.isEmpty()) return;
        ListTag items = save.getList("Items", 10);
        List<CompoundTag> curios = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            CompoundTag tag = items.getCompound(i);
            ItemStack stack = ItemStack.of(tag.getCompound("Stack"));
            switch (tag.getString("Type")) {
                case "main" -> {
                    int slot = tag.getInt("Slot");
                    if (slot >= 0 && slot < 9) newPlayer.getInventory().setItem(slot, stack);
                }
                case "armor" -> {
                    int slot = tag.getInt("Slot");
                    if (slot >= 0 && slot < 4) newPlayer.getInventory().armor.set(slot, stack);
                }
                case "curios" -> curios.add(tag.copy());
            }
        }
        CuriosCompat.restore(newPlayer, curios);
        int xp = (int)Math.floor(save.getInt("XpTotal") * 0.30D);
        newPlayer.experienceLevel = 0;
        newPlayer.experienceProgress = 0.0F;
        newPlayer.totalExperience = 0;
        newPlayer.giveExperiencePoints(xp);
        oldPlayer.getPersistentData().remove(SAVE_KEY);
    }

    private static int totalExperience(Player player) {
        int level = player.experienceLevel;
        int base;
        if (level <= 16) base = level * level + 6 * level;
        else if (level <= 31) base = (int)(2.5D * level * level - 40.5D * level + 360.0D);
        else base = (int)(4.5D * level * level - 162.5D * level + 2220.0D);
        return base + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }
}
