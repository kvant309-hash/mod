package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerListener;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MalachiteWorkbenchMenu extends AbstractContainerMenu implements ContainerListener {
    private final TransientCraftingContainer craftSlots = new TransientCraftingContainer(this, 3, 3);
    private final SimpleContainer sacrifice = new SimpleContainer(1);
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess access;
    private final BlockPos pos;

    public MalachiteWorkbenchMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readBlockPos());
    }

    public MalachiteWorkbenchMenu(int id, Inventory inventory, BlockPos pos) {
        super(GranatometMod.MALACHITE_WORKBENCH_MENU.get(), id);
        this.pos = pos;
        this.access = ContainerLevelAccess.create(inventory.player.level(), pos);
        sacrifice.addListener(this);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(craftSlots, col + row * 3, 25 + col * 18, 18 + row * 18));
            }
        }
        addSlot(new Slot(sacrifice, 0, 190, 143) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && !EnchantmentHelper.getEnchantments(stack).isEmpty();
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(result, 0, 125, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return !getItem().isEmpty(); }
        });

        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 110 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, 8 + col * 18, 168));
        updateResult();
    }

    @Override public void containerChanged(Container container) { updateResult(); }

    @Override public void slotsChanged(Container container) {
        super.slotsChanged(container);
        updateResult();
    }

    private void updateResult() {
        Level level = access.evaluate((l, p) -> l, null);
        if (level == null) return;
        ItemStack output = findWorkbenchRecipe();
        result.setItem(0, output);
        broadcastChanges();
    }


    private ItemStack findWorkbenchRecipe() {
        if (getGaz() >= 75 && hasSingleItemRecipe(GranatometMod.MALACHITE_INGOT.get()))
            return new ItemStack(GranatometMod.ENRICHED_MALACHITE.get());
        if (matches(new String[]{"IMI", "LIL", " L "}, Map.of(
                'I', Ingredient.of(Items.IRON_INGOT), 'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()),
                'L', Ingredient.of(Items.LEATHER)))) return new ItemStack(GranatometMod.MALACHITE_GLOVE.get());
        if (matches(new String[]{"S  ", "NMG", " LV"}, Map.of(
                'S', Ingredient.of(Items.NETHER_STAR), 'N', Ingredient.of(Items.NETHERITE_SCRAP),
                'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()), 'G', Ingredient.of(Items.GLASS_PANE),
                'L', Ingredient.of(Items.LEVER), 'V', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()))))
            return new ItemStack(GranatometMod.FINSKIY_ICE.get());
        if (getGaz() >= 15 && matches(new String[]{"IBB", "DMM", "  L"}, Map.of(
                'I', Ingredient.of(Items.IRON_INGOT), 'B', Ingredient.of(Items.MILK_BUCKET),
                'D', Ingredient.of(Items.DISPENSER), 'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()),
                'L', Ingredient.of(Items.LEVER)))) return new ItemStack(GranatometMod.MANAGAN.get());
        if (getGaz() >= 15 && matches(new String[]{" M ", "ICI", " L "}, Map.of(
                'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()), 'I', Ingredient.of(Items.IRON_INGOT),
                'C', Ingredient.of(Items.CLOCK), 'L', Ingredient.of(Items.LAPIS_LAZULI))))
            return new ItemStack(GranatometMod.DELAYED_DAMAGE_CLOCK.get());
        if (getGaz() >= 75 && matches(new String[]{" M ", " S ", " T "}, Map.of(
                'M', Ingredient.of(GranatometMod.ENRICHED_MALACHITE.get()),
                'S', Ingredient.of(GranatometMod.DESERT_STEEL.get()),
                'T', Ingredient.of(Items.STICK)))) return new ItemStack(GranatometMod.INTELLIGENT_BLADE.get());
        if (getGaz() >= 75 && matches(new String[]{" MS", " BM", "B  "}, Map.of(
                'M', Ingredient.of(GranatometMod.ENRICHED_MALACHITE.get()),
                'S', Ingredient.of(GranatometMod.SNIFFER_SOUL.get()),
                'B', Ingredient.of(Items.STICK))))
            return new ItemStack(GranatometMod.STAFF_OF_EXTINCTION.get());


        if (matches(new String[]{" NS", " BN", "B  "}, Map.of(
                'N', Ingredient.of(Items.NETHERITE_SCRAP), 'S', Ingredient.of(GranatometMod.DAGON_CORE.get()),
                'B', Ingredient.of(Items.BLAZE_ROD)))) return new ItemStack(GranatometMod.DAGON.get());
        if (matches(new String[]{" M ", "MFM", " M "}, Map.of(
                'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()), 'F', Ingredient.of(Items.FIRE_CHARGE))))
            return new ItemStack(GranatometMod.DAGON_CORE.get());
        if (matches(new String[]{"  H", " CM", "C M"}, Map.of(
                'H', Ingredient.of(Items.TRIPWIRE_HOOK), 'C', Ingredient.of(Items.CHAIN),
                'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get())))) return new ItemStack(GranatometMod.MEAT_HOOK.get());
        if (matches(new String[]{"MGM", "GSG", "MGM"}, Map.of(
                'M', Ingredient.of(GranatometMod.MALACHITE_INGOT.get()), 'G', Ingredient.of(Items.GOLD_INGOT),
                'S', Ingredient.of(GranatometMod.WARDEN_SOUL.get())))) return new ItemStack(GranatometMod.PSI_AMULET.get());
        if (matches(new String[]{"  S", " R ", "R  "}, Map.of(
                'S', Ingredient.of(Items.WITHER_SKELETON_SKULL), 'R', Ingredient.of(GranatometMod.WITHER_RIB.get()))))
            return new ItemStack(GranatometMod.WITHER_STAFF.get());
        ItemStack book = findMagicBookRecipe();
        if (!book.isEmpty()) return book;
        if (getGaz() >= 45 && hasSingleLeatherRecipe()) return new ItemStack(GranatometMod.INFUSED_LEATHER.get());
        return ItemStack.EMPTY;
    }

    private boolean hasSingleItemRecipe(net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = craftSlots.getItem(i);
            if (stack.isEmpty()) continue;
            if (!stack.is(item) || stack.getCount() != 1) return false;
            count += stack.getCount();
        }
        return count == 1;
    }

    private boolean hasSingleLeatherRecipe() {
        int leather = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = craftSlots.getItem(i);
            if (stack.isEmpty()) continue;
            if (!stack.is(Items.LEATHER) || stack.getCount() != 1) return false;
            leather += stack.getCount();
        }
        return leather == 1;
    }

    private ItemStack findMagicBookRecipe() {
        int leatherSlots = 0;
        int leafSlots = 0;
        net.minecraft.world.item.Item leafType = null;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = craftSlots.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(GranatometMod.INFUSED_LEATHER.get())) {
                if (++leatherSlots > 1) return ItemStack.EMPTY;
                continue;
            }
            net.minecraft.world.item.Item item = stack.getItem();
            if (item == GranatometMod.STRANGE_LEAF_SUSLYARI.get()
                    || item == GranatometMod.STRANGE_LEAF_SUSLOEMKOST.get()
                    || item == GranatometMod.STRANGE_LEAF_ASUSLAN.get()) {
                if (leafType != null && leafType != item) return ItemStack.EMPTY;
                leafType = item;
                if (++leafSlots > 3) return ItemStack.EMPTY;
            } else return ItemStack.EMPTY;
        }
        if (leatherSlots != 1 || leafSlots < 1 || leafType == null) return ItemStack.EMPTY;
        Enchantment enchantment = leafType == GranatometMod.STRANGE_LEAF_SUSLYARI.get()
                ? GranatometMod.SUSLYARI.get()
                : leafType == GranatometMod.STRANGE_LEAF_SUSLOEMKOST.get()
                ? GranatometMod.SUSLOEMKOST.get() : GranatometMod.ASUSLAN.get();
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(enchantment, leafSlots));
        return book;
    }

    private boolean matches(String[] pattern, Map<Character, Ingredient> keys) {
        for (int mirror = 0; mirror < 2; mirror++) {
            boolean matches = true;
            for (int row = 0; row < 3 && matches; row++) {
                for (int col = 0; col < 3; col++) {
                    int sourceCol = mirror == 0 ? col : 2 - col;
                    char symbol = pattern[row].charAt(sourceCol);
                    ItemStack stack = craftSlots.getItem(row * 3 + col);
                    if (symbol == ' ') {
                        if (!stack.isEmpty()) { matches = false; break; }
                    } else {
                        Ingredient ingredient = keys.get(symbol);
                        if (ingredient == null || !ingredient.test(stack)) { matches = false; break; }
                    }
                }
            }
            if (matches) return true;
        }
        return false;
    }

    private static boolean isAllowedOutput(ItemStack stack) {
        return stack.is(GranatometMod.DAGON.get()) || stack.is(GranatometMod.MEAT_HOOK.get())
                || stack.is(GranatometMod.DAGON_CORE.get()) || stack.is(GranatometMod.PSI_AMULET.get())
                || stack.is(GranatometMod.WITHER_STAFF.get()) || stack.is(GranatometMod.STAFF_OF_EXTINCTION.get())
                || stack.is(GranatometMod.INTELLIGENT_BLADE.get()) || stack.is(GranatometMod.FINSKIY_ICE.get()) || stack.is(GranatometMod.MALACHITE_GLOVE.get()) || stack.is(GranatometMod.INFUSED_LEATHER.get())
                || stack.is(GranatometMod.DELAYED_DAMAGE_CLOCK.get()) || stack.is(GranatometMod.MANAGAN.get())
                || stack.is(GranatometMod.ENRICHED_MALACHITE.get())
                || stack.is(Items.ENCHANTED_BOOK);
    }

    public int getGaz() {
        ItemStack stack = sacrifice.getItem(0);
        int total = EnchantmentHelper.getEnchantments(stack).values().stream().mapToInt(Integer::intValue).sum();
        return Math.min(100, total * 15);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == 10) {
            if (button == 0 && clickType == ClickType.PICKUP && !player.level().isClientSide) {
                ItemStack preview = result.getItem(0);
                if (preview.isEmpty() || !isAllowedOutput(preview)) return;
                int gazAtCraft = getGaz();
                ItemStack crafted = preview.copy();
                if (crafted.is(Items.ENCHANTED_BOOK)) {
                    int curseChance = Math.max(0, Math.min(100, 100 - gazAtCraft));
                    if (curseChance > 0 && player.level().random.nextInt(100) < curseChance) {
                        List<Enchantment> curses = BuiltInRegistries.ENCHANTMENT.stream().filter(Enchantment::isCurse).toList();
                        if (!curses.isEmpty()) {
                            Enchantment curse = curses.get(player.level().random.nextInt(curses.size()));
                            EnchantedBookItem.addEnchantment(crafted, new EnchantmentInstance(curse, 1));
                        }
                    }
                } else {
                    if (!crafted.is(GranatometMod.MANAGAN.get()) && !crafted.is(GranatometMod.BASTION.get())
                            && !crafted.is(GranatometMod.ENRICHED_MALACHITE.get()))
                        crafted = rollResult(crafted, gazAtCraft, player.level().random, player.level().registryAccess());
                }
                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                    if (crafted.is(GranatometMod.DAGON.get()))
                        BurmaldanEvents.award(serverPlayer, new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "tabellnoe"), "crafted");
                    if (crafted.is(GranatometMod.ENRICHED_MALACHITE.get()))
                        BurmaldanEvents.award(serverPlayer, new net.minecraft.resources.ResourceLocation(GranatometMod.MOD_ID, "potuzhny_metal"), "enriched_malachite");
                }
                if (!player.getInventory().add(crafted)) player.drop(crafted, false);
                for (int i = 0; i < 9; i++) {
                    ItemStack input = craftSlots.getItem(i);
                    if (!input.isEmpty()) {
                        ItemStack remainder = input.getItem().getCraftingRemainingItem(input);
                        craftSlots.removeItem(i, 1);
                        if (!remainder.isEmpty()) {
                            if (craftSlots.getItem(i).isEmpty()) craftSlots.setItem(i, remainder);
                            else if (!player.getInventory().add(remainder)) player.drop(remainder, false);
                        }
                    }
                }
                ItemStack fuel = sacrifice.getItem(0);
                if (!fuel.isEmpty()) {
                    EnchantmentHelper.setEnchantments(Map.of(), fuel);
                    sacrifice.setChanged();
                }
                spawnCraftParticles(player.level());
                player.level().playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 0.9F, 1.0F);
                player.level().playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.9F, 1.0F);
                player.level().playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 1.05F);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    private ItemStack rollResult(ItemStack stack, int gaz, net.minecraft.util.RandomSource random, RegistryAccess registryAccess) {
        int minDurability, maxDurability, maxEnchantments, levelBudget, minEnchantments;
        if (gaz <= 20) {
            minDurability = 20; maxDurability = 40; maxEnchantments = 0; levelBudget = 0; minEnchantments = 0;
        } else if (gaz <= 40) {
            minDurability = 30; maxDurability = 60; maxEnchantments = 1; levelBudget = 1; minEnchantments = 1;
        } else if (gaz <= 60) {
            minDurability = 40; maxDurability = 80; maxEnchantments = 2; levelBudget = 3; minEnchantments = 0;
        } else if (gaz <= 90) {
            minDurability = 50; maxDurability = 100; maxEnchantments = 3; levelBudget = 5; minEnchantments = 0;
        } else {
            minDurability = 100; maxDurability = 100; maxEnchantments = 4; levelBudget = 8; minEnchantments = 2;
        }
        int durabilityPercent = minDurability + random.nextInt(maxDurability - minDurability + 1);
        if (stack.isDamageableItem()) {
            int remaining = Math.max(1, Math.round(stack.getMaxDamage() * durabilityPercent / 100.0F));
            stack.setDamageValue(Math.max(0, stack.getMaxDamage() - remaining));
        }
        if (maxEnchantments == 0) return stack;

        List<Enchantment> candidates = new ArrayList<>();
        for (Enchantment enchantment : BuiltInRegistries.ENCHANTMENT) {
            if (enchantment.isCurse()) continue;
            if (enchantment.canEnchant(stack) || stack.canApplyAtEnchantingTable(enchantment)) candidates.add(enchantment);
        }
        Map<Enchantment, Integer> chosen = new HashMap<>();
        int count = minEnchantments == maxEnchantments ? minEnchantments
                : minEnchantments + random.nextInt(maxEnchantments - minEnchantments + 1);
        int usedLevels = 0;
        for (int attempt = 0; attempt < 80 && chosen.size() < count && !candidates.isEmpty(); attempt++) {
            Enchantment candidate = candidates.get(random.nextInt(candidates.size()));
            if (chosen.containsKey(candidate)) continue;
            boolean compatible = true;
            for (Enchantment existing : chosen.keySet()) {
                if (!candidate.isCompatibleWith(existing) || !existing.isCompatibleWith(candidate)) { compatible = false; break; }
            }
            if (!compatible) continue;
            int remainingBudget = levelBudget - usedLevels;
            if (remainingBudget <= 0) break;
            int level = 1 + random.nextInt(Math.min(candidate.getMaxLevel(), remainingBudget));
            chosen.put(candidate, level);
            usedLevels += level;
        }
        if (chosen.size() < minEnchantments) {
            for (Enchantment candidate : candidates) {
                if (chosen.size() >= minEnchantments || usedLevels >= levelBudget) break;
                if (!chosen.containsKey(candidate) && candidate.getMaxLevel() >= 1) {
                    boolean compatible = true;
                    for (Enchantment existing : chosen.keySet()) {
                        if (!candidate.isCompatibleWith(existing) || !existing.isCompatibleWith(candidate)) { compatible = false; break; }
                    }
                    if (compatible) { chosen.put(candidate, 1); usedLevels++; }
                }
            }
        }
        EnchantmentHelper.setEnchantments(chosen, stack);
        return stack;
    }

    private void spawnCraftParticles(Level level) {
        if (!(level instanceof ServerLevel server)) return;
        DustParticleOptions turquoise = new DustParticleOptions(new Vector3f(0.08F, 0.92F, 0.88F), 1.15F);
        double cx = pos.getX() + 0.5D, cy = pos.getY() + 1.25D, cz = pos.getZ() + 0.5D;
        for (int i = 0; i < 64; i++) {
            double angle = Math.PI * 2.0D * i / 64.0D;
            double x = Math.cos(angle) * 0.9D, z = Math.sin(angle) * 0.9D;
            server.sendParticles(turquoise, cx + x, cy, cz + z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
        }
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, GranatometMod.MALACHITE_WORKBENCH.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack empty = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return empty;
        ItemStack source = slot.getItem();
        ItemStack copy = source.copy();
        if (index >= 11) {
            if (!EnchantmentHelper.getEnchantments(source).isEmpty() && !slots.get(9).hasItem()) {
                if (!moveItemStackTo(source, 9, 10, false)) return empty;
            } else if (!moveItemStackTo(source, 0, 9, false)) return empty;
        } else if (index != 10) {
            if (!moveItemStackTo(source, 11, slots.size(), true)) return empty;
        } else return empty;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (source.getCount() == copy.getCount()) return empty;
        slot.onTake(player, source);
        return copy;
    }
}
