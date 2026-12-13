package com.penguscraft.bedwars;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;
import java.util.UUID;

public class BwListener implements Listener {
    private final PenguBedwars plugin;

    public BwListener(PenguBedwars plugin) {
        this.plugin = plugin;
    }

    private Arena arena(Player p) {
        return plugin.arenas.get(p);
    }

    // ---- menüler ----
    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getInventory().getHolder() instanceof BwHolder h) {
            e.setCancelled(true);
            if (e.getClickedInventory() != e.getInventory()) return;
            int slot = e.getSlot();
            switch (h.type) {
                case "mode" -> {
                    BwMode m = slot == 11 ? BwMode.SOLO : slot == 13 ? BwMode.DOUBLE : slot == 15 ? BwMode.TEAM : null;
                    if (m != null) {
                        p.closeInventory();
                        plugin.arenas.join(p, m);
                    }
                }
                case "shop" -> {
                    Arena a = arena(p);
                    if (a != null && a.state == Arena.State.PLAYING) Shop.clickItems(p, a, slot);
                }
                case "upgrades" -> {
                    Arena a = arena(p);
                    if (a != null && a.state == Arena.State.PLAYING) Shop.clickUpgrade(p, a, slot);
                }
                default -> {
                }
            }
            return;
        }
        Arena a = arena(p);
        if (a == null) return;
        if (a.state != Arena.State.PLAYING) {
            e.setCancelled(true);
            return;
        }
        if (e.getSlotType() == InventoryType.SlotType.ARMOR) e.setCancelled(true);
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        Arena a = arena(e.getPlayer());
        if (a == null) return;
        UUID id = e.getRightClicked().getUniqueId();
        boolean shop = a.shopNpcs.contains(id), upg = a.upgNpcs.contains(id);
        if (!shop && !upg) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND || a.state != Arena.State.PLAYING) return;
        PlayerData d = a.data(e.getPlayer());
        if (d == null || d.dead || d.eliminated) return;
        if (shop) Shop.openItems(e.getPlayer(), a);
        else Shop.openUpgrades(e.getPlayer(), a);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        Player p = e.getPlayer();
        Arena a = arena(p);
        if (a == null) return;
        if (e.getClickedBlock() != null && Tag.BEDS.isTagged(e.getClickedBlock().getType())) {
            e.setCancelled(true);
            return;
        }
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        if (it == null) return;
        if (a.state != Arena.State.PLAYING) {
            if (it.getType() == Material.RED_BED) {
                e.setCancelled(true);
                a.leave(p);
            }
            return;
        }
        if (it.getType() == Material.FIRE_CHARGE) {
            e.setCancelled(true);
            it.setAmount(it.getAmount() - 1);
            Fireball f = p.launchProjectile(Fireball.class);
            f.setYield(2.5f);
            f.setIsIncendiary(false);
            p.playSound(p.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1f, 1f);
        }
    }

    // ---- hasar ----
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Arena a = arena(p);
        if (a == null) return;
        if (a.state != Arena.State.PLAYING) {
            e.setCancelled(true);
            if (e.getCause() == DamageCause.VOID) p.teleport(a.waitingLoc);
            return;
        }
        PlayerData d = a.data(p);
        if (d == null || d.dead || d.eliminated || System.currentTimeMillis() < d.protectUntil) {
            e.setCancelled(true);
            return;
        }
        if (e.getCause() == DamageCause.VOID || p.getHealth() - e.getFinalDamage() <= 0) {
            e.setCancelled(true);
            a.handleDeath(p, a.lastKiller(p));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player v)) return;
        Arena a = arena(v);
        if (a == null) return;
        Player dmg = null;
        Entity de = e.getDamager();
        if (de instanceof Player p1) dmg = p1;
        else if (de instanceof Projectile pr && pr.getShooter() instanceof Player p2) dmg = p2;
        else if (de instanceof TNTPrimed t && t.getSource() instanceof Player p3) dmg = p3;
        if (dmg == null || dmg == v) return;
        PlayerData dd = a.data(dmg);
        if (a.state != Arena.State.PLAYING || dd == null || dd.dead || dd.eliminated || a.sameTeam(dmg, v)) {
            e.setCancelled(true);
            return;
        }
        PlayerData vd = a.data(v);
        if (vd != null) {
            vd.lastDamager = dmg.getUniqueId();
            vd.lastDamageTime = System.currentTimeMillis();
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null || e.getFrom().getBlockY() == e.getTo().getBlockY()) return;
        Player p = e.getPlayer();
        Arena a = arena(p);
        if (a == null || e.getTo().getY() >= a.map.voidY) return;
        if (a.state != Arena.State.PLAYING) {
            p.teleport(a.waitingLoc);
            return;
        }
        PlayerData d = a.data(p);
        if (d == null) return;
        if (d.dead || d.eliminated) p.teleport(a.specLoc);
        else a.handleDeath(p, a.lastKiller(p));
    }

    // ---- bloklar ----
    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        Arena a = arena(p);
        if (a == null) return;
        PlayerData d = a.data(p);
        if (a.state != Arena.State.PLAYING || d == null || d.dead || d.eliminated) {
            e.setCancelled(true);
            return;
        }
        Block b = e.getBlockPlaced();
        if (b.getType() == Material.TNT) {
            e.setCancelled(true);
            ItemStack hand = p.getInventory().getItem(e.getHand());
            if (hand != null) hand.setAmount(hand.getAmount() - 1);
            TNTPrimed t = b.getWorld().spawn(b.getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
            t.setFuseTicks(40);
            t.setSource(p);
            return;
        }
        a.placed.add(b.getBlockKey());
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Arena a = arena(p);
        if (a == null) return;
        PlayerData d = a.data(p);
        if (a.state != Arena.State.PLAYING || d == null || d.dead || d.eliminated) {
            e.setCancelled(true);
            return;
        }
        Block b = e.getBlock();
        if (Tag.BEDS.isTagged(b.getType())) {
            e.setCancelled(true);
            a.breakBed(p, b);
            return;
        }
        if (!a.placed.remove(b.getBlockKey())) {
            e.setCancelled(true);
            p.sendMessage("§cSadece oyuncuların koyduğu blokları kırabilirsin!");
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent e) {
        Arena a = plugin.arenas.byWorld(e.getLocation().getWorld());
        if (a == null) return;
        if (a.state != Arena.State.PLAYING) {
            e.blockList().clear();
            return;
        }
        Iterator<Block> it = e.blockList().iterator();
        while (it.hasNext()) {
            Block b = it.next();
            if (Tag.BEDS.isTagged(b.getType())) {
                it.remove();
                a.bedExploded(b);
            } else if (!a.placed.remove(b.getBlockKey())) {
                it.remove();
            }
        }
    }

    // ---- genel kısıtlar ----
    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && arena(p) != null) e.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        Arena a = arena(e.getPlayer());
        if (a == null) return;
        String n = e.getItemDrop().getItemStack().getType().name();
        if (a.state != Arena.State.PLAYING || n.endsWith("_SWORD") || n.endsWith("_AXE") || n.endsWith("_PICKAXE")
                || n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS")
                || n.equals("SHEARS") || n.equals("RED_BED")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        Arena a = arena(p);
        if (a == null) return;
        PlayerData d = a.data(p);
        if (a.state != Arena.State.PLAYING || d == null || d.dead || d.eliminated) e.setCancelled(true);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        Arena a = arena(e.getPlayer());
        if (a == null) return;
        e.getRecipients().removeIf(r -> !a.players.contains(r.getUniqueId()));
        BwTeam t = a.teamOf.get(e.getPlayer().getUniqueId());
        String pre = t != null ? t.color.chat + "[" + t.color.tr + "] " : "";
        e.setFormat(pre + "§7%1$s§f: %2$s");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Arena a = arena(e.getPlayer());
        if (a != null) a.leave(e.getPlayer());
    }
}
