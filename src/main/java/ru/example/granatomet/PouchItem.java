package ru.example.granatomet;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.NetworkHooks;

import java.util.List;

public class PouchItem extends Item {
    private static final String CONTENTS = "PouchContents";

    public PouchItem(Properties properties) { super(properties); }

    public static ItemStackHandler createHandler(ItemStack pouch) {
        ItemStackHandler handler = new ItemStackHandler(1) {
            @Override
            protected void onContentsChanged(int slot) {
                pouch.getOrCreateTag().put(CONTENTS, serializeNBT());
            }
            @Override
            public int getSlotLimit(int slot) { return 16; }
            @Override
            protected int getStackLimit(int slot, ItemStack stack) { return 16; }
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.is(GranatometMod.SNARYAD.get());
            }
        };
        if (pouch.hasTag() && pouch.getTag().contains(CONTENTS)) {
            handler.deserializeNBT(pouch.getTag().getCompound(CONTENTS));
        }
        return handler;
    }

    public static boolean hasAmmo(ItemStack pouch) {
        return !createHandler(pouch).getStackInSlot(0).isEmpty();
    }

    public static boolean consumeAmmo(ItemStack pouch) {
        ItemStackHandler handler = createHandler(pouch);
        ItemStack ammo = handler.getStackInSlot(0);
        if (ammo.isEmpty()) return false;
        ammo.shrink(1);
        handler.setStackInSlot(0, ammo);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            NetworkHooks.openScreen((net.minecraft.server.level.ServerPlayer) player,
                    new PouchMenu.Provider(hand), buffer -> buffer.writeEnum(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int count = createHandler(stack).getStackInSlot(0).getCount();
        tooltip.add(Component.translatable("tooltip.granatomet.pouch", count).withStyle(ChatFormatting.GRAY));
    }
}
