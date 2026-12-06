package com.richardtwi.worldwake.discovery;

import com.richardtwi.worldwake.core.WorldWakeConstants;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import com.richardtwi.worldwake.sound.WorldWakeSounds;
import com.richardtwi.worldwake.text.MessagePool;
import com.richardtwi.worldwake.trace.TraceManager;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "worldwake")
public final class DiscoveryTracker {

    private DiscoveryTracker() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.tickCount % 100 != 0) return;

        // До порога времени — никаких «откровений о мире»
        if (!TraceManager.isPlayerReady(player)) return;

        RegionManager mgr = RegionManager.of(player.serverLevel());
        RegionalData data = mgr.get(mgr.regionAt(player.blockPosition())).orElse(null);
        if (data == null) return;

        // Нужно осмысленное состояние региона, не «дефолт при спавне»
        float signal = data.getDisturbance() + data.getAnomalyActivity() + data.getNoise()
                + data.getPlayerActivity() * 0.5f;
        if (signal < 0.2f && data.centerCount() == 0) return;

        PlayerDiscoveryData disc = PlayerDiscoveryData.get(player.serverLevel());
        var random = player.getRandom();

        float pressure = data.getDisturbance() * 0.5f + data.getAnomalyActivity() * 0.5f;

        if (pressure > 0.35f) {
            tryUnlock(player, disc, DiscoveryKeys.REGION_UNEASY, random);
        }
        if (data.getAnomalyActivity() > 0.55f) {
            tryUnlock(player, disc, DiscoveryKeys.REGION_ANOMALY, random);
        }
        if (data.getDisturbance() > 0.75f && data.getWildlifeActivity() < 0.2f) {
            tryUnlock(player, disc, DiscoveryKeys.REGION_DEAD, random);
        }
        if (data.centerCount() > 0 && data.getPlayerActivity() > 0.15f) {
            tryUnlock(player, disc, DiscoveryKeys.FIRST_CENTER, random);
        }

        var eco = data.getEcosystem();
        if (eco.getPreyPopulation() < 0.2f && eco.getMigrationPressure() > 0.45f) {
            tryUnlock(player, disc, DiscoveryKeys.ECO_COLLAPSE, random);
        }
        if (eco.getRecoveryProgress() > 0.55f && data.getDisturbance() < 0.35f && signal > 0.25f) {
            tryUnlock(player, disc, DiscoveryKeys.ECO_RECOVER, random);
        }
    }

    private static void tryUnlock(ServerPlayer player, PlayerDiscoveryData disc, String key,
                                  net.minecraft.util.RandomSource random) {
        if (disc.unlock(player.getUUID(), key)) {
            // сохранить текст в дневник
            String line = MessagePool.compose(key, new java.util.Random(random.nextLong()));
            disc.addJournalEntry(player.getUUID(), key, line);
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(line), false);
            WorldWakeSounds.playDiscovery(player);
        }
    }
}
