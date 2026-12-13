package com.penguscraft.bedwars;

import org.bukkit.Color;
import org.bukkit.Material;

public enum TeamColor {
    RED("Kırmızı", "§c", Material.RED_WOOL, Color.RED),
    BLUE("Mavi", "§9", Material.BLUE_WOOL, Color.BLUE),
    GREEN("Yeşil", "§a", Material.LIME_WOOL, Color.LIME),
    YELLOW("Sarı", "§e", Material.YELLOW_WOOL, Color.YELLOW),
    AQUA("Turkuaz", "§b", Material.CYAN_WOOL, Color.AQUA),
    WHITE("Beyaz", "§f", Material.WHITE_WOOL, Color.WHITE),
    PINK("Pembe", "§d", Material.PINK_WOOL, Color.FUCHSIA),
    GRAY("Gri", "§8", Material.GRAY_WOOL, Color.GRAY);

    public final String tr, chat;
    public final Material wool;
    public final Color armor;

    TeamColor(String tr, String chat, Material wool, Color armor) {
        this.tr = tr;
        this.chat = chat;
        this.wool = wool;
        this.armor = armor;
    }
}
