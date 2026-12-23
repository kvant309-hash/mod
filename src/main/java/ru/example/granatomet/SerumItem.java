package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

public final class SerumItem extends Item implements SusloEnchantedItem, CooldownEnchantedItem {
    public static final String WAVE_KEY = "SerumWave";
    public static final String AMPLITUDE_KEY = "SerumAmplitude";
    public static final String OCTAVE_KEY = "SerumOctave";
    public static final String UNISON_KEY = "SerumUnison";
    public static final String MUTE_KEY = "SerumMute";

    public SerumItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    public static int getWave(ItemStack stack) {
        return getTag(stack).getInt(WAVE_KEY) == 1 ? 1 : 0;
    }

    public static int getAmplitude(ItemStack stack) {
        return Math.max(1, Math.min(10, getTag(stack).contains(AMPLITUDE_KEY)
                ? getTag(stack).getInt(AMPLITUDE_KEY) : 5));
    }

    public static int getOctave(ItemStack stack) {
        return Math.max(-2, Math.min(2, getTag(stack).getInt(OCTAVE_KEY)));
    }

    public static int getUnison(ItemStack stack) {
        return Math.max(1, Math.min(3, getTag(stack).contains(UNISON_KEY)
                ? getTag(stack).getInt(UNISON_KEY) : 1));
    }

    public static boolean isMuted(ItemStack stack) {
        return getTag(stack).getBoolean(MUTE_KEY);
    }

    public static void setSettings(ItemStack stack, int wave, int amplitude, int octave,
                                   int unison, boolean muted) {
        CompoundTag tag = getTag(stack);
        tag.putInt(WAVE_KEY, wave == 1 ? 1 : 0);
        tag.putInt(AMPLITUDE_KEY, Math.max(1, Math.min(10, amplitude)));
        tag.putInt(OCTAVE_KEY, Math.max(-2, Math.min(2, octave)));
        tag.putInt(UNISON_KEY, Math.max(1, Math.min(3, unison)));
        tag.putBoolean(MUTE_KEY, muted);
    }

    private static CompoundTag getTag(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.contains(AMPLITUDE_KEY)) tag.putInt(AMPLITUDE_KEY, 5);
        if (!tag.contains(UNISON_KEY)) tag.putInt(UNISON_KEY, 1);
        return tag;
    }

    public static int getBaseAttackIntervalTicks(ItemStack stack) {
        int[] intervals = {40, 30, 20, 15, 10};
        return intervals[getOctave(stack) + 2];
    }

    public static double getSusloCostPerSecond(ItemStack stack) {
        double base = getAmplitude(stack) * 5.0D + Math.abs(getOctave(stack)) * 10.0D;
        double multiplier = switch (getUnison(stack)) {
            case 2 -> 1.3D;
            case 3 -> 1.6D;
            default -> 1.0D;
        };
        return base * multiplier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    net.minecraft.client.Minecraft.getInstance().setScreen(new SerumScreen(hand)));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(getWave(stack) == 0 ? "Осциллятор: пила — атака" : "Осциллятор: синус — добыча"));
        tooltip.add(Component.literal("Амплитуда: " + getAmplitude(stack)
                + " | Октава: " + getOctave(stack) + " | Унисон: " + getUnison(stack)));
        tooltip.add(Component.literal(String.format(java.util.Locale.ROOT, "Расход: %.1f сусла/сек.", getSusloCostPerSecond(stack))));
        tooltip.add(Component.literal("ПКМ — настройки; удерживай ЛКМ — излучение"));
    }
}
