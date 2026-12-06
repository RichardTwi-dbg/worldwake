package com.richardtwi.worldwake.debug;

import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Debug-пресеты региона для быстрой проверки мира.
 */
public final class RegionPresets {

    private RegionPresets() {}

    public static String apply(ServerLevel level, BlockPos pos, String name) {
        RegionManager mgr = RegionManager.of(level);
        RegionId id = mgr.regionAt(pos);
        RegionalData d = mgr.getOrCreate(id);
        long t = level.getGameTime();
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;

        switch (name.toLowerCase()) {
            case "calm", "pristine", "clean" -> {
                d.setDisturbance(0f, t);
                d.setPlayerActivity(0f, t);
                d.setVegetationPressure(0f, t);
                d.setWildlifeActivity(0.7f, t);
                d.setNoise(0f, t);
                d.setFamiliarity(0f, t);
                d.setAnomalyActivity(0f, t);
                d.pruneWeakCenters(1f); // убрать все
            }
            case "settled", "village" -> {
                d.setDisturbance(0.25f, t);
                d.setPlayerActivity(0.4f, t);
                d.setVegetationPressure(0.2f, t);
                d.setWildlifeActivity(0.45f, t);
                d.setNoise(0.3f, t);
                d.setFamiliarity(0.5f, t);
                d.setAnomalyActivity(0.05f, t);
                d.setCenterStrength(cx, cz, 0.35f, t);
            }
            case "disturbed", "logged" -> {
                d.setDisturbance(0.65f, t);
                d.setPlayerActivity(0.55f, t);
                d.setVegetationPressure(0.7f, t);
                d.setWildlifeActivity(0.25f, t);
                d.setNoise(0.5f, t);
                d.setFamiliarity(0.4f, t);
                d.setAnomalyActivity(0.15f, t);
                d.setCenterStrength(cx, cz, 0.7f, t);
            }
            case "anomaly", "wrong" -> {
                d.setDisturbance(0.5f, t);
                d.setPlayerActivity(0.2f, t);
                d.setVegetationPressure(0.35f, t);
                d.setWildlifeActivity(0.15f, t);
                d.setNoise(0.6f, t);
                d.setFamiliarity(0.1f, t);
                d.setAnomalyActivity(0.9f, t);
                d.setCenterStrength(cx, cz, 0.85f, t);
            }
            case "dead", "wasteland" -> {
                d.setDisturbance(0.9f, t);
                d.setPlayerActivity(0.7f, t);
                d.setVegetationPressure(0.95f, t);
                d.setWildlifeActivity(0.05f, t);
                d.setNoise(0.4f, t);
                d.setFamiliarity(0.6f, t);
                d.setAnomalyActivity(0.55f, t);
                d.setCenterStrength(cx, cz, 1.0f, t);
            }
            case "border" -> {
                // center у края региона — для теста bleed
                int local = 0; // chunk near edge
                int edgeChunkX = (id.minBlockX() >> 4);
                int edgeChunkZ = (id.minBlockZ() >> 4) + 8;
                d.setDisturbance(0.8f, t);
                d.setAnomalyActivity(0.75f, t);
                d.setNoise(0.5f, t);
                d.setWildlifeActivity(0.2f, t);
                d.setCenterStrength(edgeChunkX, edgeChunkZ, 0.95f, t);
            }
            default -> {
                return null;
            }
        }
        mgr.markDirty();
        return id.toDebugString() + " preset=" + name.toLowerCase();
    }

    public static String list() {
        return "calm | settled | disturbed | anomaly | dead | border";
    }
}
