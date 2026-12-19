package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.Map;

public class BioethanolStationMenu extends AbstractContainerMenu {
    private final SimpleContainer grid = new SimpleContainer(9);
    private final SimpleContainer result = new SimpleContainer(1);
    private final Container fuel;
    private final ContainerLevelAccess access;
    private final BlockPos pos;
    private int qtePosition, qteDirection = 1, qteTarget = 350, craftProgress, qteSpeed = 50;
    private final DataSlot qtePositionData = DataSlot.standalone();
    private final DataSlot qteDirectionData = DataSlot.standalone();
    private final DataSlot qteTargetData = DataSlot.standalone();
    private final DataSlot craftProgressData = DataSlot.standalone();

    public BioethanolStationMenu(int id, Inventory inventory, FriendlyByteBuf data) { this(id, inventory, data.readBlockPos()); }
    public BioethanolStationMenu(int id, Inventory inventory, BlockPos pos) {
        super(GranatometMod.BIOETHANOL_STATION_MENU.get(), id);
        this.pos = pos;
        Level level = inventory.player.level();
        this.access = ContainerLevelAccess.create(level, pos);
        BlockEntity be = level.getBlockEntity(pos);
        this.fuel = be instanceof BioethanolStationBlockEntity station ? station : new SimpleContainer(1);
        grid.addListener(container -> { craftProgress = 0; qteSpeed = 50; updateResult(); });
        for (int row=0; row<3; row++) for (int col=0; col<3; col++)
            addSlot(new Slot(grid, row*3+col, 8+col*18, 22+row*18));
        addSlot(new Slot(fuel, 0, 80, 22) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(GranatometMod.BURMALDAN.get()); }
        });
        addSlot(new Slot(result, 0, 80, 58) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return craftProgress >= 100 && !getItem().isEmpty(); }
        });
        for (int row=0; row<3; row++) for (int col=0; col<9; col++)
            addSlot(new Slot(inventory, col+row*9+9, 8+col*18, 108+row*18));
        for (int col=0; col<9; col++) addSlot(new Slot(inventory, col, 8+col*18, 166));
        addDataSlot(qtePositionData); addDataSlot(qteDirectionData); addDataSlot(qteTargetData); addDataSlot(craftProgressData);
        updateResult();
    }

    @Override public void broadcastChanges() {
        qtePositionData.set(qtePosition); qteDirectionData.set(qteDirection); qteTargetData.set(qteTarget); craftProgressData.set(craftProgress);
        super.broadcastChanges();
    }
    @Override public void setData(int id, int value) {
        super.setData(id, value);
        switch (id) { case 0 -> qtePosition=value; case 1 -> qteDirection=value; case 2 -> qteTarget=value; case 3 -> craftProgress=value; }
    }
    public int getQtePosition(){ return qtePosition; }
    public int getQteDirection(){ return qteDirection; }
    public int getQteTarget(){ return qteTarget; }
    public int getCraftProgress(){ return craftProgress; }
    public boolean hasRecipe(){ return !findRecipe().isEmpty(); }
    public int getFuelCount(){ return fuel.getItem(0).getCount(); }

    @Override public void slotsChanged(Container container) { super.slotsChanged(container); updateResult(); }
    private void updateResult() {
        result.setItem(0, findRecipe());
    }

    private ItemStack findRecipe() {
        // Ring recipes share the same malachite frame; only the upper-right ingredient changes.
        if (matches(new String[]{" MI","M M"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.SUGAR)))
            return new ItemStack(GranatometMod.QUICK_SORCERER_RING.get());
        if (matches(new String[]{" MI","M M"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.GHAST_TEAR)))
            return new ItemStack(GranatometMod.FAT_SORCERER_RING.get());
        if (matches(new String[]{" MI","M M"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.COAL)))
            return new ItemStack(GranatometMod.POOR_SORCERER_RING.get());
        if (matches(new String[]{" MI","M M"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.SPIDER_EYE)))
            return new ItemStack(GranatometMod.UDAV_RING.get());
        if (matches(new String[]{" MI","M M"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.BLAZE_POWDER)))
            return new ItemStack(GranatometMod.YOSYP_RING.get());
        if (matches(new String[]{"IMI","LIL"," L "}, Map.of('I',Items.IRON_INGOT,'M',GranatometMod.MALACHITE_INGOT.get(),'L',Items.LEATHER)))
            return new ItemStack(GranatometMod.MALACHITE_GLOVE.get());
        if (matches(new String[]{" M ","ICI"," L "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'I',Items.IRON_INGOT,'C',Items.CLOCK,'L',Items.LAPIS_LAZULI)))
            return new ItemStack(GranatometMod.DELAYED_DAMAGE_CLOCK.get());
        if (matches(new String[]{"S  ","NMG"," LV"}, Map.of('S',Items.NETHER_STAR,'N',Items.NETHERITE_SCRAP,'M',GranatometMod.MALACHITE_INGOT.get(),'G',Items.GLASS_PANE,'L',Items.LEVER,'V',GranatometMod.MALACHITE_INGOT.get())))
            return new ItemStack(GranatometMod.FINSKIY_ICE.get());
        if (matches(new String[]{"IBB","DMM","  L"}, Map.of('I',Items.IRON_INGOT,'B',Items.MILK_BUCKET,'D',Items.DISPENSER,'M',GranatometMod.MALACHITE_INGOT.get(),'L',Items.LEVER)))
            return new ItemStack(GranatometMod.MANAGAN.get());
        if (matches(new String[]{"A  ","E  ","M  "}, Map.of('A',GranatometMod.MALACHITE_AXE.get(),'E',GranatometMod.ENRICHED_MALACHITE.get(),'M',GranatometMod.MANAGAN.get())))
            return new ItemStack(GranatometMod.MANAGAWK.get());
        if (matches(new String[]{" N ","NEN"," N "}, Map.of('N',Items.NETHERITE_SCRAP,'E',GranatometMod.ENRICHED_MALACHITE.get())))
            return new ItemStack(GranatometMod.BIOETHANOL_PLATE.get());
        if (matches(new String[]{" M ","MFM"," M "}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'F',Items.FIRE_CHARGE)))
            return new ItemStack(GranatometMod.DAGON_CORE.get());
        if (matches(new String[]{" NS"," BN","B  "}, Map.of('N',Items.NETHERITE_SCRAP,'S',GranatometMod.DAGON_CORE.get(),'B',Items.BLAZE_ROD)))
            return new ItemStack(GranatometMod.DAGON.get());
        if (matches(new String[]{"  H"," CM","C M"}, Map.of('H',Items.TRIPWIRE_HOOK,'C',Items.CHAIN,'M',GranatometMod.MALACHITE_INGOT.get())))
            return new ItemStack(GranatometMod.MEAT_HOOK.get());
        if (matches(new String[]{"MGM","GSG","MGM"}, Map.of('M',GranatometMod.MALACHITE_INGOT.get(),'G',Items.GOLD_INGOT,'S',GranatometMod.WARDEN_SOUL.get())))
            return new ItemStack(GranatometMod.PSI_AMULET.get());
        if (matches(new String[]{"  S"," R ","R  "}, Map.of('S',Items.WITHER_SKELETON_SKULL,'R',GranatometMod.WITHER_RIB.get())))
            return new ItemStack(GranatometMod.WITHER_STAFF.get());
        if (matches(new String[]{" MS"," BM","B  "}, Map.of('M',GranatometMod.ENRICHED_MALACHITE.get(),'S',GranatometMod.SNIFFER_SOUL.get(),'B',Items.STICK)))
            return new ItemStack(GranatometMod.STAFF_OF_EXTINCTION.get());
        if (matches(new String[]{" M "," S "," T "}, Map.of('M',GranatometMod.ENRICHED_MALACHITE.get(),'S',GranatometMod.DESERT_STEEL.get(),'T',Items.STICK)))
            return new ItemStack(GranatometMod.INTELLIGENT_BLADE.get());
        return ItemStack.EMPTY;
    }

    private boolean matches(String[] pattern, Map<Character, Item> keys) {
        for (int row=0; row<3; row++) for (int col=0; col<3; col++) {
            char symbol=pattern[row].charAt(col); ItemStack stack=grid.getItem(row*3+col);
            if (symbol==' ') { if (!stack.isEmpty()) return false; }
            else if (!stack.is(keys.get(symbol))) return false;
        }
        return true;
    }

    public void serverTick() {
        if (levelIsClient()) return;
        qtePosition += qteDirection * qteSpeed;
        if (qtePosition >= 1000) { qtePosition=1000; qteDirection=-1; }
        if (qtePosition <= 0) { qtePosition=0; qteDirection=1; }
        broadcastChanges();
    }
    private boolean levelIsClient(){ return access.evaluate((l,p)->l.isClientSide, true); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != 0 || player.level().isClientSide || !stillValid(player) || craftProgress >= 100 || !hasRecipe() || getFuelCount() <= 0) return false;
        boolean hit = qtePosition >= qteTarget && qtePosition <= qteTarget + 200;
        int cost = hit ? 2 : 4;
        if (fuel.getItem(0).getCount() < cost) return false;
        fuel.removeItem(0,cost); fuel.setChanged();
        if (hit) {
            ItemStack currentRecipe = findRecipe();
            int progressPerHit = currentRecipe.is(GranatometMod.BIOETHANOL_PLATE.get()) ? 10
                    : currentRecipe.is(GranatometMod.MANAGAWK.get()) ? 15 : 20;
            craftProgress = Math.min(100, craftProgress + progressPerHit);
            qteSpeed += 10;
            int previousTarget = qteTarget;
            qteTarget = player.getRandom().nextInt(801);
            if (qteTarget == previousTarget) qteTarget = (previousTarget + 1) % 801;
        } else {
            craftProgress = Math.max(0, craftProgress-40);
            qteSpeed = 50;
        }
        updateResult(); broadcastChanges();
        return true;
    }

    @Override public void clicked(int slotId, int button, net.minecraft.world.inventory.ClickType clickType, Player player) {
        if (slotId == 10) {
            if (clickType != net.minecraft.world.inventory.ClickType.PICKUP || button != 0
                    || craftProgress < 100 || player.level().isClientSide) return;
            ItemStack output = findRecipe();
            if (output.isEmpty()) return;
            if (output.is(GranatometMod.DAGON.get()) && player instanceof ServerPlayer serverPlayer)
                BurmaldanEvents.award(serverPlayer, new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "tabellnoe"), "crafted");
            ItemStack carried = getCarried();
            if (carried.isEmpty()) setCarried(output.copy());
            else if (ItemStack.isSameItemSameTags(carried, output)
                    && carried.getCount() + output.getCount() <= carried.getMaxStackSize()) carried.grow(output.getCount());
            else return;
            for (int i=0;i<9;i++) if (!grid.getItem(i).isEmpty()) {
                ItemStack input = grid.getItem(i);
                ItemStack remainder = input.getItem().getCraftingRemainingItem(input);
                grid.removeItem(i,1);
                if (!remainder.isEmpty() && !player.getInventory().add(remainder)) player.drop(remainder,false);
            }
            craftProgress=0; qteSpeed=50; qteTarget=player.getRandom().nextInt(801);
            updateResult(); broadcastChanges();
            return;
        }
        super.clicked(slotId,button,clickType,player);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            for (int i=0;i<9;i++) {
                ItemStack stack = grid.removeItemNoUpdate(i);
                if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack,false);
            }
        }
    }

    @Override public boolean stillValid(Player player) { return stillValid(access,player,GranatometMod.BIOETHANOL_STATION.get()); }
    @Override public ItemStack quickMoveStack(Player player,int index) {
        if (index<0 || index>=slots.size()) return ItemStack.EMPTY;
        Slot slot=slots.get(index); if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack source=slot.getItem(), copy=source.copy();
        if (index>=11) {
            if (source.is(GranatometMod.BURMALDAN.get())) {
                if (!moveItemStackTo(source,9,10,false)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(source,0,9,false)) return ItemStack.EMPTY;
        } else if (index!=10) {
            if (!moveItemStackTo(source,11,slots.size(),true)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (source.getCount()==copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player,source); return copy;
    }
}
