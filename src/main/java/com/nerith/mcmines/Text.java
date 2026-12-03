package com.nerith.mcmines;

import org.bukkit.ChatColor;
import org.bukkit.Location;

public final class Text {

    private Text() {}

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    /** Removes color codes, lowercases, and turns spaces into underscores. */
    public static String sanitize(String s) {
        return s.replaceAll("(?i)[&§][0-9a-fk-or]", "")
                .trim()
                .toLowerCase()
                .replaceAll("\\s+", "_")
                .replaceAll("[^\\p{L}\\p{N}_\\-]", "");
    }

    public static String coords(Location l) {
        return l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ();
    }
}
