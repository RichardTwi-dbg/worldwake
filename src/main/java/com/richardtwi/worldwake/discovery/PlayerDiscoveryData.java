package com.richardtwi.worldwake.discovery;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PlayerDiscoveryData extends SavedData {

    public record JournalEntry(String key, String text, long time) {}

    private final Map<UUID, Set<String>> discoveries = new HashMap<>();
    private final Map<UUID, List<JournalEntry>> journals = new HashMap<>();

    public static PlayerDiscoveryData create() {
        return new PlayerDiscoveryData();
    }

    public static PlayerDiscoveryData load(CompoundTag tag, HolderLookup.Provider regs) {
        PlayerDiscoveryData data = create();
        if (tag.contains("players", Tag.TAG_LIST)) {
            ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag e = list.getCompound(i);
                UUID id = e.getUUID("id");
                Set<String> set = new HashSet<>();
                ListTag keys = e.getList("keys", Tag.TAG_STRING);
                for (int j = 0; j < keys.size(); j++) {
                    set.add(keys.getString(j));
                }
                data.discoveries.put(id, set);

                List<JournalEntry> entries = new ArrayList<>();
                if (e.contains("journal", Tag.TAG_LIST)) {
                    ListTag jl = e.getList("journal", Tag.TAG_COMPOUND);
                    for (int j = 0; j < jl.size(); j++) {
                        CompoundTag je = jl.getCompound(j);
                        entries.add(new JournalEntry(
                                je.getString("k"),
                                je.getString("t"),
                                je.contains("time") ? je.getLong("time") : 0L
                        ));
                    }
                }
                data.journals.put(id, entries);
            }
        }
        return data;
    }

    public static SavedData.Factory<PlayerDiscoveryData> factory() {
        return new SavedData.Factory<>(PlayerDiscoveryData::create, PlayerDiscoveryData::load);
    }

    public static PlayerDiscoveryData get(ServerLevel anyLevel) {
        ServerLevel overworld = anyLevel.getServer().overworld();
        DimensionDataStorage storage = overworld.getDataStorage();
        return storage.computeIfAbsent(factory(), "worldwake_discoveries");
    }

    public boolean has(UUID player, String key) {
        Set<String> set = discoveries.get(player);
        return set != null && set.contains(key);
    }

    public boolean unlock(UUID player, String key) {
        Set<String> set = discoveries.computeIfAbsent(player, u -> new HashSet<>());
        if (set.add(key)) {
            setDirty();
            return true;
        }
        return false;
    }

    public void addJournalEntry(UUID player, String key, String text) {
        List<JournalEntry> list = journals.computeIfAbsent(player, u -> new ArrayList<>());
        list.add(new JournalEntry(key, text, System.currentTimeMillis()));
        setDirty();
    }

    public List<JournalEntry> getJournal(UUID player) {
        return journals.getOrDefault(player, List.of());
    }

    public Set<String> getKeys(UUID player) {
        return discoveries.getOrDefault(player, Set.of());
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        Set<UUID> all = new HashSet<>();
        all.addAll(discoveries.keySet());
        all.addAll(journals.keySet());
        for (UUID id : all) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            ListTag keys = new ListTag();
            for (String k : discoveries.getOrDefault(id, Set.of())) {
                keys.add(StringTag.valueOf(k));
            }
            entry.put("keys", keys);
            ListTag jl = new ListTag();
            for (JournalEntry je : journals.getOrDefault(id, List.of())) {
                CompoundTag j = new CompoundTag();
                j.putString("k", je.key());
                j.putString("t", je.text());
                j.putLong("time", je.time());
                jl.add(j);
            }
            entry.put("journal", jl);
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }
}
