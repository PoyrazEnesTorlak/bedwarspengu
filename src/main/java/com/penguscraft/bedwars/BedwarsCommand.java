package com.penguscraft.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class BedwarsCommand implements CommandExecutor {
    private final PenguBedwars plugin;

    public BedwarsCommand(PenguBedwars plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Bu komut sadece oyuncular içindir.");
            return true;
        }
        if (args.length == 0) {
            openMenu(p);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "leave", "lobi", "cik" -> {
                Arena a = plugin.arenas.get(p);
                if (a == null) p.sendMessage("§cBir oyunda değilsin.");
                else a.leave(p);
            }
            case "solo" -> plugin.arenas.join(p, BwMode.SOLO);
            case "double" -> plugin.arenas.join(p, BwMode.DOUBLE);
            case "team" -> plugin.arenas.join(p, BwMode.TEAM);
            default -> openMenu(p);
        }
        return true;
    }

    public void openMenu(Player p) {
        BwHolder h = new BwHolder("mode");
        Inventory inv = Bukkit.createInventory(h, 27, Util.c("§8Bed Wars"));
        h.set(inv);
        BwMode[] modes = BwMode.values();
        Material[] icons = {Material.IRON_SWORD, Material.GOLDEN_SWORD, Material.DIAMOND_SWORD};
        int[] slots = {11, 13, 15};
        for (int i = 0; i < modes.length; i++) {
            BwMode m = modes[i];
            inv.setItem(slots[i], Util.item(icons[i], 1, "§a§l" + m.display + " §7(" + m.short_ + ")",
                    "§7Maksimum oyuncu: §f" + m.max,
                    "§7Takım: §f" + m.teamCount + " x " + m.teamSize,
                    "§7Sırada bekleyen: §a" + plugin.arenas.queued(m),
                    "", "§eKatılmak için tıkla!"));
        }
        p.openInventory(inv);
    }
}
