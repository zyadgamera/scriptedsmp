package com.beyondtheoverworld.flower;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One light repeating task (twice a second) instead of a listener on every player movement.
 * It announces zone changes and drips a few ash particles around players in the withered lands.
 */
public final class FlowerTasks {
    private static final Map<UUID, Terrain.Zone> LAST = new HashMap<>();
    private static int tick = 0;

    private FlowerTasks() {}

    public static void start(JavaPlugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, FlowerTasks::run, 20L, 10L);
    }

    private static void run() {
        World fw = FlowerWorld.get();
        if (fw == null) return;
        tick++;
        Terrain t = Terrain.of(fw.getSeed());
        for (Player p : fw.getPlayers()) {
            Location l = p.getLocation();
            Terrain.Zone zone = t.zone(l.getBlockX(), l.getBlockZ());
            Terrain.Zone prev = LAST.put(p.getUniqueId(), zone);
            if (prev != zone) announce(p, zone);
            if (zone == Terrain.Zone.WITHERED && tick % 2 == 0) {
                p.spawnParticle(Particle.WHITE_ASH, l.getX(), l.getY() + 1.5, l.getZ(), 8, 7, 3, 7, 0.01);
            }
        }
        LAST.keySet().removeIf(id -> {
            Player p = Bukkit.getPlayer(id);
            return p == null || !p.isOnline() || !FlowerWorld.isFlower(p.getWorld());
        });
    }

    private static void announce(Player p, Terrain.Zone zone) {
        switch (zone) {
            case FLOWER -> p.sendActionBar(Component.text("You've entered the Flower Fields", NamedTextColor.GREEN));
            case CHERRY -> p.sendActionBar(Component.text("You've entered the Cherry Blossom Forest", NamedTextColor.LIGHT_PURPLE));
            case WITHERED -> p.sendActionBar(Component.text("You've entered the Withered Wastes", NamedTextColor.DARK_GRAY));
        }
    }
}
