package com.richardtwi.worldwake.memory;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Редкий серверный тик для bleed между регионами.
 * Не каждый tick — раз в PERIOD_TICKS.
 */
@EventBusSubscriber(modid = "worldwake")
public final class PropagationTicker {

    /** ~10 секунд при 20 tps */
    public static final int PERIOD_TICKS = 200;

    private PropagationTicker() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % PERIOD_TICKS != 0) {
            return;
        }
        RegionPropagation.runPass(level);
    }
}
