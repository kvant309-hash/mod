package ru.example.granatomet;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class MeatMountainLoot {
    private static final ResourceLocation BASTION = new ResourceLocation("minecraft", "chests/bastion_treasure");
    private static final ResourceLocation FORTRESS = new ResourceLocation("minecraft", "chests/nether_bridge");
    private MeatMountainLoot() {}
    @SubscribeEvent public static void onLoot(LootTableLoadEvent event) {
        if (!event.getName().equals(BASTION) && !event.getName().equals(FORTRESS)) return;

        LootItem.Builder enchantedBook = LootItem.lootTableItem(net.minecraft.world.item.Items.ENCHANTED_BOOK)
                .setWeight(1)
                .when(LootItemRandomChanceCondition.randomChance(0.025F))
                .apply(new SetEnchantmentsFunction.Builder(false)
                        .withEnchantment(GranatometMod.MEAT_MOUNTAIN.get(), UniformGenerator.between(1.0F, 4.0F)));

        event.getTable().addPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(enchantedBook)
                .build());
    }
}
