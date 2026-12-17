package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Method;
import java.util.*;

final class CuriosCompat {
    private CuriosCompat() {}
    private static Object handler(LivingEntity entity) {
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Object lazy = api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, entity);
            Object optional = lazy.getClass().getMethod("resolve").invoke(lazy);
            return ((Optional<?>) optional).orElse(null);
        } catch (Throwable ignored) { return null; }
    }
    static boolean hasItem(LivingEntity entity, String slot, net.minecraft.world.item.Item item) {
        Object root = handler(entity);
        if (root == null) return false;
        try {
            Object optional = root.getClass().getMethod("getStacksHandler", String.class).invoke(root, slot);
            Object stacksHandler = ((Optional<?>) optional).orElse(null);
            if (stacksHandler == null) return false;
            Object stacks = stacksHandler.getClass().getMethod("getStacks").invoke(stacksHandler);
            int slots = (int) stacks.getClass().getMethod("getSlots").invoke(stacks);
            for (int i = 0; i < slots; i++) {
                ItemStack stack = (ItemStack) stacks.getClass().getMethod("getStackInSlot", int.class).invoke(stacks, i);
                if (stack.is(item)) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }
    static List<CompoundTag> saveAll(LivingEntity entity) {
        List<CompoundTag> result = new ArrayList<>();
        Object root = handler(entity);
        if (root == null) return result;
        try {
            Object curios = root.getClass().getMethod("getCurios").invoke(root);
            if (!(curios instanceof Map<?, ?> map)) return result;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String identifier = String.valueOf(entry.getKey());
                Object stacksHandler = entry.getValue();
                Object stacks = stacksHandler.getClass().getMethod("getStacks").invoke(stacksHandler);
                int slots = (int) stacks.getClass().getMethod("getSlots").invoke(stacks);
                for (int i = 0; i < slots; i++) {
                    ItemStack stack = (ItemStack) stacks.getClass().getMethod("getStackInSlot", int.class).invoke(stacks, i);
                    if (!stack.isEmpty()) {
                        CompoundTag tag = new CompoundTag();
                        tag.putString("Identifier", identifier);
                        tag.putInt("Slot", i);
                        tag.put("Stack", stack.save(new CompoundTag()));
                        result.add(tag);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return result;
    }
    static void restore(LivingEntity entity, List<CompoundTag> saved) {
        Object root = handler(entity);
        if (root == null) return;
        for (CompoundTag tag : saved) try {
            Object optional = root.getClass().getMethod("getStacksHandler", String.class).invoke(root, tag.getString("Identifier"));
            Object stacksHandler = ((Optional<?>) optional).orElse(null);
            if (stacksHandler == null) continue;
            Object stacks = stacksHandler.getClass().getMethod("getStacks").invoke(stacksHandler);
            int slot = tag.getInt("Slot");
            int slots = (int) stacks.getClass().getMethod("getSlots").invoke(stacks);
            if (slot >= 0 && slot < slots) {
                ItemStack stack = ItemStack.of(tag.getCompound("Stack"));
                stacks.getClass().getMethod("setStackInSlot", int.class, ItemStack.class).invoke(stacks, slot, stack);
            }
        } catch (Throwable ignored) {}
    }
}
