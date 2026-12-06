package com.richardtwi.worldwake.memory;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Серверный менеджер регионов World Memory.
 */
public final class RegionManager {

    private final ServerLevel level;
    private final WorldMemorySavedData data;

    private RegionManager(ServerLevel level) {
        this.level = level;
        this.data = WorldMemorySavedData.get(level);
    }

    public static RegionManager of(ServerLevel level) {
        return new RegionManager(level);
    }

    public ServerLevel level() { return level; }
    public ResourceKey<Level> dimension() { return level.dimension(); }

    public RegionId regionAt(BlockPos pos) {
        return RegionId.fromBlockPos(level.dimension(), pos);
    }

    public RegionId regionAt(int blockX, int blockZ) {
        return RegionId.fromBlockCoords(level.dimension(), blockX, blockZ);
    }

    public RegionalData getOrCreate(RegionId id) {
        return data.getOrCreate(id);
    }

    public RegionalData getOrCreate(BlockPos pos) {
        return getOrCreate(regionAt(pos));
    }

    public Optional<RegionalData> get(RegionId id) {
        return Optional.ofNullable(data.get(id));
    }

    public Optional<RegionalData> get(BlockPos pos) {
        return get(regionAt(pos));
    }

    public boolean contains(RegionId id) {
        return data.contains(id);
    }

    public Collection<RegionId> loadedRegions() {
        return data.getLoadedRegionIds();
    }

    public int loadedCount() {
        return data.size();
    }

    // --- aggregate mutations ---

    public void setDisturbance(RegionId id, float value) {
        getOrCreate(id).setDisturbance(value, level.getGameTime());
        data.markDirty();
    }

    public void setPlayerActivity(RegionId id, float value) {
        getOrCreate(id).setPlayerActivity(value, level.getGameTime());
        data.markDirty();
    }

    public void setVegetationPressure(RegionId id, float value) {
        getOrCreate(id).setVegetationPressure(value, level.getGameTime());
        data.markDirty();
    }

    public void setWildlifeActivity(RegionId id, float value) {
        getOrCreate(id).setWildlifeActivity(value, level.getGameTime());
        data.markDirty();
    }

    public void setNoise(RegionId id, float value) {
        getOrCreate(id).setNoise(value, level.getGameTime());
        data.markDirty();
    }

    public void setFamiliarity(RegionId id, float value) {
        getOrCreate(id).setFamiliarity(value, level.getGameTime());
        data.markDirty();
    }

    public void setAnomalyActivity(RegionId id, float value) {
        getOrCreate(id).setAnomalyActivity(value, level.getGameTime());
        data.markDirty();
    }

    public void addDisturbance(RegionId id, float delta) {
        getOrCreate(id).addDisturbance(delta, level.getGameTime());
        data.markDirty();
    }

    public void addPlayerActivity(RegionId id, float delta) {
        getOrCreate(id).addPlayerActivity(delta, level.getGameTime());
        data.markDirty();
    }

    // --- activity centers ---

    public ActivityCenter getOrCreateCenterAt(BlockPos pos) {
        RegionId id = regionAt(pos);
        RegionalData rd = getOrCreate(id);
        ActivityCenter c = rd.getOrCreateCenter(pos.getX() >> 4, pos.getZ() >> 4, level.getGameTime());
        data.markDirty();
        return c;
    }

    public void addCenterStrengthAt(BlockPos pos, float delta) {
        RegionId id = regionAt(pos);
        RegionalData rd = getOrCreate(id);
        rd.addCenterStrength(pos.getX() >> 4, pos.getZ() >> 4, delta, level.getGameTime());
        data.markDirty();
    }

    public void setCenterStrengthAt(BlockPos pos, float value) {
        RegionId id = regionAt(pos);
        RegionalData rd = getOrCreate(id);
        rd.setCenterStrength(pos.getX() >> 4, pos.getZ() >> 4, value, level.getGameTime());
        data.markDirty();
    }

    public List<ActivityCenter> centersIn(RegionId id) {
        RegionalData rd = data.get(id);
        if (rd == null) return List.of();
        return rd.getCenters();
    }

    public float influenceAt(BlockPos pos) {
        RegionId id = regionAt(pos);
        RegionalData rd = data.get(id);
        if (rd == null) return 0f;
        return rd.stackedInfluenceAtChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public void markDirty() {
        data.markDirty();
    }

    public String describe(RegionId id) {
        RegionalData d = data.get(id);
        if (d == null) return id.toDebugString() + " [not loaded]";
        return id.toDebugString() + " " + d;
    }

    public String describeAt(BlockPos pos) {
        return describe(regionAt(pos));
    }
}
