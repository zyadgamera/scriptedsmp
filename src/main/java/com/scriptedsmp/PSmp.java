package com.scriptedsmp.paper;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.bukkit.event.player.PlayerJoinEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.MusicInstrument;
import org.bukkit.Registry;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.meta.MusicInstrumentMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;
import java.util.stream.Collectors;

/** ScriptedSMP for Paper 1.21.11 (no VexBot-dependent commands). */
public class PSmp extends JavaPlugin implements Listener, TabExecutor {
    public static PSmp plugin;
    final Set<UUID> immortal = new HashSet<>();
    final Set<UUID> keepinv = new HashSet<>();

    @Override
    public void onEnable() {
        plugin = this;
        saveDefaultConfig();
        for (String s : getConfig().getStringList("immortal")) try { immortal.add(UUID.fromString(s)); } catch (Exception ignored) {}
        for (String s : getConfig().getStringList("keepinv")) try { keepinv.add(UUID.fromString(s)); } catch (Exception ignored) {}
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new PManhunt(), this);
        getServer().getPluginManager().registerEvents(new PSpleef(), this);
        PManhunt.startTask();
        Objects.requireNonNull(getCommand("smp")).setExecutor(this);
        Objects.requireNonNull(getCommand("smp")).setTabCompleter(this);
    }

    @Override
    public void onDisable() {
        PSpleef.shutdown();
    }

    void save() {
        getConfig().set("immortal", immortal.stream().map(UUID::toString).collect(Collectors.toList()));
        getConfig().set("keepinv", keepinv.stream().map(UUID::toString).collect(Collectors.toList()));
        saveConfig();
    }

    static void msg(CommandSender s, String text) { s.sendMessage(Component.text(text, NamedTextColor.GREEN)); }
    static void err(CommandSender s, String text) { s.sendMessage(Component.text(text, NamedTextColor.RED)); }

    // ------------------------------------------------------------------ events
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !immortal.contains(p.getUniqueId())) return;
        if (p.getHealth() - e.getFinalDamage() > 0) return;
        EntityDamageEvent.DamageCause c = e.getCause();
        boolean bypass = c == EntityDamageEvent.DamageCause.VOID || c == EntityDamageEvent.DamageCause.KILL
            || c == EntityDamageEvent.DamageCause.SUICIDE;
        // a held totem pops normally (vanilla) unless the damage can't be stopped by a totem
        if (!bypass && hasTotem(p)) return;
        e.setCancelled(true);
        if (p.getHealth() > 1.0) p.setHealth(1.0);
    }

    static boolean hasTotem(Player p) {
        return p.getInventory().getItemInMainHand().getType() == Material.TOTEM_OF_UNDYING
            || p.getInventory().getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING;
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (keepinv.contains(e.getEntity().getUniqueId())) {
            e.setKeepInventory(true);
            e.getDrops().clear();
            e.setKeepLevel(true);
            e.setDroppedExp(0);
        }
    }

    // ------------------------------------------------------------------ commands
    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (a.length == 0) { err(s, "Usage: /smp <immortality|keepinv|durability|pot|nick|skin|null|horn|manhunt|spleef>"); return true; }
        switch (a[0].toLowerCase()) {
            case "immortality" -> immortalityCmd(s, a);
            case "keepinv" -> keepinvCmd(s, a);
            case "durability" -> durabilityCmd(s, a);
            case "pot" -> potCmd(s, a);
            case "nick" -> nickCmd(s, a);
            case "skin" -> skinCmd(s, a);
            case "null" -> nullCmd(s, a);
            case "horn" -> hornCmd(s, a);
            case "manhunt" -> PManhunt.command(s, Arrays.copyOfRange(a, 1, a.length));
            case "spleef" -> PSpleef.command(s, Arrays.copyOfRange(a, 1, a.length));
            default -> err(s, "Unknown subcommand.");
        }
        return true;
    }

    private Player player(CommandSender s, String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) err(s, "Player '" + name + "' is not online.");
        return p;
    }

    private void immortalityCmd(CommandSender s, String[] a) {
        if (a.length >= 2 && a[1].equalsIgnoreCase("list")) {
            String names = immortal.stream().map(id -> { var o = Bukkit.getOfflinePlayer(id); return o.getName() == null ? id.toString() : o.getName(); })
                .collect(Collectors.joining(", "));
            msg(s, "Immortal: " + (names.isEmpty() ? "nobody" : names));
            return;
        }
        if (a.length < 3) { err(s, "Usage: /smp immortality <set|unset> <player> | list"); return; }
        Player p = player(s, a[2]);
        if (p == null) return;
        if (a[1].equalsIgnoreCase("set")) { immortal.add(p.getUniqueId()); msg(s, p.getName() + " is now immortal"); }
        else if (a[1].equalsIgnoreCase("unset")) { immortal.remove(p.getUniqueId()); msg(s, p.getName() + " is no longer immortal"); }
        else { err(s, "Usage: /smp immortality <set|unset> <player> | list"); return; }
        save();
    }

    private void keepinvCmd(CommandSender s, String[] a) {
        if (a.length < 3) { err(s, "Usage: /smp keepinv <player> <on|off>"); return; }
        Player p = player(s, a[1]);
        if (p == null) return;
        if (a[2].equalsIgnoreCase("on")) { keepinv.add(p.getUniqueId()); msg(s, "Keep inventory ON for " + p.getName()); }
        else if (a[2].equalsIgnoreCase("off")) { keepinv.remove(p.getUniqueId()); msg(s, "Keep inventory OFF for " + p.getName()); }
        else { err(s, "Usage: /smp keepinv <player> <on|off>"); return; }
        save();
    }

    private void durabilityCmd(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) { err(s, "Players only."); return; }
        if (a.length < 3 || !a[1].equalsIgnoreCase("set")) { err(s, "Usage: /smp durability set <remaining>"); return; }
        ItemStack it = p.getInventory().getItemInMainHand();
        int max = it.getType().getMaxDurability();
        ItemMeta meta = it.getItemMeta();
        if (max <= 0 || !(meta instanceof Damageable d)) { err(s, "Hold an item that has durability"); return; }
        int want;
        try { want = Integer.parseInt(a[2]); } catch (NumberFormatException ex) { err(s, "Number please."); return; }
        want = Math.max(1, Math.min(max, want));
        d.setDamage(max - want);
        it.setItemMeta(meta);
        msg(s, "Durability set to " + want + "/" + max);
    }

    private void potCmd(CommandSender s, String[] a) {
        if (a.length < 4) { err(s, "Usage: /smp pot <player> <minutes> <1|2>"); return; }
        Player p = player(s, a[1]);
        if (p == null) return;
        double minutes; int level;
        try { minutes = Double.parseDouble(a[2]); level = Integer.parseInt(a[3]); }
        catch (NumberFormatException ex) { err(s, "Minutes and level must be numbers."); return; }
        if (level < 1 || level > 2 || minutes < 0.05) { err(s, "Level must be 1 or 2, minutes at least 0.05."); return; }
        int ticks = (int) Math.round(minutes * 60 * 20);
        int amp = level - 1;
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, ticks, amp));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks, amp));
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, ticks, 0)); // always normal level
        msg(s, "Gave " + p.getName() + " Strength " + level + ", Speed " + level + " and Fire Resistance (normal) for " + minutes + " min");
    }

    // ------------------------------------------------------------------ nick / skin
    /** saved under config "overrides.<uuid>": nick, value, sig (skin), realName, origValue, origSig */
    private void remember(Player p) {
        String base = "overrides." + p.getUniqueId();
        if (getConfig().isSet(base + ".realName")) return;
        getConfig().set(base + ".realName", p.getName());
        for (ProfileProperty pr : p.getPlayerProfile().getProperties()) {
            if (pr.getName().equals("textures")) {
                getConfig().set(base + ".origValue", pr.getValue());
                getConfig().set(base + ".origSig", pr.getSignature());
            }
        }
    }

    /** builds the profile from the saved overrides and shows it to everyone */
    void applyOverrides(Player p) {
        String base = "overrides." + p.getUniqueId();
        if (!getConfig().isSet(base + ".realName")) return;
        String name = getConfig().getString(base + ".nick", getConfig().getString(base + ".realName"));
        String value = getConfig().getString(base + ".value", getConfig().getString(base + ".origValue"));
        String sig = getConfig().isSet(base + ".value") ? getConfig().getString(base + ".sig") : getConfig().getString(base + ".origSig");
        PlayerProfile np = Bukkit.createProfile(p.getUniqueId(), name);
        if (value != null) np.setProperty(new ProfileProperty("textures", value, sig));
        p.setPlayerProfile(np);
        p.displayName(Component.text(name));
        p.playerListName(Component.text(name));
        // make other players re-create this player so the new skin/name shows without relogging
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (o.equals(p)) continue;
                o.hidePlayer(this, p);
                o.showPlayer(this, p);
            }
        }, 2L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTaskLater(this, () -> applyOverrides(e.getPlayer()), 2L);
    }

    private void nickCmd(CommandSender s, String[] a) {
        if (a.length < 3) { err(s, "Usage: /smp nick <player> <name|reset>"); return; }
        Player p = player(s, a[1]);
        if (p == null) return;
        remember(p);
        String base = "overrides." + p.getUniqueId();
        if (a[2].equalsIgnoreCase("reset")) getConfig().set(base + ".nick", null);
        else if (a[2].matches("[A-Za-z0-9_]{1,16}")) getConfig().set(base + ".nick", a[2]);
        else { err(s, "Nick must be 1-16 letters, numbers or _ (Minecraft limit)"); return; }
        saveConfig();
        applyOverrides(p);
        msg(s, "Nick updated");
    }

    private void skinCmd(CommandSender s, String[] a) {
        if (a.length < 3) { err(s, "Usage: /smp skin <player> <username|reset>"); return; }
        Player p = player(s, a[1]);
        if (p == null) return;
        remember(p);
        String base = "overrides." + p.getUniqueId();
        if (a[2].equalsIgnoreCase("reset")) {
            getConfig().set(base + ".value", null);
            getConfig().set(base + ".sig", null);
            saveConfig();
            applyOverrides(p);
            msg(s, "Skin reset");
            return;
        }
        String user = a[2];
        if (!user.matches("[A-Za-z0-9_]{1,16}")) { err(s, "Not a valid Minecraft username"); return; }
        msg(s, "Fetching skin of " + user + "...");
        Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
            try {
                String[] res = fetchSkin(user);
                Bukkit.getScheduler().runTask(this, () -> {
                    getConfig().set(base + ".value", res[0]);
                    getConfig().set(base + ".sig", res[1]);
                    saveConfig();
                    applyOverrides(p);
                    msg(s, "Skin set to " + user + "'s");
                });
            } catch (Exception ex) {
                Bukkit.getScheduler().runTask(this, () -> err(s, String.valueOf(ex.getMessage())));
            }
        });
    }

    /** Mojang lookup of any real account: {textureValue, textureSignature} */
    static String[] fetchSkin(String username) throws Exception {
        java.net.http.HttpClient http = java.net.http.HttpClient.newHttpClient();
        var r1 = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.mojang.com/users/profiles/minecraft/" + username)).GET().build(),
            java.net.http.HttpResponse.BodyHandlers.ofString());
        if (r1.statusCode() != 200) throw new RuntimeException("No Minecraft account named " + username);
        String id = JsonParser.parseString(r1.body()).getAsJsonObject().get("id").getAsString();
        var r2 = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false")).GET().build(),
            java.net.http.HttpResponse.BodyHandlers.ofString());
        if (r2.statusCode() == 429) throw new RuntimeException("Mojang is rate-limiting skin lookups, try again in a minute");
        if (r2.statusCode() != 200) throw new RuntimeException("Couldn't fetch that skin (HTTP " + r2.statusCode() + ")");
        for (JsonElement e : JsonParser.parseString(r2.body()).getAsJsonObject().getAsJsonArray("properties")) {
            var o = e.getAsJsonObject();
            if ("textures".equals(o.get("name").getAsString()))
                return new String[]{ o.get("value").getAsString(), o.has("signature") ? o.get("signature").getAsString() : null };
        }
        throw new RuntimeException("That account has no skin data");
    }


    // ------------------------------------------------------------------ VexBot commands (needs the VexBot plugin)
    static final List<String> HORNS = List.of("ponder", "sing", "seek", "feel", "admire", "call", "yearn", "dream");
    static final String HORN_TEAM = "antagonists";
    static final int HORN_AMOUNT = 25;
    final Map<UUID, Long> hornCooldown = new HashMap<>();

    /** run a command as the console, positioned at (and executing as) the player */
    static void vex(Player p, String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "execute as " + p.getName() + " at " + p.getName() + " run " + cmd);
    }

    private void nullCmd(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) { err(s, "Players only."); return; }
        int n;
        try { n = Integer.parseInt(a.length > 1 ? a[1] : ""); } catch (NumberFormatException e) { err(s, "Usage: /smp null <1-500>"); return; }
        if (n < 1 || n > 500) { err(s, "Amount must be 1-500."); return; }
        vex(p, "vexbot null portalspawn ~ ~ ~ " + n);
        msg(s, "Sent: vexbot null portalspawn ~ ~ ~ " + n);
    }

    private void hornCmd(CommandSender s, String[] a) {
        if (a.length < 4) { err(s, "Usage: /smp horn <player> <" + String.join("|", HORNS) + "> <kit>"); return; }
        Player p = player(s, a[1]);
        if (p == null) return;
        String horn = a[2].toLowerCase().replace("_goat_horn", "");
        if (!HORNS.contains(horn)) { err(s, "Unknown horn. Use: " + String.join(", ", HORNS)); return; }
        ItemStack it = new ItemStack(Material.GOAT_HORN);
        MusicInstrumentMeta m = (MusicInstrumentMeta) it.getItemMeta();
        MusicInstrument inst = Registry.INSTRUMENT.get(NamespacedKey.minecraft(horn + "_goat_horn"));
        if (inst != null) m.setInstrument(inst);
        m.getPersistentDataContainer().set(new NamespacedKey(this, "kit"), PersistentDataType.STRING, a[3]);
        m.displayName(Component.text("Kit Horn: " + a[3], NamedTextColor.GOLD));
        it.setItemMeta(m);
        for (ItemStack rest : p.getInventory().addItem(it).values()) p.getWorld().dropItemNaturally(p.getLocation(), rest);
        msg(s, "Gave " + p.getName() + " a " + horn + " horn for kit " + a[3]);
    }

    @EventHandler
    public void onHorn(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        if (it == null || it.getType() != Material.GOAT_HORN || !it.hasItemMeta()) return;
        String kit = it.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(this, "kit"), PersistentDataType.STRING);
        if (kit == null || kit.isEmpty()) return;
        Player p = e.getPlayer();
        long now = System.currentTimeMillis();
        if (now - hornCooldown.getOrDefault(p.getUniqueId(), 0L) < 3000) return; // interact fires per hand
        hornCooldown.put(p.getUniqueId(), now);
        vex(p, "vexbot settings advancedspawn true");
        vex(p, "vexbot team create " + HORN_TEAM);   // harmless if it already exists
        vex(p, "vexbot team " + HORN_TEAM + " massspawn " + HORN_AMOUNT + " " + kit);
    }

    /** kit names for tab-complete: looks for a kits folder inside VexBot's plugin folder (file names without extension) */
    static List<String> kitNames() {
        List<String> out = new ArrayList<>();
        try {
            var vb = Bukkit.getPluginManager().getPlugin("VexBot");
            java.io.File base = vb != null ? vb.getDataFolder() : new java.io.File(plugin.getDataFolder().getParentFile(), "VexBot");
            java.io.File[] dirs = base.listFiles(java.io.File::isDirectory);
            if (dirs != null) for (java.io.File d : dirs) {
                if (!d.getName().toLowerCase().contains("kit")) continue;
                java.io.File[] fs = d.listFiles(java.io.File::isFile);
                if (fs != null) for (java.io.File k : fs) {
                    String n = k.getName();
                    int dot = n.lastIndexOf('.');
                    out.add(dot > 0 ? n.substring(0, dot) : n);
                }
            }
        } catch (Exception ignored) {}
        Collections.sort(out);
        return out;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String label, String[] a) {
        List<String> players = Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        List<String> out = new ArrayList<>();
        if (a.length == 1) out = List.of("immortality", "keepinv", "durability", "pot", "nick", "skin", "null", "horn", "manhunt", "spleef");
        else switch (a[0].toLowerCase()) {
            case "immortality" -> out = a.length == 2 ? List.of("set", "unset", "list") : a.length == 3 ? players : out;
            case "keepinv" -> out = a.length == 2 ? players : a.length == 3 ? List.of("on", "off") : out;
            case "durability" -> out = a.length == 2 ? List.of("set") : out;
            case "pot" -> out = a.length == 2 ? players : a.length == 4 ? List.of("1", "2") : out;
            case "nick", "skin" -> out = a.length == 2 ? players : a.length == 3 ? List.of("reset") : out;
            case "horn" -> out = a.length == 2 ? players : a.length == 3 ? HORNS : a.length == 4 ? kitNames() : out;
            case "manhunt" -> out = a.length == 2 ? merge(List.of("stop"), players)
                : (a.length == 4 ? List.of("true", "false") : (a.length == 3 || a.length == 5 || a.length == 6) ? players : out);
            case "spleef" -> out = a.length == 2 ? merge(List.of("stop"), players) : a.length == 3 ? players : out;
            default -> {}
        }
        String last = a[a.length - 1].toLowerCase();
        return out.stream().filter(x -> x.toLowerCase().startsWith(last)).collect(Collectors.toList());
    }

    private static List<String> merge(List<String> a, List<String> b) { List<String> l = new ArrayList<>(a); l.addAll(b); return l; }
}
