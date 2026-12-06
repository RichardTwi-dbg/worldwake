package com.richardtwi.worldwake.ecosystem;

import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Мягкий фильтр natural/chunk спавна. Яйца, ведро, команды, спавнеры — не трогаем.
 */
@EventBusSubscriber(modid = "worldwake")
public final class SpawnPressureHandler {

    private SpawnPressureHandler() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        MobSpawnType type = event.getSpawnType();
        // Игрок / команда / техника — всегда разрешаем
        if (type == MobSpawnType.SPAWN_EGG
                || type == MobSpawnType.BUCKET
                || type == MobSpawnType.COMMAND
                || type == MobSpawnType.SPAWNER
                || type == MobSpawnType.TRIAL_SPAWNER
                || type == MobSpawnType.MOB_SUMMONED
                || type == MobSpawnType.BREEDING
                || type == MobSpawnType.TRIGGERED
                || type == MobSpawnType.CONVERSION) {
            return;
        }

        BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        RegionManager mgr = RegionManager.of(level);
        RegionalData data = mgr.get(mgr.regionAt(pos)).orElse(null);
        if (data == null || data.isProtected()) {
            return;
        }

        float disturbance = data.getDisturbance();
        float anomaly = data.getAnomalyActivity();
        float wildlife = data.getWildlifeActivity();
        float pressure = clamp01(disturbance * 0.6f + anomaly * 0.4f);
        float prey = data.getEcosystem().getPreyPopulation();
        float pred = data.getEcosystem().getPredatorPressure();

        MobCategory category = event.getEntity().getType().getCategory();

        if (category == MobCategory.CREATURE || category == MobCategory.AMBIENT) {
            float cancelChance = pressure * (1.1f - wildlife) * (1.2f - prey);
            // потолок, чтобы не выкосить всё даже в мёртвом регионе
            cancelChance = Math.min(0.75f, cancelChance);
            if (cancelChance > 0.05f && level.random.nextFloat() < cancelChance) {
                event.setSpawnCancelled(true);
            }
        } else if (category == MobCategory.MONSTER) {
            if (pred < 0.2f && pressure < 0.2f && level.random.nextFloat() < 0.12f) {
                event.setSpawnCancelled(true);
            }
        }
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
