package com.richardtwi.worldwake.network;

import com.richardtwi.worldwake.WORLDWAKE;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record OpenJournalPayload(List<String> lines) implements CustomPacketPayload {

    public static final Type<OpenJournalPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "open_journal"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenJournalPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8),
                    OpenJournalPayload::lines,
                    OpenJournalPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(OpenJournalPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            try {
                Class<?> cls = Class.forName("com.richardtwi.worldwake.client.ClientPacketHandlers");
                cls.getMethod("openJournal", List.class).invoke(null, payload.lines());
            } catch (Exception e) {
                WORLDWAKE.LOGGER.warn("Open journal client handler failed: {}", e.toString());
            }
        });
    }
}
