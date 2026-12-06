package com.richardtwi.worldwake.memory;

import com.richardtwi.worldwake.debug.ClientRegionCache;
import com.richardtwi.worldwake.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = "worldwake")
public final class PlayerActivityTracker {

    private static final Map<UUID, BlockPos> LAST_SAMPLE = new ConcurrentHashMap<>();

    /** Радиус защиты спавна в блоках — «обустроенная» природа не копится как дикая травма. */
    public static final int SPAWN_GUARD_RADIUS = 128;

    private PlayerActivityTracker() {}

    private static boolean shouldIgnore(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (player.isSpectator()) return true;
        if (player.gameMode.getGameModeForPlayer() == GameType.CREATIVE) return true;
        // защита вокруг world spawn (overworld)
        if (level.dimension() == ServerLevel.OVERWORLD) {
            BlockPos spawn = level.getSharedSpawnPos();
            int dx = pos.getX() - spawn.getX();
            int dz = pos.getZ() - spawn.getZ();
            if (dx * dx + dz * dz <= SPAWN_GUARD_RADIUS * SPAWN_GUARD_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static void push(ServerPlayer player, RegionId id, RegionalData data) {
        // сеть + локальный кэш (SP)
        ModNetworking.sendRegion(player, id, data);
        ClientRegionCache.put(id, data);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        if (shouldIgnore(player, level, pos)) return;

        BlockState state = event.getState();
        RegionManager mgr = RegionManager.of(level);
        RegionId id = mgr.regionAt(pos);
        RegionalData data = mgr.getOrCreate(id);
        if (data.isProtected()) return;
        long t = level.getGameTime();

        float veg = state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS)
                ? ActivityConfig.BREAK_VEGETATION : 0f;

        data.addCenterStrength(pos.getX() >> 4, pos.getZ() >> 4, ActivityConfig.BREAK_CENTER, t);
        data.addPlayerActivity(ActivityConfig.BREAK_PLAYER_ACTIVITY, t);
        data.addDisturbance(ActivityConfig.BREAK_DISTURBANCE + veg * 0.5f, t);
        data.setNoise(Math.min(1f, data.getNoise() + ActivityConfig.BREAK_NOISE), t);
        if (veg > 0f) {
            data.setVegetationPressure(Math.min(1f, data.getVegetationPressure() + veg), t);
        }
        data.setFamiliarity(Math.min(1f, data.getFamiliarity() + 0.004f), t);
        mgr.markDirty();
        push(player, id, data);
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        if (shouldIgnore(player, level, pos)) return;

        RegionManager mgr = RegionManager.of(level);
        RegionId id = mgr.regionAt(pos);
        RegionalData data = mgr.getOrCreate(id);
        if (data.isProtected()) return;
        long t = level.getGameTime();

        data.addCenterStrength(pos.getX() >> 4, pos.getZ() >> 4, ActivityConfig.PLACE_CENTER, t);
        data.addPlayerActivity(ActivityConfig.PLACE_PLAYER_ACTIVITY, t);
        data.setFamiliarity(Math.min(1f, data.getFamiliarity() + 0.002f), t);
        mgr.markDirty();
        push(player, id, data);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        if (level.getGameTime() % 20 != 0) return;

        BlockPos pos = player.blockPosition();
        if (shouldIgnore(player, level, pos)) return;

        UUID uuid = player.getUUID();
        BlockPos last = LAST_SAMPLE.get(uuid);
        if (last != null) {
            double dx = pos.getX() - last.getX();
            double dz = pos.getZ() - last.getZ();
            if (dx * dx + dz * dz < ActivityConfig.MOVE_THRESHOLD_SQ) return;
        }
        LAST_SAMPLE.put(uuid, pos.immutable());

        RegionManager mgr = RegionManager.of(level);
        RegionId id = mgr.regionAt(pos);
        RegionalData data = mgr.getOrCreate(id);
        if (data.isProtected()) return;
        long t = level.getGameTime();

        data.addCenterStrength(pos.getX() >> 4, pos.getZ() >> 4, ActivityConfig.MOVE_CENTER, t);
        data.addPlayerActivity(ActivityConfig.MOVE_PLAYER_ACTIVITY, t);
        data.setNoise(Math.min(1f, data.getNoise() + ActivityConfig.MOVE_NOISE), t);
        data.setFamiliarity(Math.min(1f, data.getFamiliarity() + 0.001f), t);
        mgr.markDirty();
        push(player, id, data);
    }
}
