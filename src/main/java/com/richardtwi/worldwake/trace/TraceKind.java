package com.richardtwi.worldwake.trace;

/**
 * Тип «следа края» — малая структура, отражающая состояние региона.
 *
 * Концепт: мир оставляет физические отметины. Не данжи, а знаки:
 *  - LIVING  — живой край (мох, цветы, каменная груда)
 *  - SCAR    — вырубка / disturbance (пни, разбитый камень)
 *  - WRONG   — anomaly (искажённый тотем)
 *  - HUSH    — почти мёртвый край (пепел, сухие блоки)
 *  - NONE    — следа ещё нет / снят
 */
public enum TraceKind {
    NONE,
    LIVING,
    SCAR,
    WRONG,
    HUSH;

    public static TraceKind fromRegion(
            float disturbance,
            float anomaly,
            float wildlife,
            float recovery,
            float prey
    ) {
        if (anomaly >= 0.55f) return WRONG;
        if (disturbance >= 0.7f && wildlife < 0.25f) return HUSH;
        if (disturbance >= 0.45f || prey < 0.3f) return SCAR;
        if (recovery >= 0.45f && disturbance < 0.35f && wildlife >= 0.4f) return LIVING;
        if (disturbance < 0.25f && anomaly < 0.2f) return LIVING;
        return NONE;
    }
}
