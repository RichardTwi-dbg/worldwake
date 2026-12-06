package com.richardtwi.worldwake.network;

import com.richardtwi.worldwake.WORLDWAKE;
import com.richardtwi.worldwake.debug.ClientRegionCache;
import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionalData;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server → Client: снимок одного региона для debug HUD / map.
 */
public record RegionSnapshotPayload(
        ResourceLocation dimension,
        int regionX,
        int regionZ,
        float disturbance,
        float playerActivity,
        float vegetationPressure,
        float wildlifeActivity,
        float noise,
        float familiarity,
        float anomalyActivity,
        List<CenterEntry> centers
) implements CustomPacketPayload {

    public record CenterEntry(int chunkX, int chunkZ, float strength) {}

    public static final CustomPacketPayload.Type<RegionSnapshotPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "region_snapshot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RegionSnapshotPayload> STREAM_CODEC =
            StreamCodec.of(RegionSnapshotPayload::encode, RegionSnapshotPayload::decode);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static RegionSnapshotPayload from(RegionId id, RegionalData data) {
        List<CenterEntry> list = new ArrayList<>();
        for (ActivityCenter c : data.getCenters()) {
            list.add(new CenterEntry(c.chunkX(), c.chunkZ(), c.strength()));
        }
        return new RegionSnapshotPayload(
                id.dimension().location(),
                id.regionX(),
                id.regionZ(),
                data.getDisturbance(),
                data.getPlayerActivity(),
                data.getVegetationPressure(),
                data.getWildlifeActivity(),
                data.getNoise(),
                data.getFamiliarity(),
                data.getAnomalyActivity(),
                list
        );
    }

    private static void encode(RegistryFriendlyByteBuf buf, RegionSnapshotPayload p) {
        buf.writeResourceLocation(p.dimension);
        buf.writeVarInt(p.regionX);
        buf.writeVarInt(p.regionZ);
        buf.writeFloat(p.disturbance);
        buf.writeFloat(p.playerActivity);
        buf.writeFloat(p.vegetationPressure);
        buf.writeFloat(p.wildlifeActivity);
        buf.writeFloat(p.noise);
        buf.writeFloat(p.familiarity);
        buf.writeFloat(p.anomalyActivity);
        buf.writeVarInt(p.centers.size());
        for (CenterEntry c : p.centers) {
            buf.writeVarInt(c.chunkX);
            buf.writeVarInt(c.chunkZ);
            buf.writeFloat(c.strength);
        }
    }

    private static RegionSnapshotPayload decode(RegistryFriendlyByteBuf buf) {
        ResourceLocation dim = buf.readResourceLocation();
        int rx = buf.readVarInt();
        int rz = buf.readVarInt();
        float d = buf.readFloat();
        float pa = buf.readFloat();
        float vp = buf.readFloat();
        float wa = buf.readFloat();
        float n = buf.readFloat();
        float f = buf.readFloat();
        float a = buf.readFloat();
        int count = buf.readVarInt();
        List<CenterEntry> centers = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            centers.add(new CenterEntry(buf.readVarInt(), buf.readVarInt(), buf.readFloat()));
        }
        return new RegionSnapshotPayload(dim, rx, rz, d, pa, vp, wa, n, f, a, centers);
    }

    public static void handleClient(RegionSnapshotPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, payload.dimension);
            RegionId id = new RegionId(dim, payload.regionX, payload.regionZ);

            // Собираем лёгкий RegionalData только для кэша
            RegionalData data = new RegionalData();
            long t = 0L;
            data.setDisturbance(payload.disturbance, t);
            data.setPlayerActivity(payload.playerActivity, t);
            data.setVegetationPressure(payload.vegetationPressure, t);
            data.setWildlifeActivity(payload.wildlifeActivity, t);
            data.setNoise(payload.noise, t);
            data.setFamiliarity(payload.familiarity, t);
            data.setAnomalyActivity(payload.anomalyActivity, t);
            for (CenterEntry c : payload.centers) {
                data.setCenterStrength(c.chunkX, c.chunkZ, c.strength, t);
            }
            ClientRegionCache.put(id, data);
        });
    }
}
