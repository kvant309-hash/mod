package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class PocketMenu extends AbstractContainerMenu {
    private static final String RED_BULL_READY = "GranatometPocketRedBullReady";
    private static final String GABAGOOL_READY = "GranatometPocketGabagoolReady";
    private static final String PROCEDURE_READY = "GranatometPocketProcedureReady";

    private final InteractionHand hand;
    private final ItemStack pocketStack;

    public PocketMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readEnum(InteractionHand.class));
    }

    public PocketMenu(int id, Inventory inventory, InteractionHand hand) {
        super(GranatometMod.POCKET_MENU.get(), id);
        this.hand = hand;
        this.pocketStack = inventory.player.getItemInHand(hand);
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack held = player.getItemInHand(hand);
        return held == pocketStack && held.is(GranatometMod.POCKET.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player)) return false;
        return switch (id) {
            case 1 -> deliver(player, GranatometMod.RED_BULL.get(), RED_BULL_READY, 6000L,
                    "КАРМАН ВЫДАЛ RED BULL.");
            case 2 -> deliver(player, GranatometMod.GABAGOOL.get(), GABAGOOL_READY, 1200L,
                    "ГАБАГУЛ ВЫДАН. НЕ ЗАДАВАЙ ВОПРОСОВ.");
            case 3 -> runProcedure(player, "РАЗМИНКА У ОКЕАНА",
                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 900, 1),
                    new MobEffectInstance(MobEffects.JUMP, 900, 1));
            case 4 -> runProcedure(player, "ЗАВТРАК В ЗАКУСОЧНОЙ",
                    new MobEffectInstance(MobEffects.REGENERATION, 160, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 900, 1));
            case 5 -> runProcedure(player, "ВСТРЕЧА РАССВЕТА",
                    new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0),
                    new MobEffectInstance(MobEffects.SLOW_FALLING, 900, 0));
            default -> false;
        };
    }

    private boolean deliver(Player player, Item item, String cooldownKey, long cooldownTicks, String message) {
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(cooldownKey)) {
            player.sendSystemMessage(Component.literal("КАРМАН ПОКА НЕ МОЖЕТ ЭТО ВЫДАТЬ."));
            return false;
        }
        data.putLong(cooldownKey, now + cooldownTicks);
        ItemStack reward = new ItemStack(item);
        if (!player.getInventory().add(reward)) player.drop(reward, false);
        player.sendSystemMessage(Component.literal(message));
        return true;
    }

    private boolean runProcedure(Player player, String name,
                                 MobEffectInstance primary, MobEffectInstance secondary) {
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        if (now < data.getLong(PROCEDURE_READY)) {
            player.sendSystemMessage(Component.literal("ИНСТРУКТОР ПРОСИТ НЕ ДЕЛАТЬ ДВЕ ПРОЦЕДУРЫ ПОДРЯД."));
            return false;
        }
        data.putLong(PROCEDURE_READY, now + 2400L);
        player.addEffect(primary);
        player.addEffect(secondary);
        player.sendSystemMessage(Component.literal("SAN ANDREAS, 06:17. ПРОЦЕДУРА ЗАВЕРШЕНА: " + name + "."));
        return true;
    }

    public static class Provider implements net.minecraft.world.MenuProvider {
        private final InteractionHand hand;
        public Provider(InteractionHand hand) { this.hand = hand; }
        @Override public Component getDisplayName() {
            return Component.translatable("item.granatomet.pocket");
        }
        @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            return new PocketMenu(id, inventory, hand);
        }
    }
}
