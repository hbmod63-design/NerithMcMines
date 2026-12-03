package com.nerith.mcmines;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

public final class MineListener implements Listener {

    private final NerithMcMines plugin;

    public MineListener(NerithMcMines plugin) {
        this.plugin = plugin;
    }

    /** Wand: left click = Pos 1, right click = Pos 2. */
    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() == EquipmentSlot.OFF_HAND || e.getClickedBlock() == null) return;
        if (!Items.isWand(plugin, e.getItem())) return;

        Player p = e.getPlayer();
        Location loc = e.getClickedBlock().getLocation();
        MineManager mm = plugin.getMineManager();

        if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
            mm.setPos(p.getUniqueId(), 0, loc);
            p.sendMessage(Text.color("&aPos 1 set to &e" + Text.coords(loc)));
            e.setCancelled(true);
        } else if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            mm.setPos(p.getUniqueId(), 1, loc);
            p.sendMessage(Text.color("&aPos 2 set to &e" + Text.coords(loc)));
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        ItemStack tool = p.getInventory().getItemInMainHand();

        // The wand never breaks blocks.
        if (Items.isWand(plugin, tool)) {
            e.setCancelled(true);
            return;
        }

        if (!Items.isSuperPickaxe(plugin, tool)) return;

        MineManager mm = plugin.getMineManager();
        Block center = e.getBlock();
        if (mm.mineAt(center.getLocation()) == null) return;

        // Break the rest of the 3x3 wall, but only blocks that are inside a mine.
        for (Block b : superArea(p, center)) {
            if (b.getType().isAir()) continue;
            if (mm.mineAt(b.getLocation()) == null) continue;
            b.breakNaturally(tool);
        }
    }

    /** Instant break for the super pickaxe inside mines. */
    @EventHandler
    public void onDamage(BlockDamageEvent e) {
        if (!Items.isSuperPickaxe(plugin, e.getItemInHand())) return;
        if (plugin.getMineManager().mineAt(e.getBlock().getLocation()) != null) {
            e.setInstaBreak(true);
        }
    }

    /** 3x3 plane facing the direction the player is looking, centered on the block. */
    private List<Block> superArea(Player p, Block center) {
        Vector dir = p.getEyeLocation().getDirection();
        double ax = Math.abs(dir.getX());
        double ay = Math.abs(dir.getY());
        double az = Math.abs(dir.getZ());

        List<Block> result = new ArrayList<>();
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;

                int dx;
                int dy;
                int dz;
                if (ay >= ax && ay >= az) {
                    // Looking up or down: horizontal plane (X/Z)
                    dx = a; dy = 0; dz = b;
                } else if (ax >= az) {
                    // Looking along X: vertical plane (Y/Z)
                    dx = 0; dy = a; dz = b;
                } else {
                    // Looking along Z: vertical plane (X/Y)
                    dx = a; dy = b; dz = 0;
                }
                result.add(center.getRelative(dx, dy, dz));
            }
        }
        return result;
    }
}
