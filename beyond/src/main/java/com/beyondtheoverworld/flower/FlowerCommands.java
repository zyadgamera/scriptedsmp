package com.beyondtheoverworld.flower;

import com.beyondtheoverworld.Msg;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * /fd, /fd back, /findcherry, /findwithered, /findflower. The old versions printed raw colour
 * codes as "?c", teleported to a fixed height (often inside a hill) and checked isOp instead of
 * using permissions. All fixed here.
 */
public final class FlowerCommands implements TabExecutor {
    private final JavaPlugin plugin;

    public FlowerCommands(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player p)) {
            Msg.err(s, "Only players can use /" + cmd.getName() + ".");
            return true;
        }
        switch (cmd.getName().toLowerCase()) {
            case "fd" -> fd(p, a);
            case "findcherry" -> find(p, Terrain.Zone.CHERRY);
            case "findwithered" -> find(p, Terrain.Zone.WITHERED);
            case "findflower" -> find(p, Terrain.Zone.FLOWER);
            default -> { }
        }
        return true;
    }

    private void fd(Player p, String[] a) {
        if (a.length >= 1 && a[0].equalsIgnoreCase("back")) {
            if (!FlowerWorld.isFlower(p.getWorld())) {
                Msg.info(p, "You are not in the Flower Dimension.");
                return;
            }
            FlowerWorld.sendBack(p);
            return;
        }
        if (FlowerWorld.get() == null) {
            Msg.err(p, "The Flower Dimension is not loaded.");
            return;
        }
        if (FlowerWorld.isFlower(p.getWorld())) {
            Msg.info(p, "You're already in the Flower Dimension! Use /fd back to leave.");
            return;
        }
        FlowerWorld.sendToFlowers(p, false);
    }

    private void find(Player p, Terrain.Zone zone) {
        World w = FlowerWorld.get();
        if (w == null) {
            Msg.err(p, "The Flower Dimension is not loaded.");
            return;
        }
        if (!FlowerWorld.isFlower(p.getWorld())) {
            Msg.info(p, "You need to be in the Flower Dimension first. Use /fd.");
            return;
        }
        String name = zone == Terrain.Zone.CHERRY ? "cherry" : zone == Terrain.Zone.WITHERED ? "withered" : "flower";
        Msg.info(p, "Scanning for the nearest " + name + " biome...");
        Terrain t = Terrain.of(w.getSeed());
        int sx = p.getLocation().getBlockX();
        int sz = p.getLocation().getBlockZ();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int[] r = t.find(sx, sz, zone, 60000);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!p.isOnline()) return;
                if (r == null) {
                    Msg.err(p, "Couldn't find a " + name + " biome within 60,000 blocks.");
                    return;
                }
                FlowerWorld.teleportTo(p, w, r[0], r[1],
                    () -> Msg.ok(p, "Teleported to a " + name + " biome at " + r[0] + ", " + r[1] + "."));
            });
        });
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> out = new ArrayList<>();
        if (cmd.getName().equalsIgnoreCase("fd") && a.length == 1 && "back".startsWith(a[0].toLowerCase())) out.add("back");
        return out;
    }
}
