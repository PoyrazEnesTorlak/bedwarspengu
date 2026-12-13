package com.penguscraft.bedwars;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

public class MapData {
    public static final String[] PARTS = {"spawn", "bed", "gen", "shop", "upgrade"};

    public final String name;
    public String template;
    public LocData waiting, spectator;
    public double voidY = -10;
    public final List<LocData> diamond = new ArrayList<>();
    public final List<LocData> emerald = new ArrayList<>();
    public final Map<TeamColor, Map<String, LocData>> teams = new EnumMap<>(TeamColor.class);

    public MapData(String name) {
        this.name = name;
    }

    public static MapData load(String name, ConfigurationSection s) {
        MapData m = new MapData(name);
        m.template = s.getString("template", name);
        m.waiting = LocData.parse(s.getString("waiting"));
        m.spectator = LocData.parse(s.getString("spectator"));
        m.voidY = s.getDouble("void-y", -10);
        for (String x : s.getStringList("diamond")) {
            LocData l = LocData.parse(x);
            if (l != null) m.diamond.add(l);
        }
        for (String x : s.getStringList("emerald")) {
            LocData l = LocData.parse(x);
            if (l != null) m.emerald.add(l);
        }
        ConfigurationSection ts = s.getConfigurationSection("teams");
        if (ts != null) {
            for (String k : ts.getKeys(false)) {
                TeamColor c;
                try {
                    c = TeamColor.valueOf(k.toUpperCase());
                } catch (IllegalArgumentException e) {
                    continue;
                }
                Map<String, LocData> mp = new HashMap<>();
                for (String f : PARTS) {
                    LocData l = LocData.parse(ts.getString(k + "." + f));
                    if (l != null) mp.put(f, l);
                }
                m.teams.put(c, mp);
            }
        }
        return m;
    }

    public List<TeamColor> completeTeams() {
        List<TeamColor> r = new ArrayList<>();
        for (TeamColor c : TeamColor.values()) {
            Map<String, LocData> mp = teams.get(c);
            if (mp != null && mp.size() == PARTS.length) r.add(c);
        }
        return r;
    }

    public boolean validFor(BwMode mode) {
        return waiting != null && spectator != null && template != null && completeTeams().size() >= mode.teamCount;
    }
}
