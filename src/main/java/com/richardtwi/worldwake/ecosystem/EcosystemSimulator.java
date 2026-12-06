package com.richardtwi.worldwake.ecosystem;

import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Living Ecosystem — редкий серверный шаг.
 *
 * Связывает RegionalData (disturbance, vegetation, anomaly, wildlife)
 * с локальными популяциями, пригодностью, ресурсами и миграцией.
 */
@EventBusSubscriber(modid = "worldwake")
public final class EcosystemSimulator {

    public static final int PERIOD_TICKS = 100; // ~5с

    private EcosystemSimulator() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % PERIOD_TICKS != 0) return;

        RegionManager mgr = RegionManager.of(level);
        if (mgr.loadedCount() == 0) return;

        List<RegionId> ids = new ArrayList<>(mgr.loadedRegions());
        long t = level.getGameTime();

        // 1) локальный шаг для каждого региона
        for (RegionId id : ids) {
            RegionalData data = mgr.get(id).orElse(null);
            if (data == null || data.isProtected()) continue;
            stepLocal(data, t);
        }

        // 2) миграция между соседями (после локального шага)
        for (RegionId id : ids) {
            RegionalData src = mgr.get(id).orElse(null);
            if (src == null || src.isProtected()) continue;
            EcosystemData eco = src.getEcosystem();
            if (eco.getMigrationPressure() < 0.2f || eco.getPreyPopulation() < 0.05f) continue;

            // ищем лучшего соседа
            RegionId best = null;
            float bestScore = score(src);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dz == 0) continue;
                    RegionId nid = new RegionId(id.dimension(), id.regionX() + dx, id.regionZ() + dz);
                    RegionalData nd = mgr.getOrCreate(nid);
                    if (nd.isProtected()) continue;
                    float s = score(nd);
                    if (s > bestScore + 0.05f) {
                        bestScore = s;
                        best = nid;
                    }
                }
            }
            if (best != null) {
                migrate(src, mgr.getOrCreate(best), 0.04f * eco.getMigrationPressure());
            }
        }

        // 3) отразить eco → wildlifeActivity (сводка для спавна/debug)
        for (RegionId id : ids) {
            RegionalData data = mgr.get(id).orElse(null);
            if (data == null) continue;
            EcosystemData eco = data.getEcosystem();
            float wildlife = clamp01(eco.getPreyPopulation() * 0.7f + eco.getHabitatSuitability() * 0.3f);
            data.setWildlifeActivity(wildlife, t);
        }

        mgr.markDirty();
    }

    private static void stepLocal(RegionalData data, long t) {
        EcosystemData eco = data.getEcosystem();

        float disturbance = data.getDisturbance();
        float anomaly = data.getAnomalyActivity();
        float vegPressure = data.getVegetationPressure();
        float noise = data.getNoise();

        // пригодность: падает от disturbance/anomaly/noise, растёт от recovery
        float habTarget = clamp01(
                0.75f
                - disturbance * 0.45f
                - anomaly * 0.25f
                - noise * 0.1f
                + eco.getRecoveryProgress() * 0.2f
        );
        eco.setHabitatSuitability(lerp(eco.getHabitatSuitability(), habTarget, 0.15f));

        // ресурсы: страдают от vegetationPressure и disturbance
        float resTarget = clamp01(
                0.7f
                - vegPressure * 0.4f
                - disturbance * 0.25f
                + eco.getRecoveryProgress() * 0.25f
        );
        eco.setResourceAvailability(lerp(eco.getResourceAvailability(), resTarget, 0.12f));

        // добыча (мирные): растёт при hab+res, падает от pred и disturbance
        float preyDelta =
                (eco.getHabitatSuitability() * 0.02f)
                + (eco.getResourceAvailability() * 0.02f)
                - (eco.getPredatorPressure() * 0.025f)
                - (disturbance * 0.03f)
                - (anomaly * 0.02f);
        eco.setPreyPopulation(eco.getPreyPopulation() + preyDelta);

        // хищное давление: растёт если есть добыча и disturbance (хаос), падает без добычи
        float predDelta =
                (eco.getPreyPopulation() * 0.015f)
                + (disturbance * 0.01f)
                - ((1f - eco.getPreyPopulation()) * 0.02f);
        eco.setPredatorPressure(eco.getPredatorPressure() + predDelta);

        // миграция: хочет уйти если плохо
        float stress = disturbance * 0.4f + anomaly * 0.3f
                + (1f - eco.getHabitatSuitability()) * 0.2f
                + (1f - eco.getResourceAvailability()) * 0.1f;
        eco.setMigrationPressure(lerp(eco.getMigrationPressure(), stress, 0.2f));

        // восстановление среды: растёт если disturbance/noise низкие
        if (disturbance < 0.35f && noise < 0.3f && anomaly < 0.3f) {
            eco.setRecoveryProgress(eco.getRecoveryProgress() + 0.012f);
            // слабое снижение vegetation pressure
            if (vegPressure > 0f) {
                data.setVegetationPressure(Math.max(0f, vegPressure - 0.008f), t);
            }
        } else {
            eco.setRecoveryProgress(Math.max(0f, eco.getRecoveryProgress() - 0.01f));
        }
    }

    private static float score(RegionalData data) {
        EcosystemData e = data.getEcosystem();
        return e.getHabitatSuitability() * 0.4f
                + e.getResourceAvailability() * 0.3f
                + e.getPreyPopulation() * 0.1f
                - data.getDisturbance() * 0.3f
                - data.getAnomalyActivity() * 0.2f;
    }

    private static void migrate(RegionalData from, RegionalData to, float amount) {
        amount = Math.min(amount, from.getEcosystem().getPreyPopulation() * 0.5f);
        if (amount <= 0.001f) return;
        from.getEcosystem().setPreyPopulation(from.getEcosystem().getPreyPopulation() - amount);
        to.getEcosystem().setPreyPopulation(to.getEcosystem().getPreyPopulation() + amount * 0.85f); // потери в пути
        // чуть снижаем migration pressure у источника
        from.getEcosystem().setMigrationPressure(
                Math.max(0f, from.getEcosystem().getMigrationPressure() - 0.05f));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
