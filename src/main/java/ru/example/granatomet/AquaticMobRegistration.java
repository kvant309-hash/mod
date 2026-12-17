package ru.example.granatomet;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;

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

}
