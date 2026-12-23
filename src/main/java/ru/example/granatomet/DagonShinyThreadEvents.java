package ru.example.granatomet;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class DagonShinyThreadEvents {
    private DagonShinyThreadEvents() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        long markedAt = event.getEntity().getPersistentData().getLong("GranatometDagonKillUntil");
        if (markedAt != event.getEntity().level().getGameTime()) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(Items.STRING)) {
                drop.setItem(new ItemStack(GranatometMod.SHINY_THREAD.get(), stack.getCount()));
            }
        }
    }
}
