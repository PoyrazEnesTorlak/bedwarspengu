package com.penguscraft.bedwars;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Util {
    private Util() {
    }

    public static Component c(String s) {
        return LegacyComponentSerializer.legacySection().deserialize(s).decoration(TextDecoration.ITALIC, false);
    }

    public static String ser(Location l) {
        return String.format(Locale.ROOT, "%s;%.2f;%.2f;%.2f;%.1f;%.1f", l.getWorld().getName(),
                l.getX(), l.getY(), l.getZ(), l.getYaw(), l.getPitch());
    }

    public static String name(Material m) {
        return switch (m) {
            case IRON_INGOT -> "§fDemir";
            case GOLD_INGOT -> "§6Altın";
            case DIAMOND -> "§bElmas";
            case EMERALD -> "§aZümrüt";
            default -> m.name();
        };
    }

    public static ItemStack item(Material m, int amt, String name, String... lore) {
        ItemStack i = new ItemStack(m, amt);
        ItemMeta mt = i.getItemMeta();
        mt.displayName(c(name));
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>();
            for (String s : lore) l.add(c(s));
            mt.lore(l);
        }
        mt.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
        i.setItemMeta(mt);
        return i;
    }

    public static ItemStack unbreakable(ItemStack i) {
        ItemMeta mt = i.getItemMeta();
        mt.setUnbreakable(true);
        mt.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ATTRIBUTES);
        i.setItemMeta(mt);
        return i;
    }

    public static int count(Inventory inv, Material m) {
        int n = 0;
        for (ItemStack i : inv.getContents()) if (i != null && i.getType() == m) n += i.getAmount();
        return n;
    }

    public static void remove(Inventory inv, Material m, int amt) {
        for (int s = 0; s < inv.getSize() && amt > 0; s++) {
            ItemStack i = inv.getItem(s);
            if (i == null || i.getType() != m) continue;
            if (i.getAmount() <= amt) {
                amt -= i.getAmount();
                inv.setItem(s, null);
            } else {
                i.setAmount(i.getAmount() - amt);
                inv.setItem(s, i);
                amt = 0;
            }
        }
    }

    public static void copyDir(Path src, Path dst) throws IOException {
        Files.walkFileTree(src, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) throws IOException {
                Files.createDirectories(dst.resolve(src.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                String n = f.getFileName().toString();
                if (!n.equals("uid.dat") && !n.equals("session.lock")) {
                    Files.copy(f, dst.resolve(src.relativize(f).toString()), StandardCopyOption.REPLACE_EXISTING);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public static void deleteDir(Path p) {
        try {
            if (!Files.exists(p)) return;
            Files.walkFileTree(p, new SimpleFileVisitor<Path>() {
                @Override
                public FileVisitResult visitFile(Path f, BasicFileAttributes a) throws IOException {
                    Files.deleteIfExists(f);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path d, IOException e) throws IOException {
                    Files.deleteIfExists(d);
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ignored) {
        }
    }
}
