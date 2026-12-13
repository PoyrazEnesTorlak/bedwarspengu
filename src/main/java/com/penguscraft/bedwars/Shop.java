package com.penguscraft.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.UUID;

public final class Shop {
    private Shop() {
    }

    record Item(String id, Material icon, int amount, String name, Material costMat, int cost) {
    }

    record Price(Material mat, int amt) {
    }

    static final Material I = Material.IRON_INGOT, G = Material.GOLD_INGOT, D = Material.DIAMOND, E = Material.EMERALD;

    static final List<Item> ITEMS = List.of(
            new Item("wool", Material.WHITE_WOOL, 16, "§fYün", I, 4),
            new Item("planks", Material.OAK_PLANKS, 16, "§fTahta", G, 4),
            new Item("endstone", Material.END_STONE, 12, "§fEnd Taşı", I, 24),
            new Item("glass", Material.GLASS, 4, "§fSağlam Cam", I, 12),
            new Item("ladder", Material.LADDER, 16, "§fMerdiven", I, 4),
            new Item("stonesword", Material.STONE_SWORD, 1, "§fTaş Kılıç", I, 10),
            new Item("ironsword", Material.IRON_SWORD, 1, "§fDemir Kılıç", G, 7),
            new Item("diamondsword", Material.DIAMOND_SWORD, 1, "§fElmas Kılıç", E, 4),
            new Item("knock", Material.STICK, 1, "§fİtme Sopası", G, 5),
            new Item("armor1", Material.CHAINMAIL_BOOTS, 1, "§fZincir Zırh", I, 40),
            new Item("armor2", Material.IRON_BOOTS, 1, "§fDemir Zırh", G, 12),
            new Item("armor3", Material.DIAMOND_BOOTS, 1, "§fElmas Zırh", E, 6),
            new Item("bow", Material.BOW, 1, "§fYay", G, 12),
            new Item("arrow", Material.ARROW, 6, "§fOk", G, 2),
            new Item("shears", Material.SHEARS, 1, "§fMakas", I, 20),
            new Item("pick", Material.WOODEN_PICKAXE, 1, "§fKazma", I, 10),
            new Item("axe", Material.WOODEN_AXE, 1, "§fBalta", I, 10),
            new Item("gapple", Material.GOLDEN_APPLE, 1, "§fAltın Elma", G, 3),
            new Item("fireball", Material.FIRE_CHARGE, 1, "§fAteş Topu", I, 40),
            new Item("tnt", Material.TNT, 1, "§fTNT", G, 4),
            new Item("pearl", Material.ENDER_PEARL, 1, "§fEnder İncisi", E, 4),
            new Item("water", Material.WATER_BUCKET, 1, "§fSu Kovası", G, 3),
            new Item("speed", Material.POTION, 1, "§fHız İksiri (45sn)", E, 1),
            new Item("jump", Material.POTION, 1, "§fZıplama İksiri (45sn)", E, 1)
    );

    static final Material[] PICKS = {Material.WOODEN_PICKAXE, Material.IRON_PICKAXE, Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE};
    static final Material[] AXES = {Material.WOODEN_AXE, Material.IRON_AXE, Material.GOLDEN_AXE, Material.DIAMOND_AXE};
    static final String[] TOOL_NAMES = {"Odun", "Demir", "Altın", "Elmas"};
    static final Material[] TOOL_COST_MAT = {I, I, G, G};
    static final int[] TOOL_COST = {10, 10, 3, 6};
    static final int[] EFF = {1, 2, 2, 3};

    // ---------- Eşya market ----------
    static int slot(int i) {
        return 10 + (i / 7) * 9 + (i % 7);
    }

    static int indexOf(int slot) {
        int r = slot - 10;
        if (r < 0) return -1;
        int row = r / 9, col = r % 9;
        if (col > 6) return -1;
        int idx = row * 7 + col;
        return idx < ITEMS.size() ? idx : -1;
    }

    static Price price(Item it, PlayerData d) {
        if (it.id.equals("pick")) {
            int t = Math.min(d.pick + 1, 4);
            return new Price(TOOL_COST_MAT[t - 1], TOOL_COST[t - 1]);
        }
        if (it.id.equals("axe")) {
            int t = Math.min(d.axe + 1, 4);
            return new Price(TOOL_COST_MAT[t - 1], TOOL_COST[t - 1]);
        }
        return new Price(it.costMat, it.cost);
    }

