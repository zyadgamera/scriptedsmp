package com.beyondtheoverworld.smp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.StructureSearchResult;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;

/**
 * /smp manhunt <hunter> <runner> <true|false> [hunter2 [runner2]]
 *
 * With teleport on, everybody is placed AWAY from the chosen structure (never next to it): the
 * speedrunners about 100+ blocks out, the hunters a good stretch further, on the other side. That
 * gives the speedrunners time to reach and use the structure before the hunters can.
 */
public final class Manhunt implements Listener {
    static final Set<UUID> HUNTERS = new LinkedHashSet<>();
    static final Set<UUID> RUNNERS = new LinkedHashSet<>();
    static boolean active = false;
    static final Random RNG = new Random();

    static NamespacedKey key() { return new NamespacedKey(Smp.plugin, "tracker"); }

    static int range() { return Math.max(1000, Smp.plugin.getConfig().getInt("manhunt.range", 50000)); }
    static int runnerMin() { return Math.max(100, Smp.plugin.getConfig().getInt("manhunt.runner-min-distance", 100)); }
    static int runnerMax() { return Math.max(runnerMin() + 10, Smp.plugin.getConfig().getInt("manhunt.runner-max-distance", 125)); }
    static int hunterExtra() { return Math.max(0, Smp.plugin.getConfig().getInt("manhunt.hunter-extra-distance", 90)); }

    public static void startTask() {
        Bukkit.getScheduler().runTaskTimer(Smp.plugin, () -> {
            if (!active) return;
            for (UUID id : HUNTERS) {
                Player h = Bukkit.getPlayer(id);
                if (h != null) updateCompasses(h);
            }
        }, 10L, 10L);
    }

    // ------------------------------------------------------------------ command
    static void command(CommandSender s, String[] a) {
        if (a.length >= 1 && a[0].equalsIgnoreCase("stop")) {
            if (!active) { Smp.err(s, "No manhunt is running."); return; }
            stop("Manhunt stopped.");
            return;
        }
        if (a.length < 3 || a.length == 4 || a.length > 5) {
            Smp.err(s, "Usage: /smp manhunt <hunter> <speedrunner> <true|false> [hunter2 [speedrunner2]]  |  /smp manhunt stop");
            return;
        }
        boolean tp;
        if (a[2].equalsIgnoreCase("true")) tp = true;
        else if (a[2].equalsIgnoreCase("false")) tp = false;
        else { Smp.err(s, "Third argument must be true or false."); return; }

        List<Player> hunters = new ArrayList<>();
        List<Player> runners = new ArrayList<>();
        Player h1 = Bukkit.getPlayerExact(a[0]), r1 = Bukkit.getPlayerExact(a[1]);
        if (h1 == null || r1 == null) { Smp.err(s, "Both players must be online."); return; }
        hunters.add(h1);
        runners.add(r1);
        if (a.length >= 4) {
            Player h2 = Bukkit.getPlayerExact(a[3]);
            if (h2 == null) { Smp.err(s, "Player '" + a[3] + "' is not online."); return; }
            hunters.add(h2);
        }
        if (a.length == 5) {
            Player r2 = Bukkit.getPlayerExact(a[4]);
            if (r2 == null) { Smp.err(s, "Player '" + a[4] + "' is not online."); return; }
            runners.add(r2);
        }
        Set<UUID> seen = new HashSet<>();
        for (Player p : hunters) if (!seen.add(p.getUniqueId())) { Smp.err(s, "A player can't be listed twice."); return; }
        for (Player p : runners) if (!seen.add(p.getUniqueId())) { Smp.err(s, "A player can't be both hunter and speedrunner."); return; }

        if (active) stop(null);
        HUNTERS.clear();
        RUNNERS.clear();
        for (Player p : hunters) HUNTERS.add(p.getUniqueId());
        for (Player p : runners) RUNNERS.add(p.getUniqueId());
        active = true;

        if (tp) {
            Smp.msg(s, "Searching for a village / outpost within " + range() + " blocks... this can take a few seconds.");
            if (!teleportToStructure(hunters, runners)) Smp.err(s, "Couldn't find a safe spot near a structure, nobody was teleported. Manhunt still started.");
        }
        for (Player p : hunters) giveCompass(p);
        broadcast(Component.text("Manhunt started! Hunters: " + names(HUNTERS) + " | Speedrunners: " + names(RUNNERS), NamedTextColor.GOLD));
    }

