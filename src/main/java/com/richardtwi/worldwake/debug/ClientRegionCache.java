package com.richardtwi.worldwake.debug;

import com.richardtwi.worldwake.memory.ActivityCenter;
import com.richardtwi.worldwake.memory.RegionId;
import com.richardtwi.worldwake.memory.RegionalData;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientRegionCache {

    public static final class Snapshot {
        public final RegionId id;
        public final float disturbance;
        public final float playerActivity;
        public final float anomalyActivity;
        public final float noise;
        public final List<ActivityCenter> centers;

        public Snapshot(RegionId id, RegionalData data) {
            this.id = id;
            this.disturbance = data.getDisturbance();
            this.playerActivity = data.getPlayerActivity();
            this.anomalyActivity = data.getAnomalyActivity();
            this.noise = data.getNoise();
            this.centers = new ArrayList<>(data.getCenters());
        }
    }

    private static final Map<RegionId, Snapshot> CACHE = new ConcurrentHashMap<>();

    private ClientRegionCache() {}

    public static void put(RegionId id, RegionalData data) {
        CACHE.put(id, new Snapshot(id, data));
    }

    public static Snapshot get(RegionId id) {
        return CACHE.get(id);
    }

    public static Iterable<Snapshot> all() {
        return CACHE.values();
    }

    public static void clear() {
        CACHE.clear();
    }

    public static int size() {
        return CACHE.size();
    }
}
