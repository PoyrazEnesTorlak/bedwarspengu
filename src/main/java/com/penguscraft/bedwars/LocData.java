package com.penguscraft.bedwars;

import org.bukkit.Location;
import org.bukkit.World;

public record LocData(double x, double y, double z, float yaw, float pitch) {
    public static LocData parse(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] p = s.split(";");
        if (p.length < 6) return null;
        try {
            return new LocData(Double.parseDouble(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]),
                    Float.parseFloat(p[4]), Float.parseFloat(p[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Location toLoc(World w) {
        return new Location(w, x, y, z, yaw, pitch);
    }
}
