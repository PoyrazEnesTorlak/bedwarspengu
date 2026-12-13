package com.penguscraft.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class ArenaManager {
    final PenguBedwars plugin;
    final List<Arena> arenas = new ArrayList<>();
    int counter = 0;

    public ArenaManager(PenguBedwars plugin) {
        this.plugin = plugin;
    }

    public Arena get(Player p) {
        for (Arena a : arenas) if (a.players.contains(p.getUniqueId())) return a;
        return null;
    }

    public Arena byWorld(World w) {
        if (w == null) return null;
        for (Arena a : arenas) if (a.world.equals(w)) return a;
        return null;
    }

    public int queued(BwMode m) {
        int n = 0;
        for (Arena a : arenas) if (a.mode == m) n += a.players.size();
        return n;
    }

    public void join(Player p, BwMode mode) {
        if (get(p) != null) {
            p.sendMessage("§cZaten bir oyundasın! Çıkmak için §e/bedwars leave");
            return;
        }
        Arena target = null;
        for (Arena a : arenas) {
            if (a.mode == mode && (a.state == Arena.State.WAITING || a.state == Arena.State.STARTING)
                    && a.players.size() < mode.max) {
                if (target == null || a.players.size() > target.players.size()) target = a;
            }
        }
        if (target == null) target = create(mode, p);
        if (target == null) return;
        target.addPlayer(p);
    }

    private Arena create(BwMode mode, Player p) {
        List<MapData> valid = new ArrayList<>();
        for (MapData m : plugin.maps.values()) if (m.validFor(mode)) valid.add(m);
        if (valid.isEmpty()) {
            p.sendMessage("§cBu mod için hazır harita yok. §7(Yönetici: /bwsetup info <harita>)");
            return null;
        }
        MapData map = valid.get(ThreadLocalRandom.current().nextInt(valid.size()));
        File src = new File(Bukkit.getWorldContainer(), map.template);
        if (!src.isDirectory()) {
            p.sendMessage("§cHarita şablon klasörü bulunamadı: " + map.template);
            return null;
        }
        if (Bukkit.getWorld(map.template) != null) {
            p.sendMessage("§cBu harita şu an düzenleme modunda. Yönetici /bwsetup save yapmalı.");
            return null;
        }
        String id = "bw_game_" + (++counter) + "_" + (System.currentTimeMillis() % 100000);
        File dst = new File(Bukkit.getWorldContainer(), id);
        try {
            Util.copyDir(src.toPath(), dst.toPath());
        } catch (IOException ex) {
            plugin.getLogger().severe("Dünya kopyalanamadı: " + ex.getMessage());
            p.sendMessage("§cHarita oluşturulamadı, yöneticiye haber ver.");
            Util.deleteDir(dst.toPath());
            return null;
        }
        World w = new WorldCreator(id).environment(World.Environment.NORMAL).createWorld();
        if (w == null) {
            Util.deleteDir(dst.toPath());
            p.sendMessage("§cDünya yüklenemedi.");
            return null;
        }
        Arena a = new Arena(plugin, id, mode, map, w);
        arenas.add(a);
        return a;
    }

    public void dispose(Arena a) {
        arenas.remove(a);
        a.disposeWorld();
    }

    public void shutdown() {
        for (Arena a : new ArrayList<>(arenas)) a.close();
    }
}
