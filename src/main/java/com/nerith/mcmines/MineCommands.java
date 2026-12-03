package com.nerith.mcmines;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MineCommands implements CommandExecutor {

    private final NerithMcMines plugin;

    public MineCommands(NerithMcMines plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "minewand" -> giveWand(player);
            case "mine" -> handleMine(player, args);
            case "minetime" -> handleTime(player, args);
            case "mineblock" -> handleBlocks(player, args);
            case "superpic" -> handleSuperPickaxe(player);
            default -> { return false; }
        }
        return true;
    }

    // ---------- /minewand ----------

    private void giveWand(Player p) {
        p.getInventory().addItem(Items.wand(plugin));
        p.sendMessage(Text.color("&aYou received the &6Mine Wand&a. Left click = Pos 1, Right click = Pos 2."));
    }

    // ---------- /mine create | remove | reset | list ----------

    private void handleMine(Player p, String[] args) {
        if (args.length == 0) {
            sendUsage(p);
            return;
        }

        MineManager mm = plugin.getMineManager();
        String sub = args[0].toLowerCase(Locale.ROOT);
        String name = join(args, 1, args.length);

        if (sub.equals("create")) {
            createMine(p, name);
        } else if (sub.equals("remove")) {
            Mine mine = requireMine(p, name);
            if (mine == null) return;
            mm.remove(mine.getId());
            p.sendMessage(Text.color("&aRemoved mine &f" + mine.getDisplayName()));
        } else if (sub.equals("reset")) {
            Mine mine = requireMine(p, name);
            if (mine == null) return;
            mm.fill(mine);
            p.sendMessage(Text.color("&aReset mine &f" + mine.getDisplayName()));
        } else if (sub.equals("list")) {
            if (mm.all().isEmpty()) {
                p.sendMessage(Text.color("&7No mines yet."));
                return;
            }
            for (Mine mine : mm.all()) {
                String timer = mine.isTimed() ? mine.getResetSeconds() + "s" : "no timer";
                p.sendMessage(Text.color("&7- " + mine.getDisplayName() + " &8(" + mine.getId() + ", " + timer + ")"));
            }
        } else {
            sendUsage(p);
        }
    }

    private void createMine(Player p, String name) {
        MineManager mm = plugin.getMineManager();
        String id = Text.sanitize(name);

        if (id.isEmpty()) {
            p.sendMessage(Text.color("&cUsage: /mine create <name>"));
            return;
        }
        if (mm.get(id) != null) {
            p.sendMessage(Text.color("&cA mine with that name already exists."));
            return;
        }

        Location a = mm.getPos(p.getUniqueId(), 0);
        Location b = mm.getPos(p.getUniqueId(), 1);
        if (a == null || b == null) {
            p.sendMessage(Text.color("&cSelect Pos 1 and Pos 2 with /minewand first."));
            return;
        }
        if (a.getWorld() == null || b.getWorld() == null || !a.getWorld().equals(b.getWorld())) {
            p.sendMessage(Text.color("&cPos 1 and Pos 2 must be in the same world."));
            return;
        }

        mm.create(name, a, b);
        p.sendMessage(Text.color("&aMine &r" + name + " &acreated!"));
    }

    // ---------- /minetime <mine> <time> ----------

    private void handleTime(Player p, String[] args) {
        if (args.length < 2) {
            p.sendMessage(Text.color("&cUsage: /minetime <mine name> <time>  (example: 8m)"));
            return;
        }

        Mine mine = requireMine(p, join(args, 0, args.length - 1));
        if (mine == null) return;

        long seconds = parseSeconds(args[args.length - 1]);
        if (seconds < 10) {
            p.sendMessage(Text.color("&cInvalid time. Examples: 30s, 2m, 1h, 1m30s (minimum 10s)"));
            return;
        }

        mine.setResetSeconds(seconds);
        mine.setNextResetAt(System.currentTimeMillis() + seconds * 1000L);
        mine.setLastAnnounced(-1);
        plugin.getMineManager().save();

        p.sendMessage(Text.color("&a" + mine.getDisplayName() + " &awill reset every &e" + seconds + " &aseconds."));
    }

    // ---------- /mineblock <mine> <Block1,Block2> ----------

    private void handleBlocks(Player p, String[] args) {
        if (args.length < 2) {
            p.sendMessage(Text.color("&cUsage: /mineblock <mine name> <Block1,Block2>  (example: Emerald_Block,Diamond_Block)"));
            return;
        }

        Mine mine = requireMine(p, join(args, 0, args.length - 1));
        if (mine == null) return;

        Map<Material, Integer> parsed = new LinkedHashMap<>();
        for (String entry : args[args.length - 1].split(",")) {
            String[] parts = entry.trim().split(":");
            Material material = Material.matchMaterial(parts[0].trim().toUpperCase(Locale.ROOT));

            if (material == null || !material.isBlock() || material.isAir()) {
                p.sendMessage(Text.color("&cInvalid block: &f" + parts[0].trim()));
                return;
            }

            int weight = 1;
            if (parts.length > 1) {
                try {
                    weight = Math.max(1, Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException ex) {
                    p.sendMessage(Text.color("&cInvalid weight for &f" + parts[0].trim()));
                    return;
                }
            }
            parsed.merge(material, weight, Integer::sum);
        }

        if (parsed.isEmpty()) {
            p.sendMessage(Text.color("&cNo valid blocks given."));
            return;
        }

        mine.getBlocks().clear();
        mine.getBlocks().putAll(parsed);
        plugin.getMineManager().save();
        plugin.getMineManager().fill(mine);

        p.sendMessage(Text.color("&a" + mine.getDisplayName() + " &afilled with: &f" + parsed.keySet()));
    }

    // ---------- /superpic ----------

    private void handleSuperPickaxe(Player p) {
        ItemStack hand = p.getInventory().getItemInMainHand();

        if (hand.getType().isAir() || !hand.getType().name().endsWith("_PICKAXE")) {
            p.sendMessage(Text.color("&cHold a pickaxe in your main hand first."));
            return;
        }
        if (Items.isSuperPickaxe(plugin, hand)) {
            p.sendMessage(Text.color("&eThis pickaxe is already a Nerith Pickaxe."));
            return;
        }

        Items.makeSuperPickaxe(plugin, hand);
        p.getInventory().setItemInMainHand(hand);
        p.sendMessage(Text.color("&aYour pickaxe is now the &a&lNerith&f&lMc &f&lPickaxe&a!"));
    }

    // ---------- Helpers ----------

    private Mine requireMine(Player p, String name) {
        Mine mine = plugin.getMineManager().get(name);
        if (mine == null) {
            p.sendMessage(Text.color("&cMine not found: &f" + name));
        }
        return mine;
    }

    private void sendUsage(Player p) {
        p.sendMessage(Text.color("&e/minewand &7- get the selection wand"));
        p.sendMessage(Text.color("&e/mine create <name> &7- create a mine from Pos 1 and Pos 2"));
        p.sendMessage(Text.color("&e/mine remove <name> &7- delete a mine"));
        p.sendMessage(Text.color("&e/mine reset <name> &7- reset a mine now"));
        p.sendMessage(Text.color("&e/mine list &7- list mines"));
        p.sendMessage(Text.color("&e/minetime <name> <time> &7- set reset timer (e.g. 8m)"));
        p.sendMessage(Text.color("&e/mineblock <name> <Block1,Block2> &7- set blocks"));
        p.sendMessage(Text.color("&e/superpic &7- turn the held pickaxe into the super pickaxe"));
    }

    private static String join(String[] args, int from, int to) {
        return String.join(" ", Arrays.copyOfRange(args, from, to)).trim();
    }

    /** Parses "30s", "8m", "1h", "1m30s". Returns -1 if invalid. */
    private static long parseSeconds(String input) {
        String s = input.toLowerCase(Locale.ROOT);
        if (!s.matches("(\\d{1,6}[smh])+")) return -1;

        Matcher m = Pattern.compile("(\\d{1,6})([smh])").matcher(s);
        long total = 0;
        while (m.find()) {
            long n = Long.parseLong(m.group(1));
            total += switch (m.group(2)) {
                case "h" -> n * 3600L;
                case "m" -> n * 60L;
                default -> n;
            };
        }
        return total;
    }
}
