package ru.example.granatomet;

import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;

public final class GnomeBastardRegistration {
    private GnomeBastardRegistration() {}

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(GranatometMod.GNOME_BASTARD.get(), GnomeBastardEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        event.register(GranatometMod.GNOME_BASTARD.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> {
                    long time = level.getLevel().getDayTime() % 24000L;
                    boolean night = time >= 13000L && time < 23000L;
                    boolean forest = level.getLevel().getBiome(pos).is(BiomeTags.IS_FOREST);
                    boolean village = level.getLevel().getPoiManager().findAll(
                            poi -> poi.is(PoiTypeTags.VILLAGE), villagePos -> true,
                            pos, 48, PoiManager.Occupancy.ANY).findAny().isPresent();
                    boolean difficultyAllows = level.getLevel().getDifficulty() != Difficulty.PEACEFUL;
                    boolean forestSpawn = forest && Monster.isDarkEnoughToSpawn(level, pos, random);
                    return night && difficultyAllows && (forestSpawn || village);
                }, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
}
