package com.nerith.mcmines;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class MineManager {

    private final NerithMcMines plugin;
    private final File file;
    private final Map<String, Mine> mines = new LinkedHashMap<>();
    private final Map<UUID, Location[]> selections = new HashMap<>();
    private final Random random = new Random();

    public MineManager(NerithMcMines plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "mines.yml");
    }

    // ---------- Mines ----------

    public Collection<Mine> all() {
        return mines.values();
    }

    public Mine get(String input) {
        return mines.get(Text.sanitize(input));
    }

    public Mine create(String displayName, Location a, Location b) {
        String id = Text.sanitize(displayName);
        int[] min = {
                Math.min(a.getBlockX(), b.getBlockX()),
                Math.min(a.getBlockY(), b.getBlockY()),
                Math.min(a.getBlockZ(), b.getBlockZ())
        };
        int[] max = {
                Math.max(a.getBlockX(), b.getBlockX()),
                Math.max(a.getBlockY(), b.getBlockY()),
                Math.max(a.getBlockZ(), b.getBlockZ())
        };
        Mine mine = new Mine(id, displayName, a.getWorld().getName(), min, max);
        mines.put(id, mine);
        save();
        return mine;
    }

    public void remove(String id) {
        mines.remove(id);
        save();
    }

    public Mine mineAt(Location loc) {
        for (Mine mine : mines.values()) {
            if (mine.contains(loc)) return mine;
        }
        return null;
    }

    // ---------- Wand selection ----------

    public void setPos(UUID player, int index, Location loc) {
        selections.computeIfAbsent(player, k -> new Location[2])[index] = loc.clone();
    }

    public Location getPos(UUID player, int index) {
        Location[] arr = selections.get(player);
        return arr == null ? null : arr[index];
    }

    // ---------- Reset logic ----------

    public void fill(Mine mine) {
        World world = Bukkit.getWorld(mine.getWorld());
        if (world == null || mine.getBlocks().isEmpty()) return;

        int[] min = mine.getMin();
        int[] max = mine.getMax();
        for (int x = min[0]; x <= max[0]; x++) {
            for (int y = min[1]; y <= max[1]; y++) {
                for (int z = min[2]; z <= max[2]; z++) {
                    world.getBlockAt(x, y, z).setType(pick(mine), false);
                }
            }
        }
    }

    private Material pick(Mine mine) {
        int total = 0;
        for (int w : mine.getBlocks().values()) total += w;

        int roll = random.nextInt(total);
        for (Map.Entry<Material, Integer> entry : mine.getBlocks().entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) return entry.getKey();
        }
        return Material.STONE;
    }

    public void startTicker() {
        new BukkitRunnable() {
            @Override
            public void run() {
                tick();
            }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void tick() {
        long now = System.currentTimeMillis();

        for (Mine mine : mines.values()) {
            if (!mine.isTimed() || mine.getBlocks().isEmpty()) continue;

            long remaining = (mine.getNextResetAt() - now + 999L) / 1000L;

            if (remaining <= 0) {
                fill(mine);
                mine.setNextResetAt(now + mine.getResetSeconds() * 1000L);
                mine.setLastAnnounced(-1);
                broadcast("reset", "{mine} &fMine is spawn", mine, 0);
                continue;
            }

            if (remaining == mine.getLastAnnounced()) continue;

            if (remaining == 10) {
                broadcast("warning", "{mine} &fMine will be back in &e{time} &fseconds", mine, remaining);
            } else if (remaining <= 5) {
                broadcast("countdown", "{mine} &e{seconds}", mine, remaining);
            } else {
                continue;
            }
            mine.setLastAnnounced(remaining);
        }
    }

    /** Sends a chat message from config.yml (messages.<key>) with placeholders replaced. */
    private void broadcast(String key, String fallback, Mine mine, long seconds) {
        String template = plugin.getConfig().getString("messages." + key, fallback);
        String text = template
                .replace("{mine}", mine.getDisplayName())
                .replace("{time}", String.valueOf(seconds))
                .replace("{seconds}", String.valueOf(seconds));
        Bukkit.broadcastMessage(Text.color(text));
    }

    // ---------- Persistence ----------

    public void load() {
        if (!file.exists()) return;

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yml.getConfigurationSection("mines");
        if (root == null) return;

        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) continue;

            List<Integer> minList = s.getIntegerList("min");
            List<Integer> maxList = s.getIntegerList("max");
            if (minList.size() < 3 || maxList.size() < 3) continue;

            Mine mine = new Mine(
                    id,
                    s.getString("display", id),
                    s.getString("world", "world"),
                    new int[]{minList.get(0), minList.get(1), minList.get(2)},
                    new int[]{maxList.get(0), maxList.get(1), maxList.get(2)}
            );

            ConfigurationSection blocks = s.getConfigurationSection("blocks");
            if (blocks != null) {
                for (String key : blocks.getKeys(false)) {
                    Material material = Material.matchMaterial(key);
                    if (material != null && material.isBlock()) {
                        mine.getBlocks().put(material, Math.max(1, blocks.getInt(key)));
                    }
                }
            }

            mine.setResetSeconds(s.getLong("reset-seconds", 0));
            if (mine.isTimed()) {
                mine.setNextResetAt(System.currentTimeMillis() + mine.getResetSeconds() * 1000L);
            }
            mines.put(id, mine);
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();

        for (Mine mine : mines.values()) {
            String path = "mines." + mine.getId() + ".";
            yml.set(path + "display", mine.getDisplayName());
            yml.set(path + "world", mine.getWorld());
            yml.set(path + "min", Arrays.stream(mine.getMin()).boxed().toList());
            yml.set(path + "max", Arrays.stream(mine.getMax()).boxed().toList());
            yml.set(path + "reset-seconds", mine.getResetSeconds());
            for (Map.Entry<Material, Integer> entry : mine.getBlocks().entrySet()) {
                yml.set(path + "blocks." + entry.getKey().name(), entry.getValue());
            }
        }

        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not save mines.yml: " + ex.getMessage());
        }
    }
}
