package com.richardtwi.worldwake.memory;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * Главный чанк (activity center) внутри региона.
 *
 * chunkX/Z — координаты чанка (block >> 4).
 * strength 0..1 — насколько центр «утвердился».
 * Пока strength низкая, влияние почти не распространяется на соседей.
 */
public final class ActivityCenter {

    private final int chunkX;
    private final int chunkZ;
    private float strength;
    private long lastActiveGameTime;

    public ActivityCenter(int chunkX, int chunkZ) {
        this(chunkX, chunkZ, 0.05f, 0L);
    }

    public ActivityCenter(int chunkX, int chunkZ, float strength, long lastActiveGameTime) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.strength = clamp01(strength);
        this.lastActiveGameTime = lastActiveGameTime;
    }

    public static ActivityCenter fromBlockPos(BlockPos pos) {
        return new ActivityCenter(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public int chunkX() { return chunkX; }
    public int chunkZ() { return chunkZ; }
    public float strength() { return strength; }
    public long lastActiveGameTime() { return lastActiveGameTime; }

    /** Центр чанка в блоках. */
    public int blockCenterX() { return (chunkX << 4) + 8; }
    public int blockCenterZ() { return (chunkZ << 4) + 8; }

    public BlockPos blockCenter(int y) {
        return new BlockPos(blockCenterX(), y, blockCenterZ());
    }

    public void setStrength(float v, long gameTime) {
        this.strength = clamp01(v);
        this.lastActiveGameTime = gameTime;
    }

    public void addStrength(float delta, long gameTime) {
        setStrength(this.strength + delta, gameTime);
    }

    public void touch(long gameTime) {
        this.lastActiveGameTime = gameTime;
    }

    /**
     * Влияние на другой чанк с falloff по расстоянию в чанках.
     * maxRadiusChunks — за пределами влияние = 0.
     * Пока strength мала, falloff жёстче (соседей почти не трогаем).
     */
    public float influenceAtChunk(int otherChunkX, int otherChunkZ, int maxRadiusChunks) {
        int dx = otherChunkX - chunkX;
        int dz = otherChunkZ - chunkZ;
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > maxRadiusChunks) return 0f;

        // Порог: при strength < 0.2 влияние почти только на свой чанк
        float effectiveRadius = maxRadiusChunks * Math.max(0.05f, strength);
        if (dist > effectiveRadius) return 0f;

        float falloff = 1f - (float) (dist / Math.max(0.001, effectiveRadius));
        return strength * falloff;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("cx", chunkX);
        tag.putInt("cz", chunkZ);
        tag.putFloat("str", strength);
        tag.putLong("t", lastActiveGameTime);
        return tag;
    }

    public static ActivityCenter load(CompoundTag tag) {
        return new ActivityCenter(
                tag.getInt("cx"),
                tag.getInt("cz"),
                tag.contains("str") ? tag.getFloat("str") : 0.05f,
                tag.contains("t") ? tag.getLong("t") : 0L
        );
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    @Override
    public String toString() {
        return String.format("Center[chunk=%d,%d str=%.3f t=%d]", chunkX, chunkZ, strength, lastActiveGameTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ActivityCenter c)) return false;
        return chunkX == c.chunkX && chunkZ == c.chunkZ;
    }

    @Override
    public int hashCode() {
        return 31 * chunkX + chunkZ;
    }
}
