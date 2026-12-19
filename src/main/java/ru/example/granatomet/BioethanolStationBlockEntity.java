package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ContainerHelper;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BioethanolStationBlockEntity extends BlockEntity implements MenuProvider, Container, GeoBlockEntity {
    private final NonNullList<ItemStack> fuel = NonNullList.withSize(1, ItemStack.EMPTY);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public BioethanolStationBlockEntity(BlockPos pos, BlockState state) {
        super(GranatometMod.BIOETHANOL_STATION_BE.get(), pos, state);
    }

    @Override public Component getDisplayName() { return Component.translatable("block.granatomet.bioethanol_station"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BioethanolStationMenu(id, inventory, worldPosition);
    }
    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return fuel.get(0).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? fuel.get(0) : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack result = ContainerHelper.removeItem(fuel, slot, amount);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot != 0) return ItemStack.EMPTY;
        ItemStack result = fuel.get(0); fuel.set(0, ItemStack.EMPTY); return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot != 0) return;
        fuel.set(0, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }
    @Override public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX()+0.5, worldPosition.getY()+0.5, worldPosition.getZ()+0.5) <= 64.0;
    }
    @Override public void clearContent() { fuel.set(0, ItemStack.EMPTY); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && stack.is(GranatometMod.BURMALDAN.get()); }
    @Override public void load(CompoundTag tag) { super.load(tag); ContainerHelper.loadAllItems(tag, fuel); }
    @Override protected void saveAdditional(CompoundTag tag) { super.saveAdditional(tag); ContainerHelper.saveAllItems(tag, fuel); }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) { }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
}