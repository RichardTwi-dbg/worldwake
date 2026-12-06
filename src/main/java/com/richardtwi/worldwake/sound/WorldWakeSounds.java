package com.richardtwi.worldwake.sound;

import com.richardtwi.worldwake.WORLDWAKE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WorldWakeSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, WORLDWAKE.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> DISCOVERY =
            SOUNDS.register("discovery", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "discovery")));

    public static final DeferredHolder<SoundEvent, SoundEvent> TRACE_WHISPER =
            SOUNDS.register("trace_whisper", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "trace_whisper")));

    public static final DeferredHolder<SoundEvent, SoundEvent> JOURNAL_OPEN =
            SOUNDS.register("journal_open", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(WORLDWAKE.MODID, "journal_open")));

    private WorldWakeSounds() {}

    public static void playDiscovery(ServerPlayer player) {
        player.playNotifySound(DISCOVERY.get(), SoundSource.AMBIENT, 0.7f, 1.0f);
    }

    public static void playTraceWhisper(ServerPlayer player, BlockPos at) {
        player.playNotifySound(TRACE_WHISPER.get(), SoundSource.AMBIENT, 0.35f,
                0.85f + player.getRandom().nextFloat() * 0.2f);
    }

    public static void playJournalOpen(ServerPlayer player) {
        player.playNotifySound(JOURNAL_OPEN.get(), SoundSource.PLAYERS, 0.6f, 1.0f);
    }
}
