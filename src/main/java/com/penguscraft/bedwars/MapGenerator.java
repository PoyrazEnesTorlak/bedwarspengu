package com.penguscraft.bedwars;

import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Bed;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class MapGenerator {
    private MapGenerator() {
    }

    // İlk 4 takım köşelerde (Team modu için), sonraki 4 kenarlarda
    static final int[][] POS = {{-40, -40}, {40, -40}, {40, 40}, {-40, 40}, {0, -40}, {40, 0}, {0, 40}, {-40, 0}};
    static final int Y = 64;

    static void fill(World w, int x1, int z1, int x2, int z2, int y, Material m) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                w.getBlockAt(x, y, z).setType(m, false);
    }

    static String loc(World w, double x, double y, double z, float yaw) {
        return Util.ser(new Location(w, x, y, z, yaw, 0f));
    }

    static void placeBed(World w, int x, int y, int z, Material m) {
        Bed foot = (Bed) m.createBlockData();
        foot.setFacing(BlockFace.EAST);
        foot.setPart(Bed.Part.FOOT);
        w.getBlockAt(x, y, z).setBlockData(foot, false);
        Bed head = (Bed) m.createBlockData();
        head.setFacing(BlockFace.EAST);
        head.setPart(Bed.Part.HEAD);
        w.getBlockAt(x + 1, y, z).setBlockData(head, false);
    }

    public static void generate(PenguBedwars plugin, Player p, String name) {
        FileConfiguration cfg = plugin.getConfig();
        String folder = name + "_template";
        World w = Bukkit.getWorld(folder);
        if (w == null) {
            WorldCreator wc = new WorldCreator(folder);
            wc.type(WorldType.FLAT);
            wc.generatorSettings("{\"layers\":[{\"block\":\"minecraft:air\",\"height\":1}],\"biome\":\"minecraft:plains\"}");
            w = wc.createWorld();
        }
        if (w == null) {
            p.sendMessage("§cDünya oluşturulamadı.");
            return;
        }
        p.sendMessage("§eHarita üretiliyor, birkaç saniye sürebilir...");
        String base = "maps." + name + ".";

        // bekleme platformu
        fill(w, -6, -6, 6, 6, 120, Material.STONE_BRICKS);
        // orta ada
        fill(w, -4, -4, 4, 4, Y, Material.END_STONE);
        List<String> diamonds = new ArrayList<>();
        List<String> emeralds = new ArrayList<>();
        emeralds.add(loc(w, 0.5, Y + 1, 0.5, 0f));

        // elmas adaları + köprüler
        int[][] mid = {{20, 0}, {-20, 0}, {0, 20}, {0, -20}};
        for (int[] m : mid) {
            fill(w, m[0] - 3, m[1] - 3, m[0] + 3, m[1] + 3, Y, Material.END_STONE_BRICKS);
            int sx = Integer.signum(m[0]), sz = Integer.signum(m[1]);
            int far = Math.abs(m[0] + m[1]) - 4;
            for (int i = 5; i <= far; i++) {
                if (sx != 0) fill(w, sx * i, -1, sx * i, 1, Y, Material.END_STONE_BRICKS);
                else fill(w, -1, sz * i, 1, sz * i, Y, Material.END_STONE_BRICKS);
            }
            diamonds.add(loc(w, m[0] + 0.5, Y + 1, m[1] + 0.5, 0f));
        }
        // zümrüt adaları
        int[][] em = {{20, 20}, {-20, 20}, {20, -20}, {-20, -20}};
        for (int[] m : em) {
            fill(w, m[0] - 2, m[1] - 2, m[0] + 2, m[1] + 2, Y, Material.EMERALD_BLOCK);
            emeralds.add(loc(w, m[0] + 0.5, Y + 1, m[1] + 0.5, 0f));
        }

        // takım adaları
        TeamColor[] cols = TeamColor.values();
        for (int i = 0; i < 8; i++) {
            TeamColor c = cols[i];
            int px = POS[i][0], pz = POS[i][1];
            fill(w, px - 5, pz - 5, px + 5, pz + 5, Y, Material.STONE_BRICKS);
            fill(w, px - 1, pz - 1, px + 2, pz + 1, Y, c.wool);
            Material bedMat = Material.valueOf(c.wool.name().replace("_WOOL", "_BED"));
            placeBed(w, px, Y + 1, pz, bedMat);
            int ox = -Integer.signum(px) * 3, oz = -Integer.signum(pz) * 3;
            float yaw = (float) Math.toDegrees(Math.atan2(px, -pz));
            String t = base + "teams." + c.name() + ".";
            cfg.set(t + "spawn", loc(w, px + 0.5 + ox, Y + 1, pz + 0.5 + oz, yaw));
            cfg.set(t + "bed", Util.ser(new Location(w, px, Y + 1, pz)));
            cfg.set(t + "gen", loc(w, px + 0.5 - ox, Y + 1, pz + 0.5 - oz, yaw));
            cfg.set(t + "shop", loc(w, px - 3.5, Y + 1, pz + 0.5, yaw));
            cfg.set(t + "upgrade", loc(w, px + 4.5, Y + 1, pz + 0.5, yaw));
        }

        cfg.set(base + "template", folder);
        cfg.set(base + "waiting", loc(w, 0.5, 121, 0.5, 0f));
        cfg.set(base + "spectator", loc(w, 0.5, 90, 0.5, 0f));
        cfg.set(base + "void-y", 40.0);
        cfg.set(base + "diamond", diamonds);
        cfg.set(base + "emerald", emeralds);

        w.setSpawnLocation(0, Y + 1, 0);
        for (Player pl : new ArrayList<>(w.getPlayers())) pl.teleport(plugin.mainLobby());
        w.save();
        Bukkit.unloadWorld(w, true);
        plugin.saveConfig();
        plugin.loadMaps();
        p.sendMessage("§aHarita hazır: §f" + name + " §7(klasör: " + folder + ")");
        p.sendMessage("§7Kontrol için: §e/bwsetup info " + name + " §7- Solo, Double ve Team için HAZIR yazmalı.");
    }
}
