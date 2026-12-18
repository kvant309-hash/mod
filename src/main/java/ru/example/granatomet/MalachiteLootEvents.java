
package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MalachiteLootEvents {
    private MalachiteLootEvents() {}

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        String path = event.getName().getPath();
        if (!event.getName().getNamespace().equals("minecraft") || !(path.startsWith("chests/") || path.startsWith("archaeology/") || path.equals("gameplay/sniffer_digging"))) return;
        if (path.equals("chests/desert_pyramid") || path.equals("chests/abandoned_mineshaft")) {
            LootPool ancientSteel = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(GranatometMod.DESERT_STEEL.get())
                            .when(LootItemRandomChanceCondition.randomChance(0.005F))).build();
            event.getTable().addPool(ancientSteel);
        }
        if (path.startsWith("archaeology/")) {
            LootPool archaeology = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(GranatometMod.DESERT_STEEL.get())
                            .when(LootItemRandomChanceCondition.randomChance(0.03F))).build();
            event.getTable().addPool(archaeology);
        }
        if (path.equals("gameplay/sniffer_digging")) {
            LootPool sniffed = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(GranatometMod.DESERT_STEEL.get())
                            .when(LootItemRandomChanceCondition.randomChance(0.10F))).build();
            event.getTable().addPool(sniffed);
        }
        if (path.startsWith("chests/") && !path.startsWith("chests/village/") && !path.equals("chests/spawn_bonus_chest")) {
            LootPool strangeLeaves = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(GranatometMod.STRANGE_LEAF_SUSLYARI.get()))
                    .add(LootItem.lootTableItem(GranatometMod.STRANGE_LEAF_SUSLOEMKOST.get()))
                    .add(LootItem.lootTableItem(GranatometMod.STRANGE_LEAF_ASUSLAN.get()))
                    .when(LootItemRandomChanceCondition.randomChance(0.04F)).build();
            event.getTable().addPool(strangeLeaves);
        }
        if (path.startsWith("chests/")) {
            LootPool pool = LootPool.lootPool()
                    .setRolls(ConstantValue.exactly(1.0F))
                    .add(LootItem.lootTableItem(GranatometMod.SUSLO_BREW.get())
                            .when(LootItemRandomChanceCondition.randomChance(0.30F)))
                    .build();
            event.getTable().addPool(pool);
        }
    }
}
