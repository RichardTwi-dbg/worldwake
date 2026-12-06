package com.richardtwi.worldwake.memory;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Отдельная логика anomaly:
 *  - медленное затухание (медленнее disturbance)
 *  - редкие «вспышки» в регионах с уже ненулевой аномалией / высоким disturbance
 */
@EventBusSubscriber(modid = "worldwake")
public final class AnomalyDirector {

    public static final int PERIOD_TICKS = 200; // ~10с
    public static final float DECAY = 0.0025f;
    public static final float FLASH_CHANCE = 0.04f; // за проход на регион
    public static final float FLASH_AMOUNT = 0.08f;

    private AnomalyDirector() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % PERIOD_TICKS != 0) return;

        RegionManager mgr = RegionManager.of(level);
        if (mgr.loadedCount() == 0) return;
        long t = level.getGameTime();
        boolean dirty = false;

        for (RegionId id : mgr.loadedRegions()) {
            RegionalData data = mgr.get(id).orElse(null);
            if (data == null || data.isProtected()) continue;

            float a = data.getAnomalyActivity();

            // отдельное медленное затухание anomaly
            if (a > 0f) {
                data.setAnomalyActivity(Math.max(0f, a - DECAY), t);
                a = data.getAnomalyActivity();
                dirty = true;
            }

            // вспышка: чаще если disturbance высок
            float chance = FLASH_CHANCE * (0.3f + data.getDisturbance() * 0.7f);
            if (a > 0.05f || data.getDisturbance() > 0.4f) {
                if (level.random.nextFloat() < chance) {
                    data.setAnomalyActivity(Math.min(1f, a + FLASH_AMOUNT), t);
                    dirty = true;
                }
            }
        }

        if (dirty) mgr.markDirty();
    }
}
