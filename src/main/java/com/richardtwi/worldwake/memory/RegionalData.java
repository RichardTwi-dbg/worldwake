package com.richardtwi.worldwake.memory;

import com.richardtwi.worldwake.core.WorldWakeConstants;
import com.richardtwi.worldwake.ecosystem.EcosystemData;
import com.richardtwi.worldwake.trace.TraceKind;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

/**
 * Состояние одного региона.
 * Агрегатные float-параметры + список ActivityCenter (главные чанки).
 */
public final class RegionalData {
    private int schemaVersion = WorldWakeConstants.MEMORY_SCHEMA_VERSION;

    private float disturbance;
    private float playerActivity;
    private float vegetationPressure;
    private float wildlifeActivity;
    private float noise;
    private float familiarity;
    private float anomalyActivity;
    private long lastModifiedGameTime;

    private final List<ActivityCenter> centers = new ArrayList<>();
    private boolean protectedRegion;
    private EcosystemData ecosystem = new EcosystemData();
    private TraceKind traceKind = TraceKind.NONE;
    private int traceX, traceY, traceZ;
    private boolean hasTracePos;

    /** Макс. радиус влияния центра в чанках (16 = весь регион 256 блоков). */
    public static final int DEFAULT_INFLUENCE_RADIUS_CHUNKS = 16;

    public RegionalData() {
        this.disturbance = 0.0f;
        this.playerActivity = 0.0f;
        this.vegetationPressure = 0.0f;
        this.wildlifeActivity = 0.5f;
        this.noise = 0.0f;
        this.familiarity = 0.0f;
        this.anomalyActivity = 0.0f;
        this.lastModifiedGameTime = 0L;
    }

    // --- aggregate getters ---
    public int getSchemaVersion() { return schemaVersion; }
    public float getDisturbance() { return disturbance; }
    public float getPlayerActivity() { return playerActivity; }
    public float getVegetationPressure() { return vegetationPressure; }
    public float getWildlifeActivity() { return wildlifeActivity; }
    public float getNoise() { return noise; }
    public float getFamiliarity() { return familiarity; }
    public float getAnomalyActivity() { return anomalyActivity; }
    public long getLastModifiedGameTime() { return lastModifiedGameTime; }
    public boolean isProtected() { return protectedRegion; }
    public void setProtected(boolean v, long gameTime) { this.protectedRegion = v; touch(gameTime); }
    public EcosystemData getEcosystem() { return ecosystem; }

    public TraceKind getTraceKind() { return traceKind; }
    public boolean hasTracePos() { return hasTracePos; }
    public BlockPos getTracePos() { return new BlockPos(traceX, traceY, traceZ); }

    public void setTrace(TraceKind kind, BlockPos pos) {
        this.traceKind = kind;
        this.traceX = pos.getX();
        this.traceY = pos.getY();
        this.traceZ = pos.getZ();
        this.hasTracePos = true;
    }

    public void clearTrace() {
        this.traceKind = TraceKind.NONE;
        this.hasTracePos = false;
    }

    // --- aggregate setters ---
    public void setDisturbance(float v, long gameTime) { this.disturbance = clamp01(v); touch(gameTime); }
    public void setPlayerActivity(float v, long gameTime) { this.playerActivity = clamp01(v); touch(gameTime); }
    public void setVegetationPressure(float v, long gameTime) { this.vegetationPressure = clamp01(v); touch(gameTime); }
    public void setWildlifeActivity(float v, long gameTime) { this.wildlifeActivity = clamp01(v); touch(gameTime); }
    public void setNoise(float v, long gameTime) { this.noise = clamp01(v); touch(gameTime); }
    public void setFamiliarity(float v, long gameTime) { this.familiarity = clamp01(v); touch(gameTime); }
    public void setAnomalyActivity(float v, long gameTime) { this.anomalyActivity = clamp01(v); touch(gameTime); }

    public void addDisturbance(float delta, long gameTime) { setDisturbance(this.disturbance + delta, gameTime); }
    public void addPlayerActivity(float delta, long gameTime) { setPlayerActivity(this.playerActivity + delta, gameTime); }

    // --- activity centers ---

    public List<ActivityCenter> getCenters() {
        return Collections.unmodifiableList(centers);
    }

    public int centerCount() {
        return centers.size();
    }

    public Optional<ActivityCenter> findCenter(int chunkX, int chunkZ) {
        for (ActivityCenter c : centers) {
            if (c.chunkX() == chunkX && c.chunkZ() == chunkZ) {
                return Optional.of(c);
            }
        }
        return Optional.empty();
    }

    /**
     * Получить или создать center в чанке. Не увеличивает strength сам по себе.
     */
    public ActivityCenter getOrCreateCenter(int chunkX, int chunkZ, long gameTime) {
        Optional<ActivityCenter> existing = findCenter(chunkX, chunkZ);
        if (existing.isPresent()) {
            existing.get().touch(gameTime);
            touch(gameTime);
            return existing.get();
        }
        ActivityCenter created = new ActivityCenter(chunkX, chunkZ, 0.05f, gameTime);
        centers.add(created);
        touch(gameTime);
        return created;
    }

