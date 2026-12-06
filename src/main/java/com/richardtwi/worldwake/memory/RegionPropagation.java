package com.richardtwi.worldwake.memory;

import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * Межрегиональный bleed с жёстким потолком у соседа.
 *
 * Сосед НИКОГДА не получает полное значение источника.
 * ceiling = source * distanceFactor (* edgeBoost ограничено).
 * За проход двигаемся к ceiling, а не копируем source.
 */
public final class RegionPropagation {

    /** Ортогональный сосед: максимум 45% от источника. */
    public static final float CEILING_ORTHOGONAL = 0.45f;
    /** Диагональный: 25%. */
    public static final float CEILING_DIAGONAL = 0.25f;

    /** Скорость подтягивания к потолку за один pass. */
    public static final float APPROACH_RATE = 0.12f;

    public static final float MIN_SOURCE = 0.08f;

    private RegionPropagation() {}

    public static void runPass(ServerLevel level) {
        RegionManager mgr = RegionManager.of(level);
        List<RegionId> ids = new ArrayList<>(mgr.loadedRegions());
        if (ids.isEmpty()) return;

        long time = level.getGameTime();
        boolean dirty = false;

        for (RegionId srcId : ids) {
            RegionalData src = mgr.get(srcId).orElse(null);
            if (src == null || src.isProtected()) continue;

            float d = src.getDisturbance();
            float a = src.getAnomalyActivity();
            float n = src.getNoise();
            float p = src.getPlayerActivity();

            if (d < MIN_SOURCE && a < MIN_SOURCE && n < MIN_SOURCE && p < MIN_SOURCE) {
                continue;
            }

            float edge = edgeProximityBoost(src); // 0..0.75

            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dz == 0) continue;
                    boolean diag = dx != 0 && dz != 0;
                    float baseCeiling = diag ? CEILING_DIAGONAL : CEILING_ORTHOGONAL;
                    // edge boost слегка поднимает потолок, но не выше 0.6 / 0.35
                    float ceilingFactor = Math.min(diag ? 0.35f : 0.60f, baseCeiling * (1f + edge * 0.35f));

                    RegionId dstId = new RegionId(srcId.dimension(), srcId.regionX() + dx, srcId.regionZ() + dz);
                    RegionalData dst = mgr.get(dstId).orElse(null);
                    // не создаём пустые регионы только ради bleed — только если уже есть
                    // или источник очень горячий
                    if (dst == null) {
                        float heat = Math.max(Math.max(d, a), Math.max(n, p));
                        if (heat < 0.35f) continue;
                        dst = mgr.getOrCreate(dstId);
                    }
                    if (dst.isProtected()) continue;

                    dirty |= approach(dst, d, ceilingFactor, time, Param.DISTURBANCE);
                    dirty |= approach(dst, a, ceilingFactor, time, Param.ANOMALY);
                    dirty |= approach(dst, n, ceilingFactor * 0.9f, time, Param.NOISE);
                    dirty |= approach(dst, p, ceilingFactor * 0.5f, time, Param.PLAYER);
                }
            }
        }

        if (dirty) {
            mgr.markDirty();
        }
    }

    private enum Param { DISTURBANCE, ANOMALY, NOISE, PLAYER }

    /**
     * Подтянуть dst к min(текущий_dst, source * ceilingFactor), только вверх.
     * Не копирует source целиком.
     */
    private static boolean approach(RegionalData dst, float source, float ceilingFactor, long time, Param param) {
        if (source < MIN_SOURCE) return false;
        float ceiling = source * ceilingFactor;
        float cur = switch (param) {
            case DISTURBANCE -> dst.getDisturbance();
            case ANOMALY -> dst.getAnomalyActivity();
            case NOISE -> dst.getNoise();
            case PLAYER -> dst.getPlayerActivity();
        };
        if (cur >= ceiling - 1e-4f) return false;

        float next = cur + (ceiling - cur) * APPROACH_RATE;
        if (next > ceiling) next = ceiling;
        if (next <= cur + 1e-5f) return false;

        switch (param) {
            case DISTURBANCE -> dst.setDisturbance(next, time);
            case ANOMALY -> dst.setAnomalyActivity(next, time);
            case NOISE -> dst.setNoise(next, time);
            case PLAYER -> dst.setPlayerActivity(next, time);
        }
        return true;
    }

    private static float edgeProximityBoost(RegionalData data) {
        if (data.centerCount() == 0) return 0f;
        int sizeChunks = 16;
        float best = 0f;
        for (ActivityCenter c : data.getCenters()) {
            int localX = Math.floorMod(c.chunkX(), sizeChunks);
            int localZ = Math.floorMod(c.chunkZ(), sizeChunks);
            int distEdge = Math.min(
                    Math.min(localX, sizeChunks - 1 - localX),
                    Math.min(localZ, sizeChunks - 1 - localZ)
            );
            float proximity = 1f - (distEdge / 7.5f);
            proximity = Math.max(0f, Math.min(1f, proximity));
            float weighted = proximity * c.strength();
            if (weighted > best) best = weighted;
        }
        return best * 0.75f;
    }
}
