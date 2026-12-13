package com.penguscraft.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.util.*;

public class Arena {
    public enum State {WAITING, STARTING, PLAYING, ENDING}

    final PenguBedwars plugin;
    final String id;
    final BwMode mode;
    final MapData map;
    final World world;
    State state = State.WAITING;

    final Set<UUID> players = new LinkedHashSet<>();
    final Map<UUID, PlayerData> data = new HashMap<>();
    final Map<UUID, Board> boards = new HashMap<>();
    final List<BwTeam> teams = new ArrayList<>();
    final Map<UUID, BwTeam> teamOf = new HashMap<>();
    final Set<Long> placed = new HashSet<>();
    final Set<UUID> shopNpcs = new HashSet<>();
    final Set<UUID> upgNpcs = new HashSet<>();
    final Location waitingLoc, specLoc;
    final List<Location> diamondGens = new ArrayList<>();
    final List<Location> emeraldGens = new ArrayList<>();

    BukkitTask task;
    int countdown, seconds, diaTier = 1, emTier = 1, diaTimer, emTimer;
    boolean closed;

    static final int[] DIA_INT = {30, 23, 12};
    static final int[] EM_INT = {65, 50, 30};
    static final double[] FORGE = {1, 1.5, 2, 2, 3};
    static final int BED_GONE = 1200, MAX_TIME = 1800;

    Arena(PenguBedwars plugin, String id, BwMode mode, MapData map, World world) {
        this.plugin = plugin;
        this.id = id;
        this.mode = mode;
        this.map = map;
        this.world = world;
        this.waitingLoc = map.waiting.toLoc(world);
        this.specLoc = map.spectator.toLoc(world);
        for (LocData l : map.diamond) diamondGens.add(l.toLoc(world));
        for (LocData l : map.emerald) emeraldGens.add(l.toLoc(world));
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setTime(6000);
        world.setStorm(false);
        world.setDifficulty(Difficulty.NORMAL);
        world.setAutoSave(false);
    }

    // ---------- yardımcılar ----------
    PlayerData data(Player p) {
        return data.get(p.getUniqueId());
    }

