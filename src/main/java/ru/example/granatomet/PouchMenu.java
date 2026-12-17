package ru.example.granatomet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.items.IItemHandler;

public class PouchMenu extends AbstractContainerMenu {
    private final InteractionHand hand;
    private final ItemStack pouchStack;
    private final ItemStackHandler pouchInventory;

    public PouchMenu(int id, Inventory playerInventory, FriendlyByteBuf data) {
        this(id, playerInventory, data.readEnum(InteractionHand.class));
    }

    public PouchMenu(int id, Inventory playerInventory, InteractionHand hand) {
        super(GranatometMod.POUCH_MENU.get(), id);
        this.hand = hand;
        this.pouchStack = playerInventory.player.getItemInHand(hand);
        this.pouchInventory = PouchItem.createHandler(pouchStack);

        this.addSlot(new SlotItemHandler(pouchInventory, 0, 80, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(GranatometMod.SNARYAD.get()); }
            @Override public int getMaxStackSize() { return 16; }
            @Override public int getMaxStackSize(ItemStack stack) { return 16; }
        });

        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++)
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
    }

    @Override public boolean stillValid(Player player) {
        return !pouchStack.isEmpty() && pouchStack.is(GranatometMod.POUCH.get())
                && player.getItemInHand(hand) == pouchStack;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return empty;
        ItemStack source = slot.getItem();
        ItemStack copy = source.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(source, 1, this.slots.size(), true)) return empty;
        } else {
            if (!source.is(GranatometMod.SNARYAD.get()) || !this.moveItemStackTo(source, 0, 1, false)) return empty;
        }
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    public static class Provider implements net.minecraft.world.MenuProvider {
        private final InteractionHand hand;
        public Provider(InteractionHand hand) { this.hand = hand; }
        @Override public net.minecraft.network.chat.Component getDisplayName() {
            return net.minecraft.network.chat.Component.translatable("item.granatomet.pouch");
        }
        @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            return new PouchMenu(id, inventory, hand);
        }
    }
}
