package ru.example.granatomet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public final class BurmaldanData extends SavedData {
    private static final String WORLD_ID = "granatomet_world_progress";
    private static final String ORE_ID = "granatomet_burmaldan_ore_progress";
    private boolean infusionUnlocked;
    private final Map<Long, Integer> deathsByOre = new HashMap<>();

    public static BurmaldanData world(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(BurmaldanData::load, BurmaldanData::new, WORLD_ID);
    }

    public static BurmaldanData dimension(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(BurmaldanData::load, BurmaldanData::new, ORE_ID);
    }

    public static BurmaldanData load(CompoundTag tag) {
        BurmaldanData data = new BurmaldanData();
        data.infusionUnlocked = tag.getBoolean("InfusionUnlocked");
        CompoundTag entries = tag.getCompound("OreDeaths");
        for (String key : entries.getAllKeys()) {
            try { data.deathsByOre.put(Long.parseLong(key), entries.getInt(key)); }
            catch (NumberFormatException ignored) {}
        }
        return data;
    }

    public void unlockInfusion() {
        if (!infusionUnlocked) { infusionUnlocked = true; setDirty(); }
    }

    public boolean isInfusionUnlocked() { return infusionUnlocked; }

    public int addDeath(long pos) {
        int count = deathsByOre.getOrDefault(pos, 0) + 1;
        if (count >= 5) deathsByOre.remove(pos); else deathsByOre.put(pos, count);
        setDirty();
        return count;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("InfusionUnlocked", infusionUnlocked);
        CompoundTag entries = new CompoundTag();
        for (Map.Entry<Long, Integer> entry : deathsByOre.entrySet())
            entries.putInt(Long.toString(entry.getKey()), entry.getValue());
        tag.put("OreDeaths", entries);
        return tag;
    }
}
