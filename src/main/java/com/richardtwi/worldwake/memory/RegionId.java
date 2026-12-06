package com.richardtwi.worldwake.memory;

import com.richardtwi.worldwake.core.WorldWakeConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.Objects;

/**
 * Детерминированный идентификатор региона.
 * regionX/Z = Math.floorDiv(blockCoord, REGION_SIZE_BLOCKS)
 * Поддерживает отрицательные координаты и разные измерения.
 */
public final class RegionId {
    private final ResourceKey<Level> dimension;
    private final int regionX;
    private final int regionZ;

    public RegionId(ResourceKey<Level> dimension, int regionX, int regionZ) {
        this.dimension = Objects.requireNonNull(dimension);
        this.regionX = regionX;
        this.regionZ = regionZ;
    }

    public static RegionId fromBlockPos(ResourceKey<Level> dimension, BlockPos pos) {
        return fromBlockCoords(dimension, pos.getX(), pos.getZ());
    }

    public static RegionId fromBlockCoords(ResourceKey<Level> dimension, int blockX, int blockZ) {
        int size = WorldWakeConstants.REGION_SIZE_BLOCKS;
        return new RegionId(dimension,
                Math.floorDiv(blockX, size),
                Math.floorDiv(blockZ, size));
    }

    public ResourceKey<Level> dimension() { return dimension; }
    public int regionX() { return regionX; }
    public int regionZ() { return regionZ; }

    public int minBlockX() { return regionX * WorldWakeConstants.REGION_SIZE_BLOCKS; }
    public int minBlockZ() { return regionZ * WorldWakeConstants.REGION_SIZE_BLOCKS; }
    public int maxBlockX() { return minBlockX() + WorldWakeConstants.REGION_SIZE_BLOCKS; }
    public int maxBlockZ() { return minBlockZ() + WorldWakeConstants.REGION_SIZE_BLOCKS; }

    public String toDebugString() {
        return dimension.location() + "@" + regionX + "," + regionZ;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("dim", dimension.location().toString());
        tag.putInt("x", regionX);
        tag.putInt("z", regionZ);
        return tag;
    }

    public static RegionId load(CompoundTag tag) {
        ResourceLocation loc = ResourceLocation.parse(tag.getString("dim"));
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, loc);
        return new RegionId(dim, tag.getInt("x"), tag.getInt("z"));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RegionId other)) return false;
        return regionX == other.regionX
                && regionZ == other.regionZ
                && dimension.equals(other.dimension);
    }

    @Override
    public int hashCode() {
        return Objects.hash(dimension, regionX, regionZ);
    }

    @Override
    public String toString() {
        return "RegionId[" + toDebugString() + "]";
    }
}
