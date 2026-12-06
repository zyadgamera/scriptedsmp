package com.beyondtheoverworld.flower;

import org.bukkit.World;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;

/** Void falls lead to the Flower Dimension, and the dimension stays free of hostile mobs. */
public final class FlowerListener implements Listener {

    /** Falling out of the world anywhere else drops you into the flower fields instead of killing you. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onVoid(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.VOID) return;
        if (!(e.getEntity() instanceof Player p)) return;
        World w = p.getWorld();
        if (FlowerWorld.isFlower(w) || w.getEnvironment() == World.Environment.CUSTOM) return;
        if (FlowerWorld.get() == null) return;
        e.setCancelled(true);
        FlowerWorld.sendToFlowers(p, true);
    }

    /** Natural hostile spawns are off (game rule), this also stops chunk-gen, patrol and raid spawns. Eggs and commands still work. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        if (!FlowerWorld.isFlower(e.getLocation().getWorld())) return;
        if (!(e.getEntity() instanceof Enemy)) return;
        switch (e.getSpawnReason()) {
            case SPAWNER_EGG, COMMAND, CUSTOM, DISPENSE_EGG -> { }
            default -> e.setCancelled(true);
        }
    }
}