    public void addCenterStrength(int chunkX, int chunkZ, float delta, long gameTime) {
        ActivityCenter c = getOrCreateCenter(chunkX, chunkZ, gameTime);
        c.addStrength(delta, gameTime);
        touch(gameTime);
    }

    public void setCenterStrength(int chunkX, int chunkZ, float value, long gameTime) {
        ActivityCenter c = getOrCreateCenter(chunkX, chunkZ, gameTime);
        c.setStrength(value, gameTime);
        touch(gameTime);
    }

    /**
     * Суммарное влияние всех centers на чанк (stack + clamp).
     */
    public float stackedInfluenceAtChunk(int chunkX, int chunkZ) {
        float sum = 0f;
        for (ActivityCenter c : centers) {
            sum += c.influenceAtChunk(chunkX, chunkZ, DEFAULT_INFLUENCE_RADIUS_CHUNKS);
        }
        return clamp01(sum);
    }

    /** Убрать centers со strength ниже порога (уборка мусора). */
    public int pruneWeakCenters(float minStrength) {
        int before = centers.size();
        centers.removeIf(c -> c.strength() < minStrength);
        return before - centers.size();
    }

    private void touch(long gameTime) {
        this.lastModifiedGameTime = gameTime;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    // --- NBT ---

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("schema", schemaVersion);
        tag.putFloat("disturbance", disturbance);
        tag.putFloat("playerActivity", playerActivity);
        tag.putFloat("vegetationPressure", vegetationPressure);
        tag.putFloat("wildlifeActivity", wildlifeActivity);
        tag.putFloat("noise", noise);
        tag.putFloat("familiarity", familiarity);
        tag.putFloat("anomalyActivity", anomalyActivity);
        tag.putLong("lastModified", lastModifiedGameTime);
        tag.putBoolean("protected", protectedRegion);
        tag.put("eco", ecosystem.save());
        tag.putString("traceKind", traceKind.name());
        tag.putBoolean("hasTrace", hasTracePos);
        if (hasTracePos) {
            tag.putInt("tx", traceX);
            tag.putInt("ty", traceY);
            tag.putInt("tz", traceZ);
        }

        ListTag centerList = new ListTag();
        for (ActivityCenter c : centers) {
            centerList.add(c.save());
        }
        tag.put("centers", centerList);
        return tag;
    }

    public static RegionalData load(CompoundTag tag) {
        RegionalData data = new RegionalData();
        data.schemaVersion = WorldWakeConstants.MEMORY_SCHEMA_VERSION;
        data.disturbance = clamp01(getFloat(tag, "disturbance", 0f));
        data.playerActivity = clamp01(getFloat(tag, "playerActivity", 0f));
        data.vegetationPressure = clamp01(getFloat(tag, "vegetationPressure", 0f));
        data.wildlifeActivity = clamp01(getFloat(tag, "wildlifeActivity", 0.5f));
        data.noise = clamp01(getFloat(tag, "noise", 0f));
        data.familiarity = clamp01(getFloat(tag, "familiarity", 0f));
        data.anomalyActivity = clamp01(getFloat(tag, "anomalyActivity", 0f));
        data.lastModifiedGameTime = tag.contains("lastModified") ? tag.getLong("lastModified") : 0L;
        data.protectedRegion = tag.contains("protected") && tag.getBoolean("protected");
        if (tag.contains("eco")) data.ecosystem = EcosystemData.load(tag.getCompound("eco"));
        if (tag.contains("traceKind")) {
            try {
                data.traceKind = TraceKind.valueOf(tag.getString("traceKind"));
            } catch (Exception e) {
                data.traceKind = TraceKind.NONE;
            }
        }
        data.hasTracePos = tag.contains("hasTrace") && tag.getBoolean("hasTrace");
        if (data.hasTracePos) {
            data.traceX = tag.getInt("tx");
            data.traceY = tag.getInt("ty");
            data.traceZ = tag.getInt("tz");
        }

        data.centers.clear();
        if (tag.contains("centers", Tag.TAG_LIST)) {
            ListTag list = tag.getList("centers", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                try {
                    data.centers.add(ActivityCenter.load(list.getCompound(i)));
                } catch (Exception ignored) {
                }
            }
        }
        return data;
    }

    private static float getFloat(CompoundTag tag, String key, float def) {
        return tag.contains(key) ? tag.getFloat(key) : def;
    }

    @Override
    public String toString() {
        return String.format(
                "d=%.3f pa=%.3f vp=%.3f wa=%.3f n=%.3f f=%.3f a=%.3f centers=%d t=%d",
                disturbance, playerActivity, vegetationPressure, wildlifeActivity,
                noise, familiarity, anomalyActivity, centers.size(), lastModifiedGameTime);
    }
}
