package ru.example.granatomet;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public final class CuriosArtifactEvents {
    private static final UUID BASTION_HEALTH_ID = UUID.fromString("5e2e8b81-9a7b-4ad0-9c2a-0f47e2a30101");
    private static final UUID RING_SPEED_ID = UUID.fromString("5e2e8b81-9a7b-4ad0-9c2a-0f47e2a30102");
    private CuriosArtifactEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (!net.minecraftforge.fml.ModList.get().isLoaded("curios")) return;
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            boolean hasBastion = CuriosCompat.hasItem(player, "body", GranatometMod.BASTION.get());
            if (hasBastion && health.getModifier(BASTION_HEALTH_ID) == null) {
                health.addPermanentModifier(new AttributeModifier(BASTION_HEALTH_ID, "Bastion health penalty", -0.5D, AttributeModifier.Operation.MULTIPLY_TOTAL));
                player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
            } else if (!hasBastion && health.getModifier(BASTION_HEALTH_ID) != null) {
                health.removeModifier(BASTION_HEALTH_ID);
            }
        }
        int fatRings = CuriosCompat.countItem(player, "ring", GranatometMod.FAT_SORCERER_RING.get());
        if (fatRings > 0 && player.tickCount % 20 == 0) {
            for (int i = 0; i < fatRings && player.getHealth() < player.getMaxHealth(); i++) {
                // One ring restores 0.5 hearts (1 health point) per second
                // and pays 5 Suslo for each actual healing pulse.
                if (SusloManager.trySpend(player, 5.0D, ItemStack.EMPTY)) player.heal(1.0F);
                else break;
            }
        }

        AttributeInstance attack = player.getAttribute(Attributes.ATTACK_SPEED);
        if (attack != null) {
            int rings = CuriosCompat.countItem(player, "ring", GranatometMod.QUICK_SORCERER_RING.get());
            AttributeModifier current = attack.getModifier(RING_SPEED_ID);
            double penalty = -0.05D * rings;
            if (current != null && (rings == 0 || Math.abs(current.getAmount() - penalty) > 1.0E-6D))
                attack.removeModifier(RING_SPEED_ID);
            if (rings > 0 && attack.getModifier(RING_SPEED_ID) == null)
                attack.addTransientModifier(new AttributeModifier(RING_SPEED_ID, "Quick sorcerer rings attack penalty", penalty, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide
                || !net.minecraftforge.fml.ModList.get().isLoaded("curios")
                || !CuriosCompat.hasItem(player, "body", GranatometMod.BASTION.get())) return;
        float incoming = event.getAmount();
        if (incoming <= 0.0F) return;
        double available = SusloManager.get(player);
        double absorbed = Math.min(incoming * 0.8D, available / 15.0D);
        if (absorbed > 0.0D && SusloManager.trySpend(player, absorbed * 15.0D, ItemStack.EMPTY))
            event.setAmount((float)Math.max(0.0D, incoming - absorbed));
    }

    @SubscribeEvent
    public static void addArtifactTooltips(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.is(GranatometMod.BASTION.get())) {
            event.getToolTip().add(Component.literal("Снижает максимальное здоровье на 50%.").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.literal("Поглощает до 80% входящего урона за счёт сусла.").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.literal("На каждую единицу поглощённого урона тратится 15 сусла.").withStyle(ChatFormatting.GRAY));
        } else if (stack.is(GranatometMod.QUICK_SORCERER_RING.get())) {
            event.getToolTip().add(Component.literal("Каждое кольцо сокращает перезарядку предметов на 10%.").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.literal("Каждое кольцо снижает скорость атаки на 5%.").withStyle(ChatFormatting.GRAY));
        } else if (stack.is(GranatometMod.FAT_SORCERER_RING.get())) {
            event.getToolTip().add(Component.literal("Восстанавливает 0.5 сердца в секунду.").withStyle(ChatFormatting.GRAY));
            event.getToolTip().add(Component.literal("Каждые 0.5 сердца стоят 5 сусла.").withStyle(ChatFormatting.DARK_GREEN));
        }
    }
}