    void broadcast(String m) {
        for (UUID u : players) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) p.sendMessage(m);
        }
    }

    void teamMessage(BwTeam t, String m) {
        for (UUID u : t.members) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) p.sendMessage(m);
        }
    }

    boolean sameTeam(Player a, Player b) {
        BwTeam t = teamOf.get(a.getUniqueId());
        return t != null && t == teamOf.get(b.getUniqueId());
    }

    int aliveMembers(BwTeam t) {
        int n = 0;
        for (UUID u : t.members) {
            PlayerData d = data.get(u);
            if (d != null && !d.eliminated) n++;
        }
        return n;
    }

    Player lastKiller(Player v) {
        PlayerData d = data(v);
        if (d == null || d.lastDamager == null || System.currentTimeMillis() - d.lastDamageTime > 15000) return null;
        Player k = Bukkit.getPlayer(d.lastDamager);
        if (k == null || k == v || !players.contains(k.getUniqueId())) return null;
        return k;
    }

    void cancelTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    void clearPlayer(Player p) {
        p.getInventory().clear();
        for (PotionEffect e : new ArrayList<>(p.getActivePotionEffects())) p.removePotionEffect(e.getType());
        p.setHealth(20);
        p.setFoodLevel(20);
        p.setFireTicks(0);
        p.setFallDistance(0);
        p.setLevel(0);
    }

    // ---------- giriş / çıkış ----------
    void addPlayer(Player p) {
        UUID u = p.getUniqueId();
        players.add(u);
        data.put(u, new PlayerData());
        boards.put(u, new Board(p));
        clearPlayer(p);
        p.setGameMode(GameMode.ADVENTURE);
        p.teleport(waitingLoc);
        p.getInventory().setItem(8, Util.item(Material.RED_BED, 1, "§cLobiye Dön §7(Sağ Tık)"));
        broadcast("§e" + p.getName() + " §7katıldı §a(" + players.size() + "/" + mode.max + ")");
        int min = plugin.getConfig().getInt("min-players", 2);
        if (state == State.WAITING && players.size() >= min) startCountdown();
        else if (state == State.STARTING && players.size() >= mode.max) countdown = Math.min(countdown, 10);
        updateBoards();
    }

    void leave(Player p) {
        UUID u = p.getUniqueId();
        if (!players.remove(u)) return;
        BwTeam t = teamOf.remove(u);
        if (t != null) t.members.remove(u);
        data.remove(u);
        Board b = boards.remove(u);
        if (b != null) b.remove(p);
        clearPlayer(p);
        p.setGameMode(GameMode.SURVIVAL);
        p.teleport(plugin.mainLobby());
        if (state == State.WAITING || state == State.STARTING) {
            broadcast("§e" + p.getName() + " §7ayrıldı §a(" + players.size() + "/" + mode.max + ")");
        } else if (state == State.PLAYING) {
            broadcast("§e" + p.getName() + " §7oyundan ayrıldı.");
        }
        if (players.isEmpty()) {
            if (!closed) close();
            return;
        }
        if (state == State.PLAYING) checkWin();
        updateBoards();
    }

    void close() {
        if (closed) return;
        closed = true;
        cancelTask();
        for (UUID u : new ArrayList<>(players)) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) leave(p);
            else players.remove(u);
        }
        plugin.arenas.dispose(this);
    }

    void disposeWorld() {
        Location lobby = plugin.mainLobby();
        for (Player p : new ArrayList<>(world.getPlayers())) p.teleport(lobby);
        File folder = world.getWorldFolder();
        boolean ok = Bukkit.unloadWorld(world, false);
        if (!ok) plugin.getLogger().warning("Dünya boşaltılamadı: " + id);
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> Util.deleteDir(folder.toPath()));
        } else {
            Util.deleteDir(folder.toPath());
        }
    }

    // ---------- lobi ----------
    void startCountdown() {
        state = State.STARTING;
        countdown = plugin.getConfig().getInt("countdown", 20);
        cancelTask();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::lobbyTick, 20L, 20L);
    }

    void lobbyTick() {
        int min = plugin.getConfig().getInt("min-players", 2);
        if (players.size() < min) {
            state = State.WAITING;
            cancelTask();
            broadcast("§cYeterli oyuncu yok, geri sayım iptal edildi.");
            updateBoards();
            return;
        }
        if (countdown <= 0) {
            startGame();
            return;
        }
        if (countdown <= 5 || countdown % 10 == 0) {
            broadcast("§eOyun §c" + countdown + " §esaniye içinde başlıyor!");
            for (UUID u : players) {
                Player p = Bukkit.getPlayer(u);
                if (p != null) p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
            }
        }
        countdown--;
        updateBoards();
    }

    // ---------- oyun ----------
    void startGame() {
        cancelTask();
        state = State.PLAYING;
        List<TeamColor> colors = map.completeTeams().subList(0, mode.teamCount);
        List<BwTeam> all = new ArrayList<>();
        for (TeamColor c : colors) {
            Map<String, LocData> m = map.teams.get(c);
            all.add(new BwTeam(c, m.get("spawn").toLoc(world), m.get("bed").toLoc(world), m.get("gen").toLoc(world),
                    m.get("shop").toLoc(world), m.get("upgrade").toLoc(world)));
        }
        List<UUID> shuffled = new ArrayList<>(players);
        Collections.shuffle(shuffled);
        for (int i = 0; i < shuffled.size(); i++) {
            BwTeam t = all.get(Math.min(i / mode.teamSize, all.size() - 1));
            t.members.add(shuffled.get(i));
            teamOf.put(shuffled.get(i), t);
        }
        for (BwTeam t : all) {
            if (t.members.isEmpty()) {
                removeBed(t.bed);
            } else {
                teams.add(t);
                spawnNpc(t.shop, "§b§lEŞYA MARKET", shopNpcs);
                spawnNpc(t.upgrade, "§a§lTAKIM YÜKSELTME", upgNpcs);
            }
        }
        for (UUID u : players) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) continue;
            BwTeam t = teamOf.get(u);
            clearPlayer(p);
            p.setGameMode(GameMode.SURVIVAL);
            p.teleport(t.spawn);
            giveKit(p);
            p.sendTitle("§a§lBED WARS", "§7Yatağını koru, düşmanlarınınkini yok et!", 10, 60, 10);
            p.sendMessage("§7Takımın: " + t.color.chat + "§l" + t.color.tr);
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::gameTick, 20L, 20L);
        updateBoards();
    }

    void spawnNpc(Location l, String name, Set<UUID> set) {
        Villager v = world.spawn(l, Villager.class, e -> {
            e.setAI(false);
            e.setInvulnerable(true);
            e.setSilent(true);
            e.setCollidable(false);
            e.customName(Util.c(name));
            e.setCustomNameVisible(true);
        });
        set.add(v.getUniqueId());
    }

    void gameTick() {
        if (state != State.PLAYING) return;
        seconds++;
        for (BwTeam t : teams) {
            if (aliveMembers(t) == 0) continue;
            double mult = FORGE[Math.min(t.forge, 4)];
            t.ironAcc += mult;
            t.goldAcc += 0.25 * mult;
            if (t.forge >= 3) t.emAcc += 0.03;
            while (t.ironAcc >= 1) {
                drop(t.gen, Material.IRON_INGOT);
                t.ironAcc -= 1;
            }
            while (t.goldAcc >= 1) {
                drop(t.gen, Material.GOLD_INGOT);
                t.goldAcc -= 1;
            }
            while (t.emAcc >= 1) {
                drop(t.gen, Material.EMERALD);
                t.emAcc -= 1;
            }
            for (UUID u : t.members) {
                Player p = Bukkit.getPlayer(u);
                PlayerData d = data.get(u);
                if (p == null || d == null || d.dead || d.eliminated) continue;
                if (t.haste > 0) p.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 60, t.haste - 1, true, false));
                if (t.heal > 0 && p.getWorld().equals(t.spawn.getWorld()) && p.getLocation().distanceSquared(t.spawn) <= 225) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 60, 0, true, false));
                }
            }
        }
        diaTimer++;
        if (diaTimer >= DIA_INT[diaTier - 1]) {
            diaTimer = 0;
            for (Location l : diamondGens) drop(l, Material.DIAMOND);
        }
        emTimer++;
        if (emTimer >= EM_INT[emTier - 1]) {
            emTimer = 0;
            for (Location l : emeraldGens) drop(l, Material.EMERALD);
        }
        if (seconds == 360) {
            diaTier = 2;
            broadcast("§b§lElmas jeneratörleri §eSeviye II'ye yükseldi!");
        }
        if (seconds == 540) {
            emTier = 2;
            broadcast("§a§lZümrüt jeneratörleri §eSeviye II'ye yükseldi!");
        }
        if (seconds == 720) {
            diaTier = 3;
            broadcast("§b§lElmas jeneratörleri §eSeviye III'e yükseldi!");
        }
        if (seconds == 900) {
            emTier = 3;
            broadcast("§a§lZümrüt jeneratörleri §eSeviye III'e yükseldi!");
        }
        if (seconds == BED_GONE) {
            broadcast("§c§lTüm yataklar yok oldu! Artık yeniden doğuş yok!");
            for (BwTeam t : teams) if (t.bedAlive) destroyBed(t, null);
        }
        if (seconds >= MAX_TIME) {
            end(null);
            return;
        }
        updateBoards();
    }

    void drop(Location l, Material m) {
        org.bukkit.entity.Item i = world.dropItem(l, new ItemStack(m));
        i.setVelocity(new Vector(0, 0, 0));
    }

    // ---------- kit ----------
    ItemStack armor(Material m, BwTeam t) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        if (meta instanceof LeatherArmorMeta lm) lm.setColor(t.color.armor);
        meta.setUnbreakable(true);
        i.setItemMeta(meta);
        if (t.prot > 0) i.addUnsafeEnchantment(Enchantment.PROTECTION, t.prot);
        return i;
    }

    void applyArmor(Player p) {
        PlayerData d = data(p);
        BwTeam t = teamOf.get(p.getUniqueId());
        if (d == null || t == null) return;
        Material[] legs = {Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS, Material.DIAMOND_LEGGINGS};
        Material[] boots = {Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS, Material.DIAMOND_BOOTS};
        PlayerInventory inv = p.getInventory();
        inv.setHelmet(armor(Material.LEATHER_HELMET, t));
        inv.setChestplate(armor(Material.LEATHER_CHESTPLATE, t));
        inv.setLeggings(armor(legs[d.armorTier], t));
        inv.setBoots(armor(boots[d.armorTier], t));
    }

    void giveKit(Player p) {
        PlayerData d = data(p);
        BwTeam t = teamOf.get(p.getUniqueId());
        if (d == null || t == null) return;
        PlayerInventory inv = p.getInventory();
        inv.clear();
        inv.addItem(Shop.sword(Material.WOODEN_SWORD, t));
        applyArmor(p);
        if (d.shears) inv.addItem(Util.unbreakable(new ItemStack(Material.SHEARS)));
        if (d.pick > 0) inv.addItem(Shop.tool(d.pick, true));
        if (d.axe > 0) inv.addItem(Shop.tool(d.axe, false));
    }

    void refreshTeam(BwTeam t) {
        for (UUID u : t.members) {
            Player p = Bukkit.getPlayer(u);
            PlayerData d = data.get(u);
            if (p == null || d == null || d.dead || d.eliminated) continue;
            applyArmor(p);
            if (t.sharp > 0) {
                PlayerInventory inv = p.getInventory();
                for (int i = 0; i < inv.getSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (s != null && s.getType().name().endsWith("_SWORD")) {
                        s.addUnsafeEnchantment(Enchantment.SHARPNESS, 1);
                        inv.setItem(i, s);
                    }
                }
            }
        }
    }

    // ---------- yatak ----------
    void removeBed(Location l) {
        Block b = l.getBlock();
        if (!Tag.BEDS.isTagged(b.getType())) return;
        Block other = b;
        if (b.getBlockData() instanceof Bed bed) {
            other = bed.getPart() == Bed.Part.FOOT ? b.getRelative(bed.getFacing()) : b.getRelative(bed.getFacing().getOppositeFace());
        }
        other.setType(Material.AIR, false);
        b.setType(Material.AIR, false);
    }

    BwTeam teamByBed(Block b) {
        for (BwTeam t : teams) {
            Location l = t.bed;
            int dist = Math.abs(l.getBlockX() - b.getX()) + Math.abs(l.getBlockY() - b.getY()) + Math.abs(l.getBlockZ() - b.getZ());
            if (dist <= 1) return t;
        }
        return null;
    }

    void breakBed(Player breaker, Block b) {
        BwTeam target = teamByBed(b);
        if (target == null) return;
        if (target == teamOf.get(breaker.getUniqueId())) {
            breaker.sendMessage("§cKendi yatağını kıramazsın!");
            return;
        }
        if (!target.bedAlive) return;
        destroyBed(target, breaker);
    }

    void bedExploded(Block b) {
        BwTeam t = teamByBed(b);
        if (t != null && t.bedAlive) destroyBed(t, null);
        else b.setType(Material.AIR, false);
    }

    void destroyBed(BwTeam t, Player breaker) {
        t.bedAlive = false;
        removeBed(t.bed);
        String who = breaker == null ? "" : " §7tarafından §e" + breaker.getName();
        broadcast("");
        broadcast("§c§lYATAK YOK EDİLDİ! " + t.color.chat + t.color.tr + " Takımı§7'nın yatağı yok edildi" + who + "§7!");
        broadcast("");
        for (UUID u : t.members) {
            Player p = Bukkit.getPlayer(u);
            if (p != null) {
                p.sendTitle("§c§lYATAĞIN YOK EDİLDİ!", "§7Artık yeniden doğamayacaksın!", 5, 50, 10);
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_DEATH, 1f, 1f);
            }
        }
        checkWin();
    }

    // ---------- ölüm ----------
    void handleDeath(Player v, Player killer) {
        PlayerData d = data(v);
        BwTeam t = teamOf.get(v.getUniqueId());
        if (d == null || t == null || d.dead || d.eliminated || state != State.PLAYING) return;
        if (killer != null) {
            PlayerData kd = data(killer);
            if (kd != null && !kd.dead && !kd.eliminated) {
                for (Material m : new Material[]{Material.IRON_INGOT, Material.GOLD_INGOT, Material.DIAMOND, Material.EMERALD}) {
                    int c = Util.count(v.getInventory(), m);
                    if (c > 0) {
                        killer.getInventory().addItem(new ItemStack(m, c));
                        killer.sendMessage("§7+" + c + " " + Util.name(m));
                    }
                }
                kd.kills++;
                killer.playSound(killer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1f);
            }
        }
        BwTeam kt = killer == null ? null : teamOf.get(killer.getUniqueId());
        String msg = t.color.chat + v.getName() + " §7" + (killer == null ? "öldü." :
                "§7tarafından öldürüldü: " + (kt == null ? "§f" : kt.color.chat) + killer.getName());
        broadcast(msg + (t.bedAlive ? "" : " §b§lSON ÖLDÜRME!"));
        clearPlayer(v);
        d.lastDamager = null;
        v.setGameMode(GameMode.SPECTATOR);
        v.teleport(specLoc);
        if (!t.bedAlive) {
            d.eliminated = true;
            v.sendTitle("§c§lELENDİN!", "§7Yatağın olmadığı için geri dönemezsin", 5, 60, 10);
            checkWin();
            return;
        }
        d.dead = true;
        final UUID id = v.getUniqueId();
        new BukkitRunnable() {
            int s = 5;

            @Override
            public void run() {
                Player pl = Bukkit.getPlayer(id);
                if (state != State.PLAYING || pl == null || !players.contains(id)) {
                    cancel();
                    return;
                }
                if (s <= 0) {
                    respawn(pl);
                    cancel();
                    return;
                }
                pl.sendTitle("§c§lÖLDÜN!", "§eYeniden doğuş: §c" + s, 0, 25, 0);
                s--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    void respawn(Player p) {
        PlayerData d = data(p);
        BwTeam t = teamOf.get(p.getUniqueId());
        if (d == null || t == null) return;
        if (!t.bedAlive) {
            d.dead = false;
            d.eliminated = true;
            p.sendTitle("§c§lELENDİN!", "§7Yatağın yok edildi", 5, 60, 10);
            checkWin();
            return;
        }
        d.dead = false;
        d.protectUntil = System.currentTimeMillis() + 3000;
        p.setGameMode(GameMode.SURVIVAL);
        p.teleport(t.spawn);
        giveKit(p);
        p.sendTitle("§a§lYENİDEN DOĞDUN!", "", 0, 30, 10);
    }

    void checkWin() {
        if (state != State.PLAYING) return;
        List<BwTeam> alive = new ArrayList<>();
        for (BwTeam t : teams) if (aliveMembers(t) > 0) alive.add(t);
        if (alive.size() <= 1) end(alive.isEmpty() ? null : alive.get(0));
    }

    void end(BwTeam winner) {
        if (state == State.ENDING || closed) return;
        state = State.ENDING;
        cancelTask();
        broadcast("§8§m                                        ");
        if (winner == null) broadcast("§e§lOyun berabere bitti!");
        else {
            StringBuilder names = new StringBuilder();
            for (UUID u : winner.members) {
                Player p = Bukkit.getPlayer(u);
                if (p != null) names.append(p.getName()).append(" ");
            }
            broadcast("§6§lKAZANAN: " + winner.color.chat + winner.color.tr + " Takımı");
            broadcast("§7" + names);
        }
        broadcast("§8§m                                        ");
        for (UUID u : players) {
            Player p = Bukkit.getPlayer(u);
            if (p == null) continue;
            boolean win = winner != null && winner.members.contains(u);
            p.sendTitle(win ? "§6§lKAZANDIN!" : "§c§lOYUN BİTTİ", winner == null ? "" : "§7Kazanan: " + winner.color.chat + winner.color.tr, 5, 80, 20);
            if (win) p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        }
        updateBoards();
        task = Bukkit.getScheduler().runTaskLater(plugin, this::close, 200L);
    }

    // ---------- scoreboard ----------
    void updateBoards() {
        for (UUID u : players) {
            Player p = Bukkit.getPlayer(u);
            Board b = boards.get(u);
            if (p != null && b != null) b.set(lines(p));
        }
    }

    String nextEvent() {
        int[] times = {360, 540, 720, 900, BED_GONE, MAX_TIME};
        String[] names = {"Elmas II", "Zümrüt II", "Elmas III", "Zümrüt III", "Yataklar Yok Olur", "Oyun Biter"};
        for (int i = 0; i < times.length; i++) {
            if (seconds < times[i]) {
                int r = times[i] - seconds;
                return "§f" + names[i] + ": §a" + String.format("%d:%02d", r / 60, r % 60);
            }
        }
        return "§fOyun Biter";
    }

    List<String> lines(Player viewer) {
        List<String> l = new ArrayList<>();
        String ip = "§e" + plugin.getConfig().getString("server-ip", "oyna.penguscraft.com");
        if (state == State.WAITING || state == State.STARTING) {
            l.add("§7" + mode.display + " (" + mode.short_ + ")");
            l.add("");
            l.add("§fHarita: §a" + map.name);
            l.add("§fOyuncular: §a" + players.size() + "/" + mode.max);
            l.add("");
            l.add(state == State.STARTING ? "§fBaşlıyor: §a" + countdown + "s" : "§fBekleniyor...");
            l.add("");
            l.add(ip);
        } else {
            l.add(nextEvent());
            l.add("");
            BwTeam mine = teamOf.get(viewer.getUniqueId());
            for (BwTeam t : teams) {
                int alive = aliveMembers(t);
                String st = t.bedAlive ? "§a✔" : (alive > 0 ? "§a" + alive : "§c✘");
                l.add(t.color.chat + "§l" + t.color.tr.charAt(0) + " §f" + t.color.tr + ": " + st + (t == mine ? " §7SEN" : ""));
            }
            l.add("");
            l.add(ip);
        }
        return l;
    }
}
