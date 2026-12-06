package com.richardtwi.worldwake.trace;

import com.richardtwi.worldwake.core.WorldWakeConstants;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import com.richardtwi.worldwake.sound.WorldWakeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Следы края:
 *  - не в каждом регионе автоматически при загрузке;
 *  - только если у кого-то на сервере playtime >= порога;
 *  - только вне радиуса видимости игроков;
 *  - только на твёрдой земле.
 */
@EventBusSubscriber(modid = "worldwake")
public final class TraceManager {

    private TraceManager() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % WorldWakeConstants.TRACE_PERIOD_TICKS != 0) return;

        if (!anyPlayerReady(level)) return;

        RegionManager mgr = RegionManager.of(level);
        // обрабатываем ограниченное число регионов за тик
        int budget = 3;
        for (RegionId id : mgr.loadedRegions()) {
            if (budget-- <= 0) break;
            RegionalData data = mgr.get(id).orElse(null);
            if (data == null || data.isProtected()) continue;
            tryUpdate(level, id, data, mgr);
        }
    }

    private static boolean anyPlayerReady(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (playTicks(p) >= WorldWakeConstants.PLAYTIME_TRACE_UNLOCK_TICKS) {
                return true;
            }
        }
        return false;
    }

    public static int playTicks(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME));
    }

    public static boolean isPlayerReady(ServerPlayer player) {
        return playTicks(player) >= WorldWakeConstants.PLAYTIME_TRACE_UNLOCK_TICKS;
    }

    private static boolean farFromPlayers(ServerLevel level, BlockPos pos) {
        double min = WorldWakeConstants.TRACE_MIN_PLAYER_DISTANCE;
        double minSq = min * min;
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < minSq) {
                return false;
            }
        }
        return true;
    }

    private static void tryUpdate(ServerLevel level, RegionId id, RegionalData data, RegionManager mgr) {
        var eco = data.getEcosystem();
        TraceKind desired = TraceKind.fromRegion(
                data.getDisturbance(),
                data.getAnomalyActivity(),
                data.getWildlifeActivity(),
                eco.getRecoveryProgress(),
                eco.getPreyPopulation()
        );

        // не ставим «пустые» и слабые LIVING везде — только если есть выраженное состояние
        if (desired == TraceKind.NONE) {
            if (data.hasTracePos()) {
                // след можно оставить или убрать мягко — пока оставляем
            }
            return;
        }

        // LIVING только при уверенном recovery, не на старте мира
        if (desired == TraceKind.LIVING && eco.getRecoveryProgress() < 0.5f
                && data.getDisturbance() < 0.15f && data.getAnomalyActivity() < 0.15f) {
            return; // «всё спокойно» — не спамим красивыми тотемами
        }

        if (desired == data.getTraceKind() && data.hasTracePos()) {
            return;
        }

        int x = id.minBlockX() + 128 + ((id.regionX() * 17) % 24 - 12);
        int z = id.minBlockZ() + 128 + ((id.regionZ() * 31) % 24 - 12);
        BlockPos ground = TracePlacement.findSolidSurface(level, x, z);
        if (ground == null) return;
        if (!farFromPlayers(level, ground)) return;

        if (data.hasTracePos()) {
            TracePlacement.clearFootprint(level, data.getTracePos());
        }

        if (!TracePlacement.place(level, ground, desired)) return;

        data.setTrace(desired, ground.above());
        mgr.markDirty();

        // тихий звук тем, кто относительно близко, но не в упор
        for (ServerPlayer p : level.players()) {
            double d = p.distanceToSqr(ground.getX(), ground.getY(), ground.getZ());
            if (d < 96 * 96 && d > 24 * 24) {
                WorldWakeSounds.playTraceWhisper(p, ground);
            }
        }
    }

    public static void forceHere(ServerLevel level, BlockPos playerPos) {
        RegionManager mgr = RegionManager.of(level);
        RegionId id = mgr.regionAt(playerPos);
        RegionalData data = mgr.getOrCreate(id);
        // force: ищем поверхность далеко от игрока в том же регионе
        for (int attempt = 0; attempt < 12; attempt++) {
            int x = id.minBlockX() + 16 + level.random.nextInt(224);
            int z = id.minBlockZ() + 16 + level.random.nextInt(224);
            BlockPos ground = TracePlacement.findSolidSurface(level, x, z);
            if (ground == null) continue;
            if (!farFromPlayers(level, ground) && attempt < 10) continue;

            TraceKind desired = TraceKind.fromRegion(
                    data.getDisturbance(), data.getAnomalyActivity(),
                    data.getWildlifeActivity(), data.getEcosystem().getRecoveryProgress(),
                    data.getEcosystem().getPreyPopulation()
            );
            if (desired == TraceKind.NONE) desired = TraceKind.SCAR;

            if (data.hasTracePos()) TracePlacement.clearFootprint(level, data.getTracePos());
            if (TracePlacement.place(level, ground, desired)) {
                data.setTrace(desired, ground.above());
                mgr.markDirty();
            }
            return;
        }
    }
}