    static ItemStack icon(Item it, PlayerData d, BwTeam t) {
        Material mat = it.icon;
        String name = it.name;
        int amt = it.amount;
        if (it.id.equals("wool")) mat = t.color.wool;
        if (it.id.equals("pick")) {
            int nt = Math.min(d.pick + 1, 4);
            mat = PICKS[nt - 1];
            name = "§f" + TOOL_NAMES[nt - 1] + " Kazma";
        }
        if (it.id.equals("axe")) {
            int nt = Math.min(d.axe + 1, 4);
            mat = AXES[nt - 1];
            name = "§f" + TOOL_NAMES[nt - 1] + " Balta";
        }
        Price p = price(it, d);
        return Util.item(mat, amt, name, "§7Fiyat: §f" + p.amt + " " + Util.name(p.mat), "", "§eSatın almak için tıkla!");
    }

    public static void openItems(Player p, Arena a) {
        PlayerData d = a.data.get(p.getUniqueId());
        BwTeam t = a.teamOf.get(p.getUniqueId());
        if (d == null || t == null) return;
        BwHolder h = new BwHolder("shop");
        Inventory inv = Bukkit.createInventory(h, 54, Util.c("§8Eşya Market"));
        h.set(inv);
        refresh(inv, d, t);
        p.openInventory(inv);
    }

    static void refresh(Inventory inv, PlayerData d, BwTeam t) {
        for (int i = 0; i < ITEMS.size(); i++) inv.setItem(slot(i), icon(ITEMS.get(i), d, t));
    }

    public static void clickItems(Player p, Arena a, int slot) {
        int idx = indexOf(slot);
        if (idx < 0) return;
        buy(p, a, ITEMS.get(idx));
        PlayerData d = a.data.get(p.getUniqueId());
        BwTeam t = a.teamOf.get(p.getUniqueId());
        if (d != null && t != null) refresh(p.getOpenInventory().getTopInventory(), d, t);
    }

    static int swordRank(Material m) {
        return switch (m) {
            case WOODEN_SWORD -> 0;
            case STONE_SWORD -> 1;
            case IRON_SWORD -> 2;
            case DIAMOND_SWORD -> 3;
            default -> -1;
        };
    }

    static ItemStack sword(Material m, BwTeam t) {
        ItemStack s = Util.unbreakable(new ItemStack(m));
        if (t.sharp > 0) s.addUnsafeEnchantment(Enchantment.SHARPNESS, 1);
        return s;
    }

    static ItemStack tool(int tier, boolean pick) {
        ItemStack s = Util.unbreakable(new ItemStack(pick ? PICKS[tier - 1] : AXES[tier - 1]));
        s.addUnsafeEnchantment(Enchantment.EFFICIENCY, EFF[tier - 1]);
        return s;
    }

