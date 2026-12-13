package com.penguscraft.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SetupCommand implements CommandExecutor {
    private final PenguBedwars plugin;

    public SetupCommand(PenguBedwars plugin) {
        this.plugin = plugin;
    }

    private void help(Player p) {
        p.sendMessage("§6§lBedwars Kurulum");
        p.sendMessage("§e/bwsetup generate <harita> §7- OTOMATİK harita üretir (hepsini kendisi ayarlar)");
        p.sendMessage("§e/bwsetup create <harita> <klasör> §7- harita kaydı (klasör sunucu kök dizininde)");
        p.sendMessage("§e/bwsetup edit <harita> §7- şablon dünyayı yükle ve ışınlan (yoksa boş dünya açar)");
        p.sendMessage("§e/bwsetup waiting <harita> §7- bekleme noktası (haritanın içinde, yüksekte bir yer)");
        p.sendMessage("§e/bwsetup spectator <harita> §7- izleyici noktası");
        p.sendMessage("§e/bwsetup voidy <harita> §7- bulunduğun Y altı = boşluk (ölüm)");
        p.sendMessage("§e/bwsetup team <harita> <renk> <spawn|bed|gen|shop|upgrade>");
        p.sendMessage("§7  renkler: RED BLUE GREEN YELLOW AQUA WHITE PINK GRAY");
        p.sendMessage("§7  bed: yatağa bakarak yaz | diğerleri: durduğun yer");
        p.sendMessage("§e/bwsetup diamond <harita> / emerald <harita> §7- durduğun yere jeneratör ekler");
        p.sendMessage("§e/bwsetup cleargens <harita> <diamond|emerald>");
        p.sendMessage("§e/bwsetup save <harita> §7- dünyayı kaydet ve kapat (ŞART)");
        p.sendMessage("§e/bwsetup lobby §7- ana lobi noktası");
        p.sendMessage("§e/bwsetup info <harita> | reload");
    }

    private void saved(Player p, String msg) {
        plugin.saveConfig();
        plugin.loadMaps();
        p.sendMessage("§a" + msg);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Oyun içinden kullan.");
            return true;
        }
        if (!p.hasPermission("bedwars.admin")) {
            p.sendMessage("§cYetkin yok.");
            return true;
        }
        if (args.length == 0) {
            help(p);
            return true;
        }
        FileConfiguration cfg = plugin.getConfig();
        String sub = args[0].toLowerCase();
        if (sub.equals("lobby")) {
            cfg.set("main-lobby", Util.ser(p.getLocation()));
            saved(p, "Ana lobi ayarlandı.");
            return true;
        }
        if (sub.equals("reload")) {
            plugin.reloadConfig();
            plugin.loadMaps();
            p.sendMessage("§aYenilendi. Harita sayısı: " + plugin.maps.size());
            return true;
        }
        if (args.length < 2) {
            help(p);
            return true;
        }
        String map = args[1];
        String base = "maps." + map + ".";
        if (sub.equals("create")) {
            if (args.length < 3) {
                p.sendMessage("§c/bwsetup create <harita> <klasör>");
                return true;
            }
            cfg.set(base + "template", args[2]);
            saved(p, "Harita kaydedildi: " + map + " (klasör: " + args[2] + "). Şimdi /bwsetup edit " + map);
            return true;
        }
        if (sub.equals("generate")) {
            MapGenerator.generate(plugin, p, map);
            return true;
        }
        if (!cfg.contains("maps." + map)) {
            p.sendMessage("§cBöyle bir harita yok. Önce /bwsetup create");
            return true;
        }
        String template = cfg.getString(base + "template", map);
        switch (sub) {
            case "edit" -> {
                World w = Bukkit.getWorld(template);
                boolean fresh = !new File(Bukkit.getWorldContainer(), template).exists();
                if (w == null) {
                    WorldCreator wc = new WorldCreator(template);
                    if (fresh) {
                        wc.type(WorldType.FLAT);
                        wc.generatorSettings("{\"layers\":[{\"block\":\"minecraft:air\",\"height\":1}],\"biome\":\"minecraft:plains\"}");
                    }
                    w = wc.createWorld();
                }
                if (w == null) {
                    p.sendMessage("§cDünya yüklenemedi.");
                    return true;
                }
                w.setAutoSave(true);
                if (fresh) {
                    for (int x = -3; x <= 3; x++)
                        for (int z = -3; z <= 3; z++) w.getBlockAt(x, 64, z).setType(Material.STONE);
                    p.teleport(new Location(w, 0.5, 65, 0.5));
                } else {
                    p.teleport(w.getSpawnLocation());
                }
                p.setGameMode(GameMode.CREATIVE);
                p.setAllowFlight(true);
                p.sendMessage("§aDüzenleme dünyasındasın. İşin bitince §e/bwsetup save " + map);
            }
            case "waiting" -> {
                cfg.set(base + "waiting", Util.ser(p.getLocation()));
                saved(p, "Bekleme noktası ayarlandı.");
            }
            case "spectator" -> {
                cfg.set(base + "spectator", Util.ser(p.getLocation()));
                saved(p, "İzleyici noktası ayarlandı.");
            }
            case "voidy" -> {
                cfg.set(base + "void-y", p.getLocation().getY());
                saved(p, "Boşluk Y seviyesi: " + p.getLocation().getY());
            }
            case "team" -> {
                if (args.length < 4) {
                    p.sendMessage("§c/bwsetup team <harita> <renk> <spawn|bed|gen|shop|upgrade>");
                    return true;
                }
                TeamColor c;
                try {
                    c = TeamColor.valueOf(args[2].toUpperCase());
                } catch (IllegalArgumentException e) {
                    p.sendMessage("§cGeçersiz renk.");
                    return true;
                }
                String part = args[3].toLowerCase();
                if (!List.of(MapData.PARTS).contains(part)) {
                    p.sendMessage("§cGeçersiz parça.");
                    return true;
                }
                Location loc = p.getLocation();
                if (part.equals("bed")) {
                    Block b = p.getTargetBlockExact(6);
                    if (b == null || !Tag.BEDS.isTagged(b.getType())) {
                        p.sendMessage("§cBir yatağa bakmalısın!");
                        return true;
                    }
                    loc = b.getLocation();
                }
                cfg.set(base + "teams." + c.name() + "." + part, Util.ser(loc));
                saved(p, c.tr + " takımı - " + part + " ayarlandı.");
            }
            case "diamond", "emerald" -> {
                List<String> l = new ArrayList<>(cfg.getStringList(base + sub));
                l.add(Util.ser(p.getLocation()));
                cfg.set(base + sub, l);
                saved(p, sub + " jeneratörü eklendi (toplam " + l.size() + ").");
            }
            case "cleargens" -> {
                if (args.length < 3) return true;
                cfg.set(base + args[2].toLowerCase(), new ArrayList<String>());
                saved(p, "Temizlendi.");
            }
            case "save" -> {
                World w = Bukkit.getWorld(template);
                if (w == null) {
                    p.sendMessage("§cBu şablon dünyası zaten kapalı.");
                    return true;
                }
                for (Player pl : new ArrayList<>(w.getPlayers())) {
                    pl.teleport(plugin.mainLobby());
                    pl.setGameMode(GameMode.SURVIVAL);
                }
                w.save();
                Bukkit.unloadWorld(w, true);
                p.sendMessage("§aDünya kaydedildi ve kapatıldı. Harita artık kullanıma hazır.");
            }
            case "info" -> {
                MapData m = plugin.maps.get(map);
                if (m == null) return true;
                p.sendMessage("§6Harita: §f" + map + " §7(klasör: " + m.template + ")");
                p.sendMessage("§7Bekleme: " + (m.waiting != null ? "§a✔" : "§c✘") + " §7İzleyici: " + (m.spectator != null ? "§a✔" : "§c✘")
                        + " §7Elmas gen: §f" + m.diamond.size() + " §7Zümrüt gen: §f" + m.emerald.size() + " §7Void Y: §f" + m.voidY);
                p.sendMessage("§7Tamamlanan takımlar: §f" + m.completeTeams().size() + " §7" + m.completeTeams());
                for (BwMode md : BwMode.values())
                    p.sendMessage("§7" + md.display + ": " + (m.validFor(md) ? "§aHAZIR" : "§cEksik (" + md.teamCount + " takım gerekir)"));
            }
            default -> help(p);
        }
        return true;
    }
}
