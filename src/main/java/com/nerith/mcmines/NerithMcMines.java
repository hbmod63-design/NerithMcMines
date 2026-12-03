package com.nerith.mcmines;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class NerithMcMines extends JavaPlugin {

    private MineManager mineManager;
    private NamespacedKey wandKey;
    private NamespacedKey pickKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        wandKey = new NamespacedKey(this, "mine_wand");
        pickKey = new NamespacedKey(this, "super_pickaxe");

        mineManager = new MineManager(this);
        mineManager.load();
        mineManager.startTicker();

        MineCommands commands = new MineCommands(this);
        for (String name : new String[]{"minewand", "mine", "minetime", "mineblock", "superpic"}) {
            getCommand(name).setExecutor(commands);
        }

        getServer().getPluginManager().registerEvents(new MineListener(this), this);
        getLogger().info("NerithMcMines enabled.");
    }

    @Override
    public void onDisable() {
        if (mineManager != null) {
            mineManager.save();
        }
    }

    public MineManager getMineManager() {
        return mineManager;
    }

    public NamespacedKey getWandKey() {
        return wandKey;
    }

    public NamespacedKey getPickKey() {
        return pickKey;
    }
}
