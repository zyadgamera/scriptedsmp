package com.beyondtheoverworld.smp;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.PointedDripstone;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * /smp spleef <player1> <player2> <rounds>
 *
 * The arena is now much bigger: a snow platform with a configurable radius (default 20, so
 * 41 x 41 instead of the old 13 x 13) above a dripstone floor that grows with it.
 */
public final class Spleef implements Listener {
    static final int CX = 0, CZ = 0;
    static final int PLAT_Y = 249;
    static final int DROP = 31;                        // ~30 block drop to the dripstone

    // set from config.yml (spleef.radius) at the start of every match
    static int PLAT_R = 20;                            // platform half-size -> (2R+1)^2 blocks
    static int SPIKE_R = PLAT_R + 4;                   // dripstone floor reaches past the platform
    static int SPIKE_FLOOR_Y = PLAT_Y - DROP;
    static int LOSE_Y = SPIKE_FLOOR_Y + 6;

    enum Phase { COUNTDOWN, PLAYING, BETWEEN, ENDING }

    record Saved(Location loc, GameMode mode) {}

    static boolean active = false;
    static Phase phase;
    static int timer;
    static UUID id1, id2;
    static String n1, n2;
    static int s1, s2, totalRounds, round;
    static UUID pendingLoser;
    static World world;
    static BukkitRunnable task;
    static final Map<UUID, Saved> SAVED = new HashMap<>();
    static final Map<UUID, Saved> PENDING_RETURN = new HashMap<>();

    static NamespacedKey key() { return new NamespacedKey(Smp.plugin, "spleef_shovel"); }

    static void loadConfig() {
        int r = Smp.plugin.getConfig().getInt("spleef.radius", 20);
        PLAT_R = Math.max(6, Math.min(40, r));
        SPIKE_R = PLAT_R + 4;
        SPIKE_FLOOR_Y = PLAT_Y - DROP;
        LOSE_Y = SPIKE_FLOOR_Y + 6;
    }

    // ------------------------------------------------------------------ command
    static void command(CommandSender s, String[] a) {
        if (a.length >= 1 && a[0].equalsIgnoreCase("stop")) {
            if (!active) { Smp.err(s, "No spleef match is running."); return; }
            finish("Spleef stopped.");
            return;
        }
        if (a.length < 3) { Smp.err(s, "Usage: /smp spleef <player1> <player2> <rounds>  |  /smp spleef stop"); return; }
        Player p1 = Bukkit.getPlayerExact(a[0]), p2 = Bukkit.getPlayerExact(a[1]);
        if (p1 == null || p2 == null) { Smp.err(s, "Both players must be online."); return; }
        if (p1.getUniqueId().equals(p2.getUniqueId())) { Smp.err(s, "Pick two different players."); return; }
        int rounds;
        try { rounds = Integer.parseInt(a[2]); } catch (NumberFormatException e) { Smp.err(s, "Rounds must be a number."); return; }
        if (rounds < 1 || rounds > 20) { Smp.err(s, "Rounds must be 1-20."); return; }
        if (active) { Smp.err(s, "A spleef match is already running. Use /smp spleef stop"); return; }
        start(p1, p2, rounds);
    }