    static void stop(String msg) {
        if (msg != null) broadcast(Component.text(msg, NamedTextColor.GREEN));
        for (Player p : Bukkit.getOnlinePlayers()) removeCompasses(p);
        HUNTERS.clear();
        RUNNERS.clear();
        active = false;
    }

    // ------------------------------------------------------------------ events
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!active) return;
        Player p = e.getEntity();
        if (RUNNERS.remove(p.getUniqueId())) {
            broadcast(Component.text(p.getName() + " (speedrunner) died!", NamedTextColor.RED));
            if (RUNNERS.isEmpty()) stop("HUNTERS WIN! All speedrunners are dead.");
        }
    }

    @EventHandler
    public void onDragon(EntityDeathEvent e) {
        if (active && e.getEntity() instanceof EnderDragon) stop("SPEEDRUNNERS WIN! The Ender Dragon is dead.");
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        if (!active || !HUNTERS.contains(e.getPlayer().getUniqueId())) return;
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(Smp.plugin, () -> { if (active && p.isOnline()) giveCompass(p); }, 2L);
    }

    // ------------------------------------------------------------------ compass
    static boolean isTracker(ItemStack it) {
        if (it == null || it.getType() != Material.COMPASS || !it.hasItemMeta()) return false;
        return it.getItemMeta().getPersistentDataContainer().has(key(), PersistentDataType.BYTE);
    }

    static void giveCompass(Player p) {
        removeCompasses(p);
        ItemStack it = new ItemStack(Material.COMPASS);
        CompassMeta m = (CompassMeta) it.getItemMeta();
        m.getPersistentDataContainer().set(key(), PersistentDataType.BYTE, (byte) 1);
        m.displayName(Component.text("Speedrunner Tracker", NamedTextColor.RED));
        m.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
        Player t = targetFor(p);
        m.setLodestoneTracked(false);
        m.setLodestone(t == null ? null : t.getLocation());
        it.setItemMeta(m);
        Map<Integer, ItemStack> left = p.getInventory().addItem(it);
        for (ItemStack rest : left.values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    static void removeCompasses(Player p) {
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            if (isTracker(p.getInventory().getItem(i))) p.getInventory().setItem(i, null);
        }
    }

    static void updateCompasses(Player h) {
        Player t = targetFor(h);
        for (int i = 0; i < h.getInventory().getSize(); i++) {
            ItemStack it = h.getInventory().getItem(i);
            if (!isTracker(it)) continue;
            CompassMeta m = (CompassMeta) it.getItemMeta();
            m.setLodestoneTracked(false);
            m.setLodestone(t == null ? null : t.getLocation());
            it.setItemMeta(m);
            h.getInventory().setItem(i, it);
        }
    }

    /** nearest speedrunner in the same world, else null */
    static Player targetFor(Player h) {
        Player best = null;
        double bd = Double.MAX_VALUE;
        for (UUID id : RUNNERS) {
            Player r = Bukkit.getPlayer(id);
            if (r == null || !r.getWorld().equals(h.getWorld())) continue;
            double d = r.getLocation().distanceSquared(h.getLocation());
            if (d < bd) { bd = d; best = r; }
        }
        return best;
    }

    // ------------------------------------------------------------------ random structure teleport
    static final Structure[] VILLAGES = {Structure.VILLAGE_PLAINS, Structure.VILLAGE_DESERT, Structure.VILLAGE_SAVANNA,
        Structure.VILLAGE_SNOWY, Structure.VILLAGE_TAIGA};

    static boolean teleportToStructure(List<Player> hunters, List<Player> runners) {
        World w = Bukkit.getWorlds().get(0);
        int range = range();
        for (int attempt = 0; attempt < 8; attempt++) {
            double ang = RNG.nextDouble() * Math.PI * 2;
            double rad = Math.sqrt(RNG.nextDouble()) * range;
            Location origin = new Location(w, Math.cos(ang) * rad, 64, Math.sin(ang) * rad);
            int roll = RNG.nextInt(10);
            Structure st;
            if (roll < 6) st = VILLAGES[RNG.nextInt(VILLAGES.length)];
            else if (roll < 8) st = Structure.PILLAGER_OUTPOST;
            else if (roll < 9) st = Structure.RUINED_PORTAL;
            else st = Structure.DESERT_PYRAMID;

            Location at;
            try {
                StructureSearchResult r = w.locateNearestStructure(origin, st, 100, false);
                if (r == null) continue;
                at = r.getLocation();
            } catch (Exception ex) {
                continue;
            }
            if (Math.abs(at.getBlockX()) > range + 200 || Math.abs(at.getBlockZ()) > range + 200) continue;

            // speedrunners ~100+ blocks out, hunters further out on roughly the opposite side
            double thetaR = RNG.nextDouble() * Math.PI * 2;
            double distR = runnerMin() + 6 + RNG.nextDouble() * Math.max(1, runnerMax() - runnerMin() - 6);
            double thetaH = thetaR + Math.PI + (RNG.nextDouble() - 0.5) * 1.2;
            double distH = runnerMax() + hunterExtra() + RNG.nextDouble() * 40;

            List<Location> spots = new ArrayList<>();
            List<Location> runnerSpots = placeTeam(w, at, thetaR, distR, runners.size(), runnerMin(), spots);
            if (runnerSpots == null) continue;
            spots.addAll(runnerSpots);
            List<Location> hunterSpots = placeTeam(w, at, thetaH, distH, hunters.size(), runnerMin(), spots);
            if (hunterSpots == null) continue;

            for (int i = 0; i < runners.size(); i++) runners.get(i).teleport(runnerSpots.get(i));
            for (int i = 0; i < hunters.size(); i++) hunters.get(i).teleport(hunterSpots.get(i));
            broadcast(Component.text("Structure at " + at.getBlockX() + ", " + at.getBlockZ()
                + ". Speedrunners spawned about " + (int) distR + " blocks away, hunters about " + (int) distH + ".", NamedTextColor.AQUA));
            return true;
        }
        return false;
    }

    /** places a team together around one anchor point; every spot is at least minDist blocks from the structure */
    static List<Location> placeTeam(World w, Location structure, double theta, double dist, int count, int minDist, List<Location> taken) {
        int ax = structure.getBlockX() + (int) Math.round(Math.cos(theta) * dist);
        int az = structure.getBlockZ() + (int) Math.round(Math.sin(theta) * dist);
        for (int spread : new int[]{4, 8, 16, 28}) {
            List<Location> out = new ArrayList<>();
            List<Location> all = new ArrayList<>(taken);
            boolean ok = true;
            for (int i = 0; i < count; i++) {
                Location sp = safeSpot(w, ax, az, spread, all);
                if (sp == null || Math.hypot(sp.getX() - structure.getX(), sp.getZ() - structure.getZ()) < minDist) { ok = false; break; }
                out.add(sp);
                all.add(sp);
            }
            if (ok) return out;
        }
        return null;
    }

    static Location safeSpot(World w, int cx, int cz, int radius, List<Location> taken) {
        for (int i = 0; i < 40; i++) {
            int x = cx + RNG.nextInt(radius * 2 + 1) - radius;
            int z = cz + RNG.nextInt(radius * 2 + 1) - radius;
            Block top = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
            Material m = top.getType();
            if (!m.isSolid() || top.isLiquid()) continue;
            if (m == Material.MAGMA_BLOCK || m == Material.CACTUS || m == Material.CAMPFIRE || m == Material.SOUL_CAMPFIRE
                || m == Material.ICE || m == Material.POWDER_SNOW) continue;
            Block feet = top.getRelative(0, 1, 0);
            Block head = top.getRelative(0, 2, 0);
            if (!feet.isEmpty() || !head.isEmpty()) continue;
            Location loc = new Location(w, x + 0.5, feet.getY(), z + 0.5);
            boolean dup = false;
            for (Location t : taken) if (t.getBlockX() == x && t.getBlockZ() == z) dup = true;
            if (dup) continue;
            return loc;
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers
    static String names(Set<UUID> ids) {
        StringJoiner j = new StringJoiner(", ");
        for (UUID id : ids) {
            Player p = Bukkit.getPlayer(id);
            j.add(p == null ? "?" : p.getName());
        }
        return j.toString();
    }

    static void broadcast(Component c) { Bukkit.getServer().broadcast(c); }
}
