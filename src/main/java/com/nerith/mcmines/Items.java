package com.nerith.mcmines;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public final class Items {

    private Items() {}

    public static ItemStack wand(NerithMcMines plugin) {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Text.color("&6&lMine Wand"));
        meta.setLore(List.of(
                Text.color("&7Left click a block: &ePos 1"),
                Text.color("&7Right click a block: &ePos 2"),
                Text.color("&7Then run: &a/mine create <name>")
        ));
        meta.getPersistentDataContainer().set(plugin.getWandKey(), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isWand(NerithMcMines plugin, ItemStack item) {
        return has(item, plugin.getWandKey());
    }

    public static boolean isSuperPickaxe(NerithMcMines plugin, ItemStack item) {
        return has(item, plugin.getPickKey());
    }

    public static void makeSuperPickaxe(NerithMcMines plugin, ItemStack item) {
        int fortune = plugin.getConfig().getInt("super-pickaxe.fortune", 999999);
        int efficiency = plugin.getConfig().getInt("super-pickaxe.efficiency", 999999);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(Text.color("&a&lNerith&f&lMc &f&lPickaxe"));
        meta.setLore(List.of(
                Text.color("&7Fortune &e" + fortune),
                Text.color("&7Efficiency &e" + efficiency),
                Text.color("&7Breaks a 3x3 area inside mines"),
                Text.color("&7Mines mine blocks instantly")
        ));
        meta.addEnchant(Enchantment.FORTUNE, fortune, true);
        meta.addEnchant(Enchantment.EFFICIENCY, efficiency, true);
        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(plugin.getPickKey(), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
    }

    private static boolean has(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
