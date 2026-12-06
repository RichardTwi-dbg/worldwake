package com.richardtwi.worldwake.core;

public final class WorldWakeConstants {
    private WorldWakeConstants() {}

    public static final int REGION_SIZE_BLOCKS = 256;
    public static final int MEMORY_SCHEMA_VERSION = 2;

    /** Имя файла SavedData: <world>/data/worldwake_memory.dat */
    public static final String MEMORY_DATA_NAME = "worldwake_memory";

    /** 0.5 часа в тиках (20 tps). До этого следы и часть discovery не активны. */
    public static final int PLAYTIME_TRACE_UNLOCK_TICKS = 36_000;

    /** Минимальная дистанция от любого игрока до постановки следа (блоки). */
    public static final double TRACE_MIN_PLAYER_DISTANCE = 48.0;

    /** Период попыток обновить следы. */
    public static final int TRACE_PERIOD_TICKS = 400;
}