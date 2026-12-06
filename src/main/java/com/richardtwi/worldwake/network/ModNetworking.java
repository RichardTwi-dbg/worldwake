package com.richardtwi.worldwake.network;

import com.richardtwi.worldwake.WORLDWAKE;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionManager;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = WORLDWAKE.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetworking {

    private ModNetworking() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(WORLDWAKE.MODID).versioned("1");
        registrar.playToClient(
                RegionSnapshotPayload.TYPE,
                RegionSnapshotPayload.STREAM_CODEC,
                RegionSnapshotPayload::handleClient
        );
        registrar.playToClient(
                OpenJournalPayload.TYPE,
                OpenJournalPayload.STREAM_CODEC,
                OpenJournalPayload::handleClient
        );
    }

    public static void sendRegion(ServerPlayer player, RegionId id, RegionalData data) {
        PacketDistributor.sendToPlayer(player, RegionSnapshotPayload.from(id, data));
    }

    public static void syncAround(ServerPlayer player, int regionRadius) {
        ServerLevel level = player.serverLevel();
        RegionManager mgr = RegionManager.of(level);
        RegionId center = mgr.regionAt(player.blockPosition());
        for (int dz = -regionRadius; dz <= regionRadius; dz++) {
            for (int dx = -regionRadius; dx <= regionRadius; dx++) {
                RegionId id = new RegionId(center.dimension(), center.regionX() + dx, center.regionZ() + dz);
                RegionalData data = mgr.getOrCreate(id);
                sendRegion(player, id, data);
            }
        }
    }
}
