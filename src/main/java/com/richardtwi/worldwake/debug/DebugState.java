package com.richardtwi.worldwake.debug;

/**
 * Client-side состояние debug-визуализации.
 */
public final class DebugState {

    public enum Mode {
        OFF,
        BOUNDARIES,  // рамки регионов
        POINTS,      // activity centers
        MAP,         // heat-карта влияния по чанкам
        BOTH         // границы + точки + map
    }

    private static Mode mode = Mode.OFF;
    private static float opacity = 0.6f;
    private static boolean showLabels = true;
    private static int viewRangeRegions = 3;

    /**
     * Если true — разметка следует за Y игрока (старое поведение).
     * Если false — используется fixedY (привязка к миру).
     */
    private static boolean followPlayerY = false;

    /** Мировая Y-координата плоскости отладки. */
    private static float fixedY = 64f;

    /** Высота столбов границ над fixedY. */
    private static float pillarHeight = 24f;

    private DebugState() {}

    public static Mode getMode() { return mode; }
    public static void setMode(Mode m) { mode = m; }
    public static boolean isEnabled() { return mode != Mode.OFF; }

    public static float getOpacity() { return opacity; }
    public static void setOpacity(float v) {
        opacity = Math.max(0.05f, Math.min(1f, v));
    }

    public static boolean showLabels() { return showLabels; }
    public static void setShowLabels(boolean v) { showLabels = v; }

    public static int getViewRangeRegions() { return viewRangeRegions; }
    public static void setViewRangeRegions(int v) {
        viewRangeRegions = Math.max(1, Math.min(8, v));
    }

    public static boolean isFollowPlayerY() { return followPlayerY; }
    public static void setFollowPlayerY(boolean v) { followPlayerY = v; }

    public static float getFixedY() { return fixedY; }
    public static void setFixedY(float y) { fixedY = y; }

    public static float getPillarHeight() { return pillarHeight; }
    public static void setPillarHeight(float h) {
        pillarHeight = Math.max(4f, Math.min(128f, h));
    }

    /** Y плоскости для отрисовки с учётом follow/fixed. */
    public static float resolveDrawY(double playerY) {
        return followPlayerY ? (float) playerY : fixedY;
    }

    public static void cycleMode() {
        mode = switch (mode) {
            case OFF -> Mode.BOUNDARIES;
            case BOUNDARIES -> Mode.POINTS;
            case POINTS -> Mode.MAP;
            case MAP -> Mode.BOTH;
            case BOTH -> Mode.OFF;
        };
    }

    /**
     * Привязать fixedY к текущей позиции игрока (один раз).
     */
    public static void snapY(double playerY) {
        fixedY = (float) playerY;
        followPlayerY = false;
    }
}
