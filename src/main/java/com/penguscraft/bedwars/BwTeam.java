package com.penguscraft.bedwars;

import org.bukkit.Location;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class BwTeam {
    public final TeamColor color;
    public final Location spawn, bed, gen, shop, upgrade;
    public boolean bedAlive = true;
    public final Set<UUID> members = new LinkedHashSet<>();
    public int sharp, prot, haste, forge, heal;
    public double ironAcc, goldAcc, emAcc;

    public BwTeam(TeamColor color, Location spawn, Location bed, Location gen, Location shop, Location upgrade) {
        this.color = color;
        this.spawn = spawn;
        this.bed = bed;
        this.gen = gen;
        this.shop = shop;
        this.upgrade = upgrade;
    }
}