    static void buy(Player p, Arena a, Item it) {
        UUID u = p.getUniqueId();
        PlayerData d = a.data.get(u);
        BwTeam t = a.teamOf.get(u);
        if (d == null || t == null || d.dead || d.eliminated) return;
        PlayerInventory inv = p.getInventory();
        Price pr = price(it, d);
        if (Util.count(inv, pr.mat) < pr.amt) {
            p.sendMessage("§cYeterli kaynağın yok! Gerekli: §f" + pr.amt + " " + Util.name(pr.mat));
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        String id = it.id;
        boolean needsSpace = !(id.startsWith("armor") || id.equals("speed") || id.equals("jump"));
        if (needsSpace && inv.firstEmpty() == -1) {
            p.sendMessage("§cEnvanterin dolu!");
            return;
        }
        switch (id) {
            case "wool" -> inv.addItem(new ItemStack(t.color.wool, it.amount));
            case "stonesword", "ironsword", "diamondsword" -> {
                int rank = swordRank(it.icon);
                int best = -1;
                for (ItemStack s : inv.getContents()) if (s != null) best = Math.max(best, swordRank(s.getType()));
                if (best >= rank) {
                    p.sendMessage("§cZaten daha iyi bir kılıcın var!");
                    return;
                }
                inv.remove(Material.WOODEN_SWORD);
                inv.remove(Material.STONE_SWORD);
                inv.remove(Material.IRON_SWORD);
                inv.addItem(sword(it.icon, t));
            }
            case "knock" -> {
                ItemStack s = Util.item(Material.STICK, 1, "§aİtme Sopası");
                s.addUnsafeEnchantment(Enchantment.KNOCKBACK, 1);
                inv.addItem(s);
            }
            case "armor1", "armor2", "armor3" -> {
                int tier = id.charAt(5) - '0';
                if (d.armorTier >= tier) {
                    p.sendMessage("§cBu zırha ya da daha iyisine zaten sahipsin!");
                    return;
                }
                d.armorTier = tier;
                a.applyArmor(p);
            }
            case "bow" -> inv.addItem(Util.unbreakable(new ItemStack(Material.BOW)));
            case "shears" -> {
                if (d.shears) {
                    p.sendMessage("§cZaten makasın var!");
                    return;
                }
                d.shears = true;
                inv.addItem(Util.unbreakable(new ItemStack(Material.SHEARS)));
            }
            case "pick" -> {
                if (d.pick >= 4) {
                    p.sendMessage("§cMaksimum seviye!");
                    return;
                }
                d.pick++;
                for (Material m : PICKS) inv.remove(m);
                inv.addItem(tool(d.pick, true));
            }
            case "axe" -> {
                if (d.axe >= 4) {
                    p.sendMessage("§cMaksimum seviye!");
                    return;
                }
                d.axe++;
                for (Material m : AXES) inv.remove(m);
                inv.addItem(tool(d.axe, false));
            }
            case "speed" -> p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 900, 1));
            case "jump" -> p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 900, 4));
            default -> inv.addItem(new ItemStack(it.icon, it.amount));
        }
        Util.remove(inv, pr.mat, pr.amt);
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        p.sendMessage("§aSatın alındı: §f" + it.name.replaceAll("§.", ""));
    }

    // ---------- Takım yükseltmeleri ----------
    static final String[] UP_IDS = {"sharp", "prot", "haste", "forge", "heal"};
    static final String[] UP_NAMES = {"Keskin Kılıçlar", "Güçlendirilmiş Zırh", "Maniac Miner", "Demirci (Forge)", "İyileştirme Havuzu"};
    static final String[] UP_DESC = {"Takımın kılıçlarına Keskinlik I", "Takımın zırhına Koruma", "Takıma Acele (Haste)",
            "Takım jeneratörünü hızlandırır", "Üssünde yenilenme verir"};
    static final Material[] UP_ICONS = {Material.IRON_SWORD, Material.IRON_CHESTPLATE, Material.GOLDEN_PICKAXE, Material.FURNACE, Material.BEACON};
    static final int[][] UP_COSTS = {{4}, {2, 4, 8, 16}, {2, 4}, {2, 4, 6, 8}, {1}};

    static int level(BwTeam t, int i) {
        return switch (i) {
            case 0 -> t.sharp;
            case 1 -> t.prot;
            case 2 -> t.haste;
            case 3 -> t.forge;
            default -> t.heal;
        };
    }

    static void setLevel(BwTeam t, int i, int v) {
        switch (i) {
            case 0 -> t.sharp = v;
            case 1 -> t.prot = v;
            case 2 -> t.haste = v;
            case 3 -> t.forge = v;
            default -> t.heal = v;
        }
    }

    static void refreshUp(Inventory inv, BwTeam t) {
        for (int i = 0; i < UP_IDS.length; i++) {
            int lv = level(t, i);
            int max = UP_COSTS[i].length;
            String line = lv >= max ? "§aMaksimum seviye!" : "§7Fiyat: §b" + UP_COSTS[i][lv] + " Elmas";
            inv.setItem(10 + i, Util.item(UP_ICONS[i], Math.max(1, lv), "§e" + UP_NAMES[i],
                    "§7" + UP_DESC[i], "§7Seviye: §f" + lv + "/" + max, "", line));
        }
    }

    public static void openUpgrades(Player p, Arena a) {
        BwTeam t = a.teamOf.get(p.getUniqueId());
        if (t == null) return;
        BwHolder h = new BwHolder("upgrades");
        Inventory inv = Bukkit.createInventory(h, 27, Util.c("§8Takım Yükseltmeleri"));
        h.set(inv);
        refreshUp(inv, t);
        p.openInventory(inv);
    }

    public static void clickUpgrade(Player p, Arena a, int slot) {
        int i = slot - 10;
        if (i < 0 || i >= UP_IDS.length) return;
        BwTeam t = a.teamOf.get(p.getUniqueId());
        PlayerData d = a.data.get(p.getUniqueId());
        if (t == null || d == null || d.dead || d.eliminated) return;
        int lv = level(t, i);
        if (lv >= UP_COSTS[i].length) {
            p.sendMessage("§cBu yükseltme maksimum seviyede!");
            return;
        }
        int cost = UP_COSTS[i][lv];
        if (Util.count(p.getInventory(), D) < cost) {
            p.sendMessage("§cYeterli elmasın yok! Gerekli: §b" + cost + " Elmas");
            p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        Util.remove(p.getInventory(), D, cost);
        setLevel(t, i, lv + 1);
        a.refreshTeam(t);
        a.teamMessage(t, "§a" + p.getName() + " §7satın aldı: §e" + UP_NAMES[i] + " §7(Seviye " + (lv + 1) + ")");
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        refreshUp(p.getOpenInventory().getTopInventory(), t);
    }
}
