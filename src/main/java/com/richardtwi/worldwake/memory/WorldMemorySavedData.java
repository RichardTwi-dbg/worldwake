package com.richardtwi.worldwake.memory;

import com.richardtwi.worldwake.core.WorldWakeConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Per-dimension хранилище World Memory.
 *
 * Получается через WorldMemorySavedData.get(serverLevel).
 * Все изменения региональных данных должны вызывать markDirty() / setDirty(),
 * иначе данные не попадут на диск.
 *
 * Клиент никогда не должен писать в этот объект.
 */
public class WorldMemorySavedData extends SavedData {

    private static final Logger LOGGER = LoggerFactory.getLogger("WORLDWAKE/Memory");

    private final Map<RegionId, RegionalData> regions = new HashMap<>();

    public WorldMemorySavedData() {}

    // ------------------------------------------------------------------
    // Factory (NeoForge 1.21.1 API)
    // ------------------------------------------------------------------

    public static WorldMemorySavedData create() {
        return new WorldMemorySavedData();
    }

    public static WorldMemorySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        WorldMemorySavedData data = create();
        data.read(tag);
        return data;
    }

    public static SavedData.Factory<WorldMemorySavedData> factory() {
        return new SavedData.Factory<>(WorldMemorySavedData::create, WorldMemorySavedData::load);
    }

    /**
     * Получить (или создать) SavedData для данного ServerLevel.
     * Вызывать только на серверном потоке.
     */
    public static WorldMemorySavedData get(ServerLevel level) {
        DimensionDataStorage storage = level.getDataStorage();
        return storage.computeIfAbsent(factory(), WorldWakeConstants.MEMORY_DATA_NAME);
    }

    // ------------------------------------------------------------------
    // Доступ к регионам
    // ------------------------------------------------------------------

    public RegionalData getOrCreate(RegionId id) {
        return regions.computeIfAbsent(id, k -> new RegionalData());
    }

    public RegionalData get(RegionId id) {
        return regions.get(id);
    }

    public boolean contains(RegionId id) {
        return regions.containsKey(id);
    }

    public Collection<RegionId> getLoadedRegionIds() {
        return Collections.unmodifiableCollection(regions.keySet());
    }

    public Collection<Map.Entry<RegionId, RegionalData>> entries() {
        return Collections.unmodifiableCollection(regions.entrySet());
    }

    public int size() {
        return regions.size();
    }

    /** Пометить данные грязными — сохранится при следующем world save. */
    public void markDirty() {
        this.setDirty();
    }

    // ------------------------------------------------------------------
    // Сериализация
    // ------------------------------------------------------------------

    private void read(CompoundTag tag) {
        regions.clear();

        int schema = tag.contains("schema") ? tag.getInt("schema") : 0;
        // Здесь позже можно делать миграции schema → MEMORY_SCHEMA_VERSION

        if (!tag.contains("regions", Tag.TAG_LIST)) {
            LOGGER.debug("WorldMemory: no regions list (schema {})", schema);
            return;
        }

        ListTag list = tag.getList("regions", Tag.TAG_COMPOUND);
        int loaded = 0;

        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.contains("id") || !entry.contains("data")) {
                LOGGER.warn("WorldMemory: skipping malformed region entry #{}", i);
                continue;
            }
            try {
                RegionId id = RegionId.load(entry.getCompound("id"));
                RegionalData data = RegionalData.load(entry.getCompound("data"));
                regions.put(id, data);
                loaded++;
            } catch (Exception e) {
                LOGGER.warn("WorldMemory: failed to load region entry #{}: {}", i, e.getMessage());
            }
        }

        LOGGER.info("WorldMemory: loaded {} regions (schema {})", loaded, schema);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema", WorldWakeConstants.MEMORY_SCHEMA_VERSION);

        ListTag list = new ListTag();
        for (Map.Entry<RegionId, RegionalData> e : regions.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.put("id", e.getKey().save());
            entry.put("data", e.getValue().save());
            list.add(entry);
        }
        tag.put("regions", list);

        LOGGER.debug("WorldMemory: saving {} regions", regions.size());
        return tag;
    }
}
