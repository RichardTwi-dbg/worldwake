package com.richardtwi.worldwake.memory;

/**
 * Тонкие коэффициенты накопления / затухания.
 * Позже можно вынести в ModConfig.
 */
public final class ActivityConfig {
    private ActivityConfig() {}

    // --- накопление ---
    public static final float BREAK_CENTER = 0.012f;
    public static final float BREAK_PLAYER_ACTIVITY = 0.008f;
    public static final float BREAK_DISTURBANCE = 0.010f;
    public static final float BREAK_NOISE = 0.006f;
    public static final float BREAK_VEGETATION = 0.015f; // листва/брёвна сильнее

    public static final float PLACE_CENTER = 0.004f;
    public static final float PLACE_PLAYER_ACTIVITY = 0.003f;

    public static final float MOVE_CENTER = 0.0008f;       // за «квант» движения
    public static final float MOVE_PLAYER_ACTIVITY = 0.0005f;
    public static final float MOVE_NOISE = 0.0004f;
    public static final double MOVE_THRESHOLD_SQ = 4.0;    // блоков² между сэмплами

    // --- затухание (за один decay-pass) ---
    public static final float DECAY_DISTURBANCE = 0.004f;
    public static final float DECAY_PLAYER_ACTIVITY = 0.006f;
    public static final float DECAY_NOISE = 0.010f;
    public static final float DECAY_ANOMALY = 0.003f;
    public static final float DECAY_CENTER_STRENGTH = 0.005f;
    public static final float DECAY_VEGETATION = 0.003f;

    // --- восстановление ---
    public static final float RECOVER_WILDLIFE_TOWARD = 0.5f;
    public static final float RECOVER_WILDLIFE_RATE = 0.004f;
    /** familiarity падает медленно без игрока */
    public static final float DECAY_FAMILIARITY = 0.002f;

    public static final int DECAY_PERIOD_TICKS = 100; // ~5 сек
}
