package com.richardtwi.worldwake.memory;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = "worldwake")
public final class DecayTicker {

    private DecayTicker() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % ActivityConfig.DECAY_PERIOD_TICKS != 0) return;

        RegionManager mgr = RegionManager.of(level);
        if (mgr.loadedCount() == 0) return;

        long t = level.getGameTime();

        for (RegionId id : mgr.loadedRegions()) {
            RegionalData data = mgr.get(id).orElse(null);
            if (data == null) continue;

            if (data.getDisturbance() > 0f) {
                data.setDisturbance(Math.max(0f, data.getDisturbance() - ActivityConfig.DECAY_DISTURBANCE), t);
            }
            if (data.getPlayerActivity() > 0f) {
                data.setPlayerActivity(Math.max(0f, data.getPlayerActivity() - ActivityConfig.DECAY_PLAYER_ACTIVITY), t);
            }
            if (data.getNoise() > 0f) {
                data.setNoise(Math.max(0f, data.getNoise() - ActivityConfig.DECAY_NOISE), t);
            }
            // anomaly decay/flash → AnomalyDirector
            if (data.getVegetationPressure() > 0f) {
                data.setVegetationPressure(Math.max(0f, data.getVegetationPressure() - ActivityConfig.DECAY_VEGETATION), t);
            }
            if (data.getFamiliarity() > 0f) {
                data.setFamiliarity(Math.max(0f, data.getFamiliarity() - ActivityConfig.DECAY_FAMILIARITY), t);
            }

            float w = data.getWildlifeActivity();
            float target = ActivityConfig.RECOVER_WILDLIFE_TOWARD * (1f - data.getDisturbance() * 0.5f);
            if (Math.abs(w - target) > 0.001f) {
                float next = w + Math.signum(target - w) * ActivityConfig.RECOVER_WILDLIFE_RATE;
                if (w < target) next = Math.min(target, next);
                else next = Math.max(target, next);
                data.setWildlifeActivity(next, t);
            }

            for (ActivityCenter c : data.getCenters()) {
                if (c.strength() > 0f) {
                    c.addStrength(-ActivityConfig.DECAY_CENTER_STRENGTH, t);
                }
            }
            data.pruneWeakCenters(0.02f);
        }

        mgr.markDirty();
    }
}