    // ------------------------------------------------------------------ events
    static boolean isPlayer(Player p) { return active && (p.getUniqueId().equals(id1) || p.getUniqueId().equals(id2)); }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !isPlayer(p)) return;
        if (phase != Phase.PLAYING) { e.setCancelled(true); return; }
        if (p.getHealth() - e.getFinalDamage() <= 0) {
            e.setCancelled(true);
            if (pendingLoser == null) pendingLoser = p.getUniqueId();
            p.setHealth(20.0);
            p.setFallDistance(0f);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && isPlayer(p)) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(BlockBreakEvent e) {
        if (!active || !inArena(e.getBlock())) return;
        if (isPlayer(e.getPlayer()) && phase == Phase.PLAYING && e.getBlock().getType() == Material.SNOW_BLOCK) {
            e.setDropItems(false);
        } else {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlace(BlockPlaceEvent e) {
        if (active && inArena(e.getBlock())) e.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Saved s = PENDING_RETURN.remove(e.getPlayer().getUniqueId());
        if (s != null) Bukkit.getScheduler().runTaskLater(Smp.plugin, () -> restore(e.getPlayer(), s), 5L);
    }

    static boolean inArena(Block b) {
        return b.getWorld().equals(world) && Math.abs(b.getX() - CX) <= SPIKE_R + 2 && Math.abs(b.getZ() - CZ) <= SPIKE_R + 2
            && b.getY() >= SPIKE_FLOOR_Y && b.getY() <= PLAT_Y + 6;
    }

    public static void shutdown() {
        if (active) finish(null);
    }

    // ------------------------------------------------------------------ match flow
    static void start(Player a, Player b, int rounds) {
        loadConfig();
        active = true;
        world = Bukkit.getWorlds().get(0);
        id1 = a.getUniqueId();
        id2 = b.getUniqueId();
        n1 = a.getName();
        n2 = b.getName();
        s1 = 0;
        s2 = 0;
        round = 0;
        totalRounds = rounds;
        pendingLoser = null;
        SAVED.clear();
        for (Player p : List.of(a, b)) SAVED.put(p.getUniqueId(), new Saved(p.getLocation().clone(), p.getGameMode()));
        forceChunks(true);
        buildArena();
        for (Player p : List.of(a, b)) { removeShovels(p); giveShovel(p); }
        beginRound();
        task = new BukkitRunnable() { @Override public void run() { tick(); } };
        task.runTaskTimer(Smp.plugin, 1L, 1L);
    }

    static List<Player> players() {
        List<Player> l = new ArrayList<>();
        Player a = Bukkit.getPlayer(id1), b = Bukkit.getPlayer(id2);
        if (a != null) l.add(a);
        if (b != null) l.add(b);
        return l;
    }

    static void beginRound() {
        round++;
        pendingLoser = null;
        buildPlatform();
        discardItems();
        for (Player p : players()) {
            p.setGameMode(GameMode.ADVENTURE);
            p.setHealth(20.0);
            p.setFoodLevel(20);
            p.setSaturation(20f);
            for (PotionEffect pe : p.getActivePotionEffects()) p.removePotionEffect(pe.getType());
            p.setFallDistance(0f);
            p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
            p.teleport(startLoc(p));
        }
        phase = Phase.COUNTDOWN;
        timer = 60;
        sendTitle(players(), Component.text("Round " + round, NamedTextColor.GOLD, TextDecoration.BOLD),
            Component.text("First to " + (totalRounds / 2 + 1) + " wins · " + totalRounds + " round" + (totalRounds == 1 ? "" : "s"), NamedTextColor.GRAY), 0, 30, 5);
    }

    static void tick() {
        if (!active) return;
        Player a = Bukkit.getPlayer(id1), b = Bukkit.getPlayer(id2);
        if (a == null || b == null) { finish("Spleef cancelled: a player left the server."); return; }
        switch (phase) {
            case COUNTDOWN -> {
                for (Player p : List.of(a, b)) lock(p);
                if (timer == 59 || timer == 40 || timer == 20) {
                    int n = timer == 59 ? 3 : timer == 40 ? 2 : 1;
                    sendTitle(List.of(a, b), Component.text(String.valueOf(n), NamedTextColor.YELLOW, TextDecoration.BOLD), Component.empty(), 0, 15, 5);
                    sound(Sound.BLOCK_NOTE_BLOCK_HAT, 1f);
                }
                if (--timer <= 0) {
                    for (Player p : List.of(a, b)) p.setGameMode(GameMode.SURVIVAL);
                    sendTitle(List.of(a, b), Component.text("GO!", NamedTextColor.GREEN, TextDecoration.BOLD), Component.empty(), 0, 15, 5);
                    sound(Sound.BLOCK_NOTE_BLOCK_PLING, 2f);
                    phase = Phase.PLAYING;
                }
            }
            case PLAYING -> {
                discardItems();
                if (pendingLoser == null) {
                    if (a.getLocation().getY() < LOSE_Y || !a.getWorld().equals(world)) pendingLoser = a.getUniqueId();
                    else if (b.getLocation().getY() < LOSE_Y || !b.getWorld().equals(world)) pendingLoser = b.getUniqueId();
                }
                if (pendingLoser != null) roundOver(a, b);
            }
            case BETWEEN -> {
                for (Player p : List.of(a, b)) { p.setHealth(20.0); p.setFallDistance(0f); }
                if (--timer <= 0) beginRound();
            }
            case ENDING -> {
                for (Player p : List.of(a, b)) { p.setHealth(20.0); p.setFallDistance(0f); }
                if (--timer <= 0) finish(null);
            }
        }
    }

    static void roundOver(Player a, Player b) {
        boolean aLost = pendingLoser.equals(id1);
        if (aLost) s2++; else s1++;
        Player winner = aLost ? b : a, loser = aLost ? a : b;
        int ws = aLost ? s2 : s1, ls = aLost ? s1 : s2;

        sendTitle(List.of(winner), Component.text("Round Won!", NamedTextColor.GREEN, TextDecoration.BOLD), score(winner, ws, loser, ls), 0, 50, 10);
        sendTitle(List.of(loser), Component.text("Round Lost!", NamedTextColor.RED, TextDecoration.BOLD), score(loser, ls, winner, ws), 0, 50, 10);
        sound(Sound.ENTITY_PLAYER_LEVELUP, 1f);

        int need = totalRounds / 2 + 1;
        boolean done = round >= totalRounds || s1 >= need || s2 >= need;
        for (Player p : List.of(a, b)) { p.setHealth(20.0); p.setFallDistance(0f); }
        pendingLoser = null;
        if (done) {
            phase = Phase.ENDING;
            timer = 100;
            Component who = s1 == s2 ? Component.text("It's a draw!", NamedTextColor.YELLOW, TextDecoration.BOLD)
                : Component.text((s1 > s2 ? n1 : n2) + " wins the match!", NamedTextColor.GOLD, TextDecoration.BOLD);
            Bukkit.getServer().broadcast(Component.text("[Spleef] ", NamedTextColor.AQUA).append(who)
                .append(Component.text("  " + n1 + " " + s1 + " - " + s2 + " " + n2, NamedTextColor.WHITE)));
        } else {
            phase = Phase.BETWEEN;
            timer = 60;
        }
    }

    static void finish(String msg) {
        if (!active) return;
        active = false;
        if (task != null) { task.cancel(); task = null; }
        for (UUID id : List.of(id1, id2)) {
            Saved s = SAVED.get(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) { removeShovels(p); if (s != null) restore(p, s); }
            else if (s != null) PENDING_RETURN.put(id, s);
        }
        discardItems();
        clearArena();
        forceChunks(false);
        SAVED.clear();
        if (msg != null) Bukkit.getServer().broadcast(Component.text("[Spleef] " + msg, NamedTextColor.AQUA));
    }

    static void restore(Player p, Saved s) {
        removeShovels(p);
        p.setGameMode(s.mode());
        for (PotionEffect pe : p.getActivePotionEffects()) p.removePotionEffect(pe.getType());
        p.setFallDistance(0f);
        p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
        p.teleport(s.loc());
        p.setHealth(20.0);
    }

    // ------------------------------------------------------------------ players
    /** the two players start on opposite sides, with room to move before the fight starts */
    static Location startLoc(Player p) {
        boolean first = p.getUniqueId().equals(id1);
        int off = PLAT_R - 4;
        return new Location(world, CX + 0.5 + (first ? -off : off), PLAT_Y + 1, CZ + 0.5, first ? -90f : 90f, 0f);
    }

    static void lock(Player p) {
        p.setVelocity(new org.bukkit.util.Vector(0, 0, 0));
        p.teleport(startLoc(p));
    }

    static void giveShovel(Player p) {
        ItemStack it = new ItemStack(Material.DIAMOND_SHOVEL);
        ItemMeta m = it.getItemMeta();
        m.addEnchant(Enchantment.EFFICIENCY, 5, true);
        m.setUnbreakable(true);
        m.displayName(Component.text("Spleef Shovel", NamedTextColor.AQUA));
        m.getPersistentDataContainer().set(key(), PersistentDataType.BYTE, (byte) 1);
        it.setItemMeta(m);
        for (ItemStack rest : p.getInventory().addItem(it).values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
    }

    static void removeShovels(Player p) {
        for (int i = 0; i < p.getInventory().getSize(); i++) {
            ItemStack it = p.getInventory().getItem(i);
            if (it != null && it.getType() == Material.DIAMOND_SHOVEL && it.hasItemMeta()
                && it.getItemMeta().getPersistentDataContainer().has(key(), PersistentDataType.BYTE)) p.getInventory().setItem(i, null);
        }
    }

    // ------------------------------------------------------------------ arena
    static void forceChunks(boolean on) {
        int r = SPIKE_R + 8;
        for (int cx = (CX - r) >> 4; cx <= (CX + r) >> 4; cx++)
            for (int cz = (CZ - r) >> 4; cz <= (CZ + r) >> 4; cz++)
                world.setChunkForceLoaded(cx, cz, on);
    }

    static void set(int dx, int y, int dz, Material m) { world.getBlockAt(CX + dx, y, CZ + dz).setType(m, false); }

    /**
     * Only the three layers that matter are touched (dripstone floor, spikes, snow), so even the
     * big arena builds and clears quickly. The sky between them is already empty.
     */
    static void buildArena() {
        BlockData spike = Material.POINTED_DRIPSTONE.createBlockData();
        if (spike instanceof PointedDripstone pd) {
            pd.setVerticalDirection(BlockFace.UP);
            pd.setThickness(PointedDripstone.Thickness.TIP);
        }
        for (int x = -SPIKE_R; x <= SPIKE_R; x++)
            for (int z = -SPIKE_R; z <= SPIKE_R; z++) {
                set(x, SPIKE_FLOOR_Y, z, Material.DRIPSTONE_BLOCK);
                world.getBlockAt(CX + x, SPIKE_FLOOR_Y + 1, CZ + z).setBlockData(spike, false);
            }
        buildPlatform();
    }

    static void buildPlatform() {
        for (int x = -PLAT_R; x <= PLAT_R; x++)
            for (int z = -PLAT_R; z <= PLAT_R; z++) set(x, PLAT_Y, z, Material.SNOW_BLOCK);
    }

    static void clearArena() {
        for (int x = -SPIKE_R - 1; x <= SPIKE_R + 1; x++)
            for (int z = -SPIKE_R - 1; z <= SPIKE_R + 1; z++) {
                set(x, SPIKE_FLOOR_Y, z, Material.AIR);
                set(x, SPIKE_FLOOR_Y + 1, z, Material.AIR);
                set(x, PLAT_Y, z, Material.AIR);
            }
    }

    static void discardItems() {
        if (world == null) return;
        double r = SPIKE_R + 2;
        for (var e : world.getNearbyEntities(new Location(world, CX, (SPIKE_FLOOR_Y + PLAT_Y) / 2.0, CZ), r, 40, r, en -> en instanceof Item)) e.remove();
    }

    // ------------------------------------------------------------------ text / sound
    /** player head icon next to the score; falls back to the name if this server's Adventure doesn't know <head> */
    static Component head(Player p) {
        try {
            Component c = MiniMessage.miniMessage().deserialize("<head:" + p.getName() + ">");
            String plain = PlainTextComponentSerializer.plainText().serialize(c);
            if (!plain.contains("<head")) return c;
        } catch (Exception ignored) { }
        return Component.text(p.getName(), NamedTextColor.GRAY);
    }

    static Component score(Player me, int mine, Player other, int theirs) {
        return Component.text().append(head(me)).append(Component.text(" " + mine + " - " + theirs + " ", NamedTextColor.WHITE))
            .append(head(other)).build();
    }

    static void sendTitle(List<Player> to, Component title, Component sub, int in, int stay, int out) {
        Title t = Title.title(title, sub, Title.Times.times(Duration.ofMillis(in * 50L), Duration.ofMillis(stay * 50L), Duration.ofMillis(out * 50L)));
        for (Player p : to) p.showTitle(t);
    }

    static void sound(Sound s, float pitch) {
        world.playSound(new Location(world, CX + 0.5, PLAT_Y + 1, CZ + 0.5), s, 1f, pitch);
    }
}
