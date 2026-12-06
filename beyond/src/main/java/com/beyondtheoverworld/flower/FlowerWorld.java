package com.beyondtheoverworld.flower;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Creating, configuring and travelling to the Flower Dimension. */
public final class FlowerWorld {
    public static final String NAME = "flower_dimension";

    private static JavaPlugin plugin;
    private static World world;
    private static final Map<UUID, Location> RETURN = new ConcurrentHashMap<>();

    private FlowerWorld() {}

    public static World get() {
        return world;
    }

    public static boolean isFlower(World w) {
        return w != null && NAME.equals(w.getName());
    }

    public static World load(JavaPlugin pl) {
        plugin = pl;
        World w = Bukkit.getWorld(NAME);
        if (w == null) {
            w = new WorldCreator(NAME)
                .environment(World.Environment.NORMAL)
                .generator(new FlowerGenerator())
                .biomeProvider(new FlowerBiomes())
                .createWorld();
        }
        world = w;
        if (w != null) {
            apply(w);
            placeSpawn(w);
        }
        return w;
    }

    /**
     * Normal difficulty on purpose: the old Peaceful setting is what refilled hunger and
     * saturation forever and made fighting feel broken. Mob spawning stays off, so the
     * dimension is still calm, but food, saturation and PvP now behave like the overworld.
     */
    static void apply(World w) {
        w.setDifficulty(Difficulty.NORMAL);
        w.setPVP(true);
        w.setTime(6000);
        w.setStorm(false);
        w.setThundering(false);
        rule(w, false, "doMobSpawning", "spawn_mobs");
        rule(w, false, "doWeatherCycle", "advance_weather");
        rule(w, false, "doDaylightCycle", "advance_time");
        rule(w, false, "doFireTick", "fire_tick");
        rule(w, false, "mobGriefing", "mob_griefing");
        rule(w, false, "doPatrolSpawning", "spawn_patrols");
        rule(w, false, "doTraderSpawning", "spawn_wandering_traders");
        rule(w, false, "doWardenSpawning", "spawn_wardens");
        rule(w, true, "naturalRegeneration", "natural_health_regeneration");
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private static void rule(World w, boolean value, String... names) {
        for (String n : names) {
            try {
                GameRule<?> r = GameRule.getByName(n);
                if (r != null && Boolean.class.equals(r.getType())) {
                    w.setGameRule((GameRule<Boolean>) r, value);
                    return;
                }
            } catch (Throwable ignored) {
                // try the next spelling
            }
        }
    }

    private static void placeSpawn(World w) {
        Terrain t = Terrain.of(w.getSeed());
        for (int r = 0; r <= 96; r += 8) {
            for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
                double ang = i * Math.PI / 4;
                int x = (int) Math.round(Math.cos(ang) * r);
                int z = (int) Math.round(Math.sin(ang) * r);
                Terrain.Column c = t.column(x, z);
                if (c.liquidTop == Terrain.NONE && c.pondD > 1.5) {
                    w.setSpawnLocation(x, c.ground + 1, z);
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ travel
    /** Looks for a dry, open spot near (x, z). Needs the chunk to be loaded. */
    public static Location findSafe(World w, int x, int z) {
        Terrain t = Terrain.of(w.getSeed());
        for (int r = 0; r <= 16; r += 2) {
            for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
                double ang = i * Math.PI / 4;
                int bx = x + (int) Math.round(Math.cos(ang) * r);
                int bz = z + (int) Math.round(Math.sin(ang) * r);
                Terrain.Column c = t.column(bx, bz);
                if (c.liquidTop != Terrain.NONE || c.pondD < 1.3) continue;
                int y = c.ground + 1;
                Block feet = w.getBlockAt(bx, y, bz);
                Block head = w.getBlockAt(bx, y + 1, bz);
                Block below = w.getBlockAt(bx, y - 1, bz);
                if (!feet.isPassable() || feet.isLiquid() || !head.isPassable() || head.isLiquid()) continue;
                if (below.isLiquid() || !below.getType().isSolid()) continue;
                return new Location(w, bx + 0.5, y, bz + 0.5);
            }
        }
        int y = w.getHighestBlockYAt(x, z) + 1;
        return new Location(w, x + 0.5, y, z + 0.5);
    }

    /** Loads the chunk, picks a safe spot, then teleports. Calls {@code after} on the main thread once the player has arrived. */
    public static void teleportTo(Player p, World w, int x, int z, Runnable after) {
        w.getChunkAtAsync(x >> 4, z >> 4).thenAccept(chunk -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline()) return;
            Location loc = findSafe(w, x, z);
            loc.setYaw(p.getLocation().getYaw());
            loc.setPitch(p.getLocation().getPitch());
            p.setFallDistance(0f);
            p.teleportAsync(loc).thenAccept(ok -> {
                if (ok && after != null) Bukkit.getScheduler().runTask(plugin, after);
            });
        }));
    }

    /** Sends a player into the Flower Dimension above the spot they left from (kept within 1000 blocks of 0,0). */
    public static void sendToFlowers(Player p, boolean fell) {
        World w = world;
        if (w == null) {
            p.sendMessage(Component.text("The Flower Dimension is not loaded!", NamedTextColor.RED));
            return;
        }
        Location from = p.getLocation();
        if (!isFlower(from.getWorld())) RETURN.put(p.getUniqueId(), from.clone());
        int x = (int) Math.max(-1000, Math.min(1000, from.getX()));
        int z = (int) Math.max(-1000, Math.min(1000, from.getZ()));
        teleportTo(p, w, x, z, () -> {
            if (fell) {
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 4.0));
                p.sendMessage(Component.text("You fell through the world into the Flower Fields...", NamedTextColor.LIGHT_PURPLE));
            } else {
                p.sendMessage(Component.text("Welcome to the Flower Dimension.", NamedTextColor.LIGHT_PURPLE));
            }
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        });
    }

    public static void sendBack(Player p) {
        Location back = RETURN.remove(p.getUniqueId());
        if (back == null || back.getWorld() == null) back = Bukkit.getWorlds().get(0).getSpawnLocation();
        p.setFallDistance(0f);
        p.teleportAsync(back);
        p.sendMessage(Component.text("Back in the overworld.", NamedTextColor.GREEN));
    }
}
