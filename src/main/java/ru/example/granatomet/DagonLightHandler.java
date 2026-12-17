package ru.example.granatomet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID)
public class DagonLightHandler {
    private static final Map<ServerLevel, Map<BlockPos, Integer>> LIGHTS = new WeakHashMap<>();
    public static void add(ServerLevel level, BlockPos pos, int ticks) {
        LIGHTS.computeIfAbsent(level, key -> new HashMap<>()).put(pos.immutable(), ticks);
    }
    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Map<BlockPos, Integer> lights = LIGHTS.get(level);
        if (lights == null) return;
        Iterator<Map.Entry<BlockPos, Integer>> it = lights.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Integer> entry = it.next();
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                if (level.getBlockState(entry.getKey()).is(Blocks.LIGHT)) level.removeBlock(entry.getKey(), false);
                it.remove();
            } else entry.setValue(remaining);
        }
        if (lights.isEmpty()) LIGHTS.remove(level);
    }
}
