package ru.example.granatomet;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GranatometMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AquaticMobRegistration {
    private AquaticMobRegistration() {}

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GranatometMod.MOZGOEB.get(), MozgoebEntity.createAttributes().build());
        event.put(GranatometMod.SQUIDWARD.get(), SquidwardEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(GranatometMod.MOZGOEB.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getFluidState(pos).is(FluidTags.WATER),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        event.register(GranatometMod.SQUIDWARD.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getFluidState(pos).is(FluidTags.WATER),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void onBiomeLoading(BiomeLoadingEvent event) {
        var name = event.getName();
        if (name == null) return;
        String path = name.getPath();
        if (path.equals("river") || path.equals("frozen_river")) {
            event.getSpawns().addSpawn(net.minecraft.world.entity.MobCategory.WATER_CREATURE,
                    new MobSpawnSettings.SpawnerData(GranatometMod.MOZGOEB.get(), 2, 1, 3));
        }
        if (path.equals("deep_ocean") || path.equals("deep_lukewarm_ocean")
                || path.equals("deep_cold_ocean") || path.equals("deep_frozen_ocean")) {
            event.getSpawns().addSpawn(net.minecraft.world.entity.MobCategory.WATER_CREATURE,
                    new MobSpawnSettings.SpawnerData(GranatometMod.SQUIDWARD.get(), 1, 1, 1));
        }
    }
}
