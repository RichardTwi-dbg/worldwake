package com.richardtwi.worldwake.ecosystem;

import net.minecraft.nbt.CompoundTag;

/**
 * Локальная экосистема региона (живёт рядом с RegionalData).
 * Значения 0..1, кроме population (относительная плотность).
 */
public final class EcosystemData {

    /** Относительная плотность мирных. */
    private float preyPopulation = 0.55f;
    /** Относительная плотность враждебных / хищного давления. */
    private float predatorPressure = 0.25f;
    /** Пригодность среды (укрытия, биом, вода — агрегат). */
    private float habitatSuitability = 0.6f;
    /** Доступность корма / ресурсов. */
    private float resourceAvailability = 0.55f;
    /** Давление к миграции наружу (0 = оседлы, 1 = бегут). */
    private float migrationPressure = 0f;
    /** Восстановление среды (накопительный «heal»). */
    private float recoveryProgress = 0.3f;

    public float getPreyPopulation() { return preyPopulation; }
    public float getPredatorPressure() { return predatorPressure; }
    public float getHabitatSuitability() { return habitatSuitability; }
    public float getResourceAvailability() { return resourceAvailability; }
    public float getMigrationPressure() { return migrationPressure; }
    public float getRecoveryProgress() { return recoveryProgress; }

    public void setPreyPopulation(float v) { preyPopulation = clamp01(v); }
    public void setPredatorPressure(float v) { predatorPressure = clamp01(v); }
    public void setHabitatSuitability(float v) { habitatSuitability = clamp01(v); }
    public void setResourceAvailability(float v) { resourceAvailability = clamp01(v); }
    public void setMigrationPressure(float v) { migrationPressure = clamp01(v); }
    public void setRecoveryProgress(float v) { recoveryProgress = clamp01(v); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("prey", preyPopulation);
        tag.putFloat("pred", predatorPressure);
        tag.putFloat("hab", habitatSuitability);
        tag.putFloat("res", resourceAvailability);
        tag.putFloat("mig", migrationPressure);
        tag.putFloat("rec", recoveryProgress);
        return tag;
    }

    public static EcosystemData load(CompoundTag tag) {
        EcosystemData e = new EcosystemData();
        if (tag == null) return e;
        e.preyPopulation = clamp01(tag.contains("prey") ? tag.getFloat("prey") : 0.55f);
        e.predatorPressure = clamp01(tag.contains("pred") ? tag.getFloat("pred") : 0.25f);
        e.habitatSuitability = clamp01(tag.contains("hab") ? tag.getFloat("hab") : 0.6f);
        e.resourceAvailability = clamp01(tag.contains("res") ? tag.getFloat("res") : 0.55f);
        e.migrationPressure = clamp01(tag.contains("mig") ? tag.getFloat("mig") : 0f);
        e.recoveryProgress = clamp01(tag.contains("rec") ? tag.getFloat("rec") : 0.3f);
        return e;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    @Override
    public String toString() {
        return String.format("eco[prey=%.2f pred=%.2f hab=%.2f res=%.2f mig=%.2f rec=%.2f]",
                preyPopulation, predatorPressure, habitatSuitability,
                resourceAvailability, migrationPressure, recoveryProgress);
    }
}
