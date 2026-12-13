package com.penguscraft.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class PenguBedwars extends JavaPlugin {
    public final Map<String, MapData> maps = new LinkedHashMap<>();
    public ArenaManager arenas;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadMaps();
        File[] files = Bukkit.getWorldContainer().listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory() && f.getName().startsWith("bw_game_")) Util.deleteDir(f.toPath());
            }
        }
        arenas = new ArenaManager(this);
        BedwarsCommand cmd = new BedwarsCommand(this);
        getCommand("bedwars").setExecutor(cmd);
        getCommand("bwsetup").setExecutor(new SetupCommand(this));
        Bukkit.getPluginManager().registerEvents(new BwListener(this), this);
        getLogger().info("PenguBedwars aktif! Yüklenen harita sayısı: " + maps.size());
    }

    @Override
    public void onDisable() {
        if (arenas != null) arenas.shutdown();
    }

    public void loadMaps() {
        maps.clear();
        ConfigurationSection s = getConfig().getConfigurationSection("maps");
        if (s == null) return;
        for (String n : s.getKeys(false)) {
            ConfigurationSection ms = s.getConfigurationSection(n);
            if (ms != null) maps.put(n, MapData.load(n, ms));
        }
    }

    public Location mainLobby() {
        String s = getConfig().getString("main-lobby", "");
        LocData l = LocData.parse(s);
        if (l != null) {
            World w = Bukkit.getWorld(s.split(";")[0]);
            if (w != null) return l.toLoc(w);
        }
        return Bukkit.getWorlds().get(0).getSpawnLocation();
    }
}
