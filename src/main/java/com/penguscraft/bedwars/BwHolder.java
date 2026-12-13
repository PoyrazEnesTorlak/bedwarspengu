package com.penguscraft.bedwars;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class BwHolder implements InventoryHolder {
    public final String type;
    private Inventory inv;

    public BwHolder(String type) {
        this.type = type;
    }

    public void set(Inventory inv) {
        this.inv = inv;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }
}
