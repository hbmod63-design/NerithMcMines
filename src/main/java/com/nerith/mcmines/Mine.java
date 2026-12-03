package com.nerith.mcmines;

import org.bukkit.Location;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Mine {

    private final String id;
    private final String displayName;
    private final String world;
    private final int[] min;
    private final int[] max;
    private final Map<Material, Integer> blocks = new LinkedHashMap<>();

    private long resetSeconds;
    private long nextResetAt;
    private long lastAnnounced = -1;

    public Mine(String id, String displayName, String world, int[] min, int[] max) {
        this.id = id;
        this.displayName = displayName;
        this.world = world;
        this.min = min;
        this.max = max;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getWorld() { return world; }
    public int[] getMin() { return min; }
    public int[] getMax() { return max; }
    public Map<Material, Integer> getBlocks() { return blocks; }

    public long getResetSeconds() { return resetSeconds; }
    public void setResetSeconds(long resetSeconds) { this.resetSeconds = resetSeconds; }

    public boolean isTimed() { return resetSeconds > 0; }

    public long getNextResetAt() { return nextResetAt; }
    public void setNextResetAt(long nextResetAt) { this.nextResetAt = nextResetAt; }

    public long getLastAnnounced() { return lastAnnounced; }
    public void setLastAnnounced(long lastAnnounced) { this.lastAnnounced = lastAnnounced; }

    public boolean contains(Location loc) {
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(world)) return false;
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        return x >= min[0] && x <= max[0]
                && y >= min[1] && y <= max[1]
                && z >= min[2] && z <= max[2];
    }
}
