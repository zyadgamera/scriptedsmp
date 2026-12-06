package com.beyondtheoverworld.flower;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.WeatherType;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One light repeating task (twice a second) instead of a listener on every player movement.
 * It announces zone changes and makes the withered lands feel dead: for each player standing
 * there the sky turns to a gloomy dusk with rain (client side, only for that player), ash drifts
 * through the air and now and then something moans in the distance.
 */
public final class FlowerTasks {
    private static final Map<UUID, Terrain.Zone> LAST = new HashMap<>();
    private static final Set<UUID> GLOOM = new HashSet<>();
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

            if (zone == Terrain.Zone.WITHERED) {
                if (GLOOM.add(p.getUniqueId())) {
                    p.setPlayerTime(14500L, false);
                    p.setPlayerWeather(WeatherType.DOWNFALL);
                }
                if (tick % 2 == 0) {
                    p.spawnParticle(Particle.WHITE_ASH, l.getX(), l.getY() + 1.5, l.getZ(), 10, 7, 3, 7, 0.01);
                    p.spawnParticle(Particle.ASH, l.getX(), l.getY() + 1.5, l.getZ(), 4, 6, 3, 6, 0.0);
                }
                if (ThreadLocalRandom.current().nextInt(90) == 0) {
                    p.playSound(l, Sound.AMBIENT_CAVE, 0.7f, 0.7f);
                }
            } else if (GLOOM.remove(p.getUniqueId())) {
                clearGloom(p);
            }
        }
        // players who left the dimension (or the server) lose the gloom too
        Iterator<UUID> it = GLOOM.iterator();
        while (it.hasNext()) {
            Player p = Bukkit.getPlayer(it.next());
            if (p == null) {
                it.remove();
            } else if (!FlowerWorld.isFlower(p.getWorld())) {
                clearGloom(p);
                it.remove();
            }
        }
        LAST.keySet().removeIf(id -> {
            Player p = Bukkit.getPlayer(id);
            return p == null || !p.isOnline() || !FlowerWorld.isFlower(p.getWorld());
        });
    }

    private static void clearGloom(Player p) {
        p.resetPlayerTime();
        p.resetPlayerWeather();
    }

    private static void announce(Player p, Terrain.Zone zone) {
        switch (zone) {
            case FLOWER -> p.sendActionBar(Component.text("You've entered the Flower Fields", NamedTextColor.GREEN));
            case CHERRY -> p.sendActionBar(Component.text("You've entered the Cherry Blossom Forest", NamedTextColor.LIGHT_PURPLE));
            case WITHERED -> p.sendActionBar(Component.text("You've entered the Withered Wastes... nothing lives here", NamedTextColor.DARK_GRAY));
        }
    }
}
