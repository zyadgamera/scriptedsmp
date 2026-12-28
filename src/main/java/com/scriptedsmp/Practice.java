package com.scriptedsmp;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.decoration.MannequinEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.LightUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryOps;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.NbtReadView;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ErrorReporter;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PvP practice against a mannequin bot, in a private arena high in the sky.
 *
 * Safety: everything the player owns is written to disk before anything is taken, and is only
 * deleted once it has been given back. Leaving, disconnecting, a server stop and a crash all
 * end up in restore().
 */
public final class Practice {


    enum Mode {
        SMP("smp"), AXE("axe"), SWORDPVP("swordpvp"), NETHPOT("nethpot"), POTPVP("potpvp"), SPEARPVP("spearpvp"), UHC("uhc"),
        CRYSTALPVP("crystalpvp"), CREEPER("creeper"), TRIDENT("trident"), MOLE("mole"), KIT("kit"), SUMO("sumo"), BOXING("boxing"), CARTPVP("cartpvp"),
        MACEPVP("macepvp"), ELYPVP("elypvp"), SWORD("sword"), STUNSLAM("stunslam"), STUNWEB("stunweb"), DIVEBOMB("divebomb"),
        LUNGEMACE("lungemace"), LUNGERACE("lungerace"), CART("cart"), CRYSTAL("crystal"), ANCHOR("anchor"),
        BOW("bow"), MLG("mlg"), RUSH("rush"), DEFUSE("defuse");

        final String id, help;
        Mode(String id) { this.id = id; this.help = Catalog.entry(id) == null ? "" : Catalog.entry(id).help(); }
        boolean lunge() { return this == LUNGERACE; }
        /** a real fight: the bot walks, hits back and you have normal health */
        boolean duel() { return ordinal() <= CARTPVP.ordinal(); }
        /** kits for fighting a friend; there is no bot for these */
        boolean friendOnly() { return this == MACEPVP || this == ELYPVP; }
        /** flat walled arena, made for combos */
        boolean flat() { return duel() || friendOnly() || this == SWORD; }
        /** modes where you set up an explosion against the clock */
        boolean boom() { return this == CART || this == CRYSTAL || this == ANCHOR; }
        boolean hasBot() { return this != LUNGERACE && this != MLG && this != DEFUSE; }
        /** how long a timed round lasts, in ticks; 0 = no limit */
        int limit() { return this == DEFUSE ? 1200 : this == RUSH ? 600 : 0; }
        /** best = lowest number */
        boolean timed() { return boom() || this == LUNGERACE || this == BOW; }
    }

    static final int FLOOR = 230;          // the block players stand on
    static final int LAVA = FLOOR - 26;
    static final int SPACING = 500;        // distance between two arenas
    static final int BASE = 3_000_000;
    static final int TRIES = 10;
    static final double LAUNCH = 1.19;      // about 8 blocks up
    static final int LAYOUT_TICKS = 200;   // 10 seconds to arrange your items
    static final Random RNG = new Random();
    static final String TAG = "scriptedsmp_practice_bot";

    static final class Session {
        UUID player;
        Mode mode;
        boolean hard;
        int diff;                          // 0 easy, 1 normal, 2 hard, 3 god, 4 npc
        Map<Integer, ItemStack> kit = Map.of(); // the fighting kit, which the bot wears too
        String twist = "none";
        net.minecraft.world.Difficulty was;  // world difficulty before creeper pvp
        String variant = "";
        int cartWait;                      // ticks without a TNT cart
        boolean flew;                      // divebomb: has been in the air this round
        boolean splat, landed;             // mlg
        int settled;                       // mlg: ticks since reaching the ground
        String mlg = "water";              // mlg: the item for this round
        final List<String> queue = new ArrayList<>(); // random mlg: what is still to come
        boolean dressed, engaged;          // vexbot: has its kit / is allowed to fight
        int spawnWait;
        UUID kitOwner;                     // friend duels: whose custom kit both use
        int strafe = 1, wins, losses;
        String map = "classic";
        int arena = 13;                    // half the width of the floor
        final List<BlockPos> placed = new ArrayList<>(); // webs and rails the bot put down
        int again;                         // ticks until a finished run restarts
        int combo, lastBoom = -100;        // crystal combo
        boolean npc() { return diff == 4; }
        boolean lit;                       // lighting has been sent after building
        int litAt = -1;
        int slot;
        BlockPos center;                   // floor block in the middle of the arena
        LivingEntity bot;                  // a VexBot in fights, a mannequin in drills
        Vec3d anchor;                      // where the bot belongs
        final Map<BlockPos, BlockState> built = new HashMap<>();   // every block of the map
        final Set<BlockPos> floor = new HashSet<>();                // the parts you stand and place on
        final List<BlockPos> shell = new ArrayList<>();             // lava lake and border wall
        int lived;                         // ticks since the map was built
        int waterless;                     // mlg: ticks on the ground without water
        final List<long[]> forced = new ArrayList<>();  // chunks we force-loaded

        int tries, hits, streak, best;
        int age;
        int shieldDownFor;                 // ticks left with the shield broken
        boolean shieldOn;
        int resetIn;                       // ticks until the next round, 0 = playing
        boolean done;                      // out of tries, waiting for the player to choose

        boolean running;                   // lunge: started, divebomb: in the air
        int groundTicks;
        double heading;                    // lunge: direction of travel between platforms
        final List<BlockPos> pads = new ArrayList<>();
        long raceStart;

        Vec3d wander;                      // where the bot is walking to
        int wanderIn;
        int startTick = -1;                // explosion modes: tick the first block went down
        int layout;                        // ticks left to arrange items
        int launchIn;                      // ticks until the pending launch
        List<Vec3d> route = List.of();     // lunge race: the track, one point per block
        int progress, checkpoint;
        int clock, popAt, popped;           // timed rounds
        BlockPos mark;                     // pearl target
        Entity threat;                     // cart defuse
    }

    static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    static final Map<UUID, String[]> LAST = new HashMap<>();      // mode, variant, difficulty
    static final Map<Integer, BlockPos> SPOTS = new HashMap<>();   // checked arena places, per slot
    static final Set<BlockPos> DIRTY = new HashSet<>();            // arenas still being removed

    // ------------------------------------------------------------------ setup
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("practice")
            .executes(ctx -> menu(ctx.getSource().getPlayerOrThrow()));
        for (Mode m : Mode.values()) {
            if (m.friendOnly()) continue;
            LiteralArgumentBuilder<ServerCommandSource> node = CommandManager.literal(m.id)
                .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, 0, ""));
            boolean levels = Catalog.levels(m.id);
            for (int d = 0; d < (levels ? 5 : 0); d++) {
                int level = d;
                node.then(CommandManager.literal(Catalog.DIFFICULTIES[d].toLowerCase())
                    .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, level, "")));
            }
            for (String variant : Catalog.entry(m.id).variants()) {
                var choice = CommandManager.literal(variant)
                    .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, 1, variant));
                for (int d = 0; d < (levels ? 5 : 0); d++) {
                    int level = d;
                    choice.then(CommandManager.literal(Catalog.DIFFICULTIES[d].toLowerCase())
                        .executes(ctx -> start(ctx.getSource().getPlayerOrThrow(), m, level, variant)));
                }
                node.then(choice);
            }
            root.then(node);
        }
        return root
            .then(CommandManager.literal("again").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                String[] last = LAST.get(p.getUuid());
                if (last == null) return menu(p);
                pick(p, last[0], last[1], last[2]);
                return 1;
            }))
            .then(CommandManager.literal("customkit").executes(ctx -> { CustomKit.open(ctx.getSource().getPlayerOrThrow()); return 1; }))
            .then(CommandManager.literal("twist").executes(ctx -> { Twists.menu(ctx.getSource().getPlayerOrThrow()); return 1; }))
            .then(CommandManager.literal("stats").executes(ctx -> stats(ctx.getSource().getPlayerOrThrow())))
            .then(CommandManager.literal("layout").executes(ctx -> redoLayout(ctx.getSource().getPlayerOrThrow()))
                .then(CommandManager.literal("reset").executes(ctx -> resetLayouts(ctx.getSource().getPlayerOrThrow()))))
            .then(CommandManager.literal("stop").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                if (!SESSIONS.containsKey(p.getUuid())) {
                    ctx.getSource().sendError(Text.literal("You're not practising."));
                    return 0;
                }
                end(p);
                return 1;
            }));
    }

    static int resetLayouts(ServerPlayerEntity p) {
        try { Files.deleteIfExists(dataFile("layouts", p.getUuid())); } catch (Exception e) { e.printStackTrace(); }
        p.sendMessage(Text.literal("Saved layouts cleared.").formatted(Formatting.GREEN), false);
        return 1;
    }

    static void pick(ServerPlayerEntity p, String mode, String variant, String difficulty) {
        if (StepBlock.playing(p.getUuid())) return;
        if (mode.equals("stop")) {
            if (SESSIONS.containsKey(p.getUuid())) end(p);
            return;
        }
        for (Mode m : Mode.values()) {
            if (!m.id.equals(mode)) continue;
            int diff = difficulty.matches("[0-4]") ? Integer.parseInt(difficulty) : 1;
            start(p, m, diff, variant);
        }
    }

    static Text button(String label, String cmd, Formatting color) {
        return Text.literal("[" + label + "]").styled(st -> st.withColor(color).withClickEvent(new ClickEvent.RunCommand(cmd)));
    }

    /** Opens the screen; without the mod on your computer you get a chat list instead. */
    static int menu(ServerPlayerEntity p) {
        if (!Net.open(p, openData(p))) ChestMenu.practice(p);
        return 1;
    }

    static final List<Entity> STRAYS = new ArrayList<>();

    static void init() {
        VexFight.init();
        ServerTickEvents.END_SERVER_TICK.register(Practice::tick);
        ServerTickEvents.END_SERVER_TICK.register(server -> { if (server.getTicks() % 100 == 99) VexFight.sweepStrays(server); });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> { SPOTS.clear(); DIRTY.clear(); });
        // a bot left behind by a crash is removed as soon as its chunk loads
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!entity.getCommandTags().contains(TAG)) return;
            for (Session s : SESSIONS.values()) if (s.bot == entity) return;
            STRAYS.add(entity);
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            for (Session s : SESSIONS.values()) {
                if (s.bot == entity) return botDamaged(s, source, amount);
            }
            if (entity instanceof ServerPlayerEntity p && SESSIONS.containsKey(p.getUuid())) {
                Session s = SESSIONS.get(p.getUuid());
                // boxing counts the bot's punches
                if (s.mode == Mode.BOXING && s.bot != null && source.getAttacker() == s.bot && s.age - s.popped >= 10) {
                    s.popped = s.age;
                    punch(p, p.getEntityWorld().getServer().getOverworld(), s, false);
                }
                // mlg: nothing hurts, but a fall that would have killed you counts as a splat
                if (s.mode == Mode.MLG && source.isIn(DamageTypeTags.IS_FALL) && amount >= p.getMaxHealth()) s.splat = true;
                if (setting(p.getUuid(), "god")) return false;
                boolean fall = source.isIn(DamageTypeTags.IS_FALL) || source.getName().equals("flyIntoWall");
                // outside duels any damage that gets through is soaked by Resistance V
                return !fall || (s.mode != Mode.MLG && !setting(p.getUuid(), "nofall"));
            }
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p && SESSIONS.containsKey(p.getUuid())) {
                Session s = SESSIONS.get(p.getUuid());
                if (s.mode.duel()) {
                    if (ScriptedSmp.hasTotem(p)) return true; // let the totem pop
                    p.setHealth(p.getMaxHealth());
                    lose(p, s);
                    return false;
                }
                p.setHealth(p.getMaxHealth());
                end(p);
                return false;
            }
            for (Session s : SESSIONS.values()) {
                if (s.bot != entity) continue;
                if (VexFight.uses(s)) {
                    if (ScriptedSmp.hasTotem((ServerPlayerEntity) s.bot)) return true;
                    VexFight.botDied(s);
                    return false;
                }
                s.bot.setHealth(s.bot.getMaxHealth());
                return false;
            }
            return true;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            Session s = SESSIONS.remove(p.getUuid());
            if (s == null) return;
            clearArena(server, s, false);
            giveBack(p); // the file stays, so joining again restores a second time to be sure
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if (!SESSIONS.containsKey(p.getUuid()) && Files.exists(saveFile(p.getUuid()))) {
                clearLeftover(server, p.getUuid());
                restore(p);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Session s : new ArrayList<>(SESSIONS.values())) {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.player);
                if (p != null) end(p); else { SESSIONS.remove(s.player); clearArena(server, s, false); }
            }
            Work.flush();
        });
    }

    // ------------------------------------------------------------------ start / stop
    static int start(ServerPlayerEntity p, Mode mode, int diff, String variantAndMap) {
        String[] parts = variantAndMap.split(":", 2);
        String variant = parts[0];
        String wanted = parts.length > 1 ? parts[1] : "random";
        if (mode.friendOnly() || Duels.in(p.getUuid())) return 0;
        MinecraftServer server = p.getEntityWorld().getServer();
        ServerWorld w = server.getOverworld();
        Catalog.Entry entry = Catalog.entry(mode.id);
        if (entry.variants().length > 0 && !List.of(entry.variants()).contains(variant)) variant = entry.variants()[0];
        LAST.put(p.getUuid(), new String[]{mode.id, variant + ":" + wanted, "" + diff});

        Session old = SESSIONS.remove(p.getUuid());
        boolean newMode = old == null || old.mode != mode || !old.variant.equals(variant);
        if (old == null && Files.exists(saveFile(p.getUuid()))) {
            restore(p);
            // still there = it couldn't be given back; never overwrite it
            if (Files.exists(saveFile(p.getUuid()))) return 0;
        }
        // Only a normal (not already practising) player gets saved, or we would save practice gear.
        if (old == null && !save(p)) {
            p.sendMessage(Text.literal("Couldn't save your inventory, so practice did not start.").formatted(Formatting.RED), false);
            return 0;
        }

        Session s = new Session();
        s.player = p.getUuid();
        s.mode = mode;
        s.diff = diff;
        s.hard = diff == 2 || diff == 3;
        if (diff >= 3 && !mode.duel()) s.diff = diff == 4 ? 0 : 2;
        s.variant = variant;
        Set<Integer> used = new HashSet<>();
        for (Session other : SESSIONS.values()) used.add(other.slot);
        if (old != null) s.slot = old.slot;
        while (used.contains(s.slot)) s.slot++;
        s.center = SPOTS.computeIfAbsent(s.slot, slot -> findSpot(w, slot));
        s.map = Arenas.pick(mode, wanted, setting(p.getUuid(), "maps"), old == null ? "" : old.map);
        s.arena = Arenas.halfSize(mode, s.map);
        // switching modes keeps the lava and the wall when they are the same size, which is much faster
        boolean keep = old != null && old.center.equals(s.center) && radius(old.mode) == radius(mode)
            && old.map.equals("classic") && s.map.equals("classic");
        if (old != null) clearArena(server, old, keep);
        if (old != null && !keep) Work.flush(); // the old map has to be gone before the new one goes down
        if (DIRTY.contains(s.center)) { Work.flush(); DIRTY.clear(); }
        recordArena(p.getUuid(), s); // so it can be removed even after a crash

        p.closeHandledScreen();
        p.stopRiding();
        p.teleport(w, s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() - 5.5, Set.of(), 0, 0, true);
        p.changeGameMode(GameMode.SURVIVAL);
        p.clearStatusEffects();
        p.setHealth(p.getMaxHealth());
        SESSIONS.put(p.getUuid(), s);
        try {
            String kitName = Kits.name(mode, s.variant);
            if (kitName != null) s.kit = Kits.load(w, kitName, s.player);
            if (mode.duel()) s.twist = Twists.of(s.player);
            if (mode == Mode.CREEPER && w.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
                s.was = w.getDifficulty(); // creepers can't exist on peaceful
                server.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            }
            buildArena(w, s);
            spawnBot(w, s);
            s.layout = newMode && !mode.equals(Mode.MLG) && setting(p.getUuid(), "layout") ? LAYOUT_TICKS : 0;
            resetRound(p, w, s);
            // every mode starts on your first hotbar slot
            p.getInventory().setSelectedSlot(0);
            p.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(0));
        } catch (Throwable t) {
            t.printStackTrace();
            end(p);
            p.sendMessage(Text.literal("Practice failed to start: " + t).formatted(Formatting.RED), false);
            return 0;
        }
        p.sendMessage(Text.literal(entry.title() + "  -  F resets  ")
            .formatted(Formatting.AQUA).append(button("Menu", "/smp practice", Formatting.LIGHT_PURPLE))
            .append(Text.literal(" ")).append(button("Stop", "/smp practice stop", Formatting.RED)), false);
        return 1;
    }

    /** Ends the session and puts the player back exactly as they were. */
    static void end(ServerPlayerEntity p) {
        Session s = SESSIONS.remove(p.getUuid());
        if (s != null) clearArena(p.getEntityWorld().getServer(), s, false);
        restore(p);
    }

    // ------------------------------------------------------------------ layouts and records
    static Path dataFile(String kind, UUID id) { return saveDir().resolve(kind).resolve(id + ".dat"); }

    static NbtCompound readData(String kind, UUID id) {
        try {
            Path f = dataFile(kind, id);
            if (Files.exists(f)) return NbtIo.readCompressed(f, NbtSizeTracker.ofUnlimitedBytes());
        } catch (Exception e) { e.printStackTrace(); }
        return new NbtCompound();
    }

    static void writeData(String kind, UUID id, NbtCompound data) {
        try {
            Files.createDirectories(dataFile(kind, id).getParent());
            NbtIo.writeCompressed(data, dataFile(kind, id));
        } catch (Exception e) { e.printStackTrace(); }
    }

    static String itemId(ItemStack stack) { return Registries.ITEM.getId(stack.getItem()).toString(); }

    /** Remembers which slot each item is in (hotbar, inventory and offhand). */
    static void saveLayout(ServerPlayerEntity p, Session s) {
        NbtCompound all = readData("layouts", p.getUuid());
        NbtCompound mode = all.getCompoundOrEmpty(s.mode.id).copy();
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (i >= 36 && i < 40) continue; // armour is fixed
            ItemStack stack = p.getInventory().getStack(i);
            if (!stack.isEmpty()) mode.putInt(itemId(stack), i);
        }
        all.put(s.mode.id, mode);
        writeData("layouts", p.getUuid(), all);
    }

    /** Moves whatever is on the cursor or in the crafting grid back, so it isn't lost. */
    static void collectLoose(ServerPlayerEntity p) {
        List<ItemStack> loose = new ArrayList<>();
        loose.add(p.playerScreenHandler.getCursorStack().copy());
        for (int i = 0; i < p.playerScreenHandler.getCraftingInput().size(); i++) {
            loose.add(p.playerScreenHandler.getCraftingInput().getStack(i).copy());
        }
        p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
        p.playerScreenHandler.getCraftingInput().clear();
        for (ItemStack stack : loose) if (!stack.isEmpty()) p.getInventory().insertStack(stack);
    }

    /** Puts the kit where this player likes it. defaults: slot -> item. */
    static void place(ServerPlayerEntity p, Session s, Map<Integer, ItemStack> defaults) {
        NbtCompound saved = readData("layouts", p.getUuid()).getCompoundOrEmpty(s.mode.id);
        var inv = p.getInventory();
        List<Map.Entry<Integer, ItemStack>> left = new ArrayList<>();
        for (var e : defaults.entrySet()) {
            int slot = saved.getInt(itemId(e.getValue()), -1);
            if (slot >= 0 && slot < inv.size() && inv.getStack(slot).isEmpty()) inv.setStack(slot, e.getValue());
            else left.add(e);
        }
        for (var e : left) {
            if (inv.getStack(e.getKey()).isEmpty()) inv.setStack(e.getKey(), e.getValue());
            else inv.insertStack(e.getValue());
        }
    }

    static int redoLayout(ServerPlayerEntity p) {
        Session s = SESSIONS.get(p.getUuid());
        if (s == null) {
            p.sendMessage(Text.literal("Start a mode first.").formatted(Formatting.RED), false);
            return 0;
        }
        s.layout = LAYOUT_TICKS;
        s.resetIn = 0;
        return 1;
    }

    /** lower = better for timed modes, higher = better for the rest */
    static void record(ServerPlayerEntity p, Session s, int value) {
        Catalog.Entry entry = Catalog.entry(s.mode.id);
        String key = s.mode.id
            + (entry.variants().length > 0 && !s.variant.equals(entry.variants()[0]) ? "_" + s.variant : "")
            + (!Catalog.levels(s.mode.id) ? "" : s.diff == 2 ? "_hard" : s.diff == 1 ? "_normal" : "");
        NbtCompound all = readData("records", p.getUuid());
        int old = all.getInt(key, -1);
        if (old >= 0 && (s.mode.timed() ? value >= old : value <= old)) return;
        all.putInt(key, value);
        writeData("records", p.getUuid(), all);
        if (old >= 0) {
            p.sendMessage(Text.literal("New record! " + describe(s.mode, value)).formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
            sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f);
        }
    }

    static String describe(Mode m, int v) {
        if (m.boom()) return String.format("%.2fs", v / 20.0);
        if (m == Mode.LUNGERACE || m == Mode.BOW) return String.format("%.1fs", v / 20.0);
        if (m == Mode.SWORD) return v + " hit combo";
        if (m == Mode.RUSH) return v + " hits";
        if (m == Mode.DEFUSE) return v + " carts defused";
        if (m.duel()) return v + " round win streak";
        return "streak of " + v;
    }

    static int stats(ServerPlayerEntity p) {
        NbtCompound all = readData("records", p.getUuid());
        p.sendMessage(Text.literal("Your practice records").formatted(Formatting.GOLD, Formatting.BOLD), false);
        boolean any = false;
        for (String key : all.getKeys()) {
            int v = all.getInt(key, -1);
            for (Mode m : Mode.values()) {
                if (v < 0 || !(key.equals(m.id) || key.startsWith(m.id + "_"))) continue;
                any = true;
                p.sendMessage(Text.literal(key.replace("_", " ") + ": " + describe(m, v)).formatted(Formatting.AQUA), false);
            }
        }
        if (!any) p.sendMessage(Text.literal("Nothing yet.").formatted(Formatting.GRAY), false);
        return 1;
    }

    // ------------------------------------------------------------------ saving the player
    static Path saveDir() { return FabricLoader.getInstance().getConfigDir().resolve("scriptedsmp-practice"); }
    static Path saveFile(UUID id) { return saveDir().resolve(id + ".dat"); }

    static boolean save(ServerPlayerEntity p) {
        try {
            p.closeHandledScreen();
            RegistryOps<net.minecraft.nbt.NbtElement> ops = p.getEntityWorld().getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound root = new NbtCompound();
            NbtList items = new NbtList();
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack stack = p.getInventory().getStack(i);
                if (stack.isEmpty()) continue;
                NbtCompound entry = new NbtCompound();
                entry.putInt("slot", i);
                entry.put("item", ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
                items.add(entry);
            }
            root.put("items", items);
            root.putString("dim", p.getEntityWorld().getRegistryKey().getValue().toString());
            root.putDouble("x", p.getX());
            root.putDouble("y", p.getY());
            root.putDouble("z", p.getZ());
            root.putFloat("yaw", p.getYaw());
            root.putFloat("pitch", p.getPitch());
            root.putString("gamemode", p.interactionManager.getGameMode().name());
            root.putFloat("health", p.getHealth());
            root.putInt("food", p.getHungerManager().getFoodLevel());
            root.putInt("level", p.experienceLevel);
            root.putFloat("progress", p.experienceProgress);
            root.putInt("total", p.totalExperience);
            NbtList effects = new NbtList();
            for (StatusEffectInstance e : p.getStatusEffects()) {
                effects.add(StatusEffectInstance.CODEC.encodeStart(ops, e).getOrThrow());
            }
            root.put("effects", effects);
            Files.createDirectories(saveDir());
            NbtIo.writeCompressed(root, saveFile(p.getUuid()));
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    static void recordArena(UUID id, Session s) {
        try {
            NbtCompound root = NbtIo.readCompressed(saveFile(id), NbtSizeTracker.ofUnlimitedBytes());
            root.putInt("arenaX", s.center.getX());
            root.putInt("arenaZ", s.center.getZ());
            root.putInt("arenaR", radius(s.mode));
            NbtIo.writeCompressed(root, saveFile(id));
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** After a crash the arena is still in the world: remove it, unless someone is using that spot now. */
    static void clearLeftover(MinecraftServer server, UUID id) {
        try {
            NbtCompound root = NbtIo.readCompressed(saveFile(id), NbtSizeTracker.ofUnlimitedBytes());
            int r = root.getInt("arenaR", 0);
            if (r == 0) return;
            BlockPos center = new BlockPos(root.getInt("arenaX", 0), FLOOR, root.getInt("arenaZ", 0));
            for (Session s : SESSIONS.values()) if (s.center.equals(center)) return;
            ServerWorld w = server.getOverworld();
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int dx = -r - 4; dx <= r + 4; dx++) {
                for (int dz = -r - 4; dz <= r + 4; dz++) {
                    for (int y = LAVA - 3; y <= FLOOR + 40; y++) {
                        pos.set(center.getX() + dx, y, center.getZ() + dz);
                        if (!w.getBlockState(pos).isAir()) set(w, pos, Blocks.AIR.getDefaultState());
                    }
                }
            }
            for (int x = (center.getX() - 16) >> 4; x <= (center.getX() + 16) >> 4; x++) {
                for (int z = (center.getZ() - 16) >> 4; z <= (center.getZ() + 16) >> 4; z++) w.setChunkForced(x, z, false);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    /** Gives everything back and, if that worked, deletes the save. */
    static void restore(ServerPlayerEntity p) {
        if (giveBack(p)) {
            try { Files.deleteIfExists(saveFile(p.getUuid())); } catch (Exception e) { e.printStackTrace(); }
        }
    }

    static boolean giveBack(ServerPlayerEntity p) {
        Twists.clear(p);
        Path file = saveFile(p.getUuid());
        if (!Files.exists(file)) return false;
        try {
            MinecraftServer server = p.getEntityWorld().getServer();
            RegistryOps<net.minecraft.nbt.NbtElement> ops = p.getEntityWorld().getRegistryManager().getOps(NbtOps.INSTANCE);
            NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());

            p.closeHandledScreen();
            p.playerScreenHandler.getCraftingInput().clear();
            p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
            p.getInventory().clear();
            for (net.minecraft.nbt.NbtElement el : root.getListOrEmpty("items")) {
                NbtCompound entry = (NbtCompound) el;
                int slot = entry.getInt("slot", 0);
                ItemStack.CODEC.parse(ops, entry.get("item")).resultOrPartial(System.err::println)
                    .ifPresent(stack -> p.getInventory().setStack(slot, stack));
            }
            p.clearStatusEffects();
            for (net.minecraft.nbt.NbtElement el : root.getListOrEmpty("effects")) {
                StatusEffectInstance.CODEC.parse(ops, el).resultOrPartial(System.err::println).ifPresent(p::addStatusEffect);
            }
            p.extinguish();
            p.fallDistance = 0;
            p.setVelocity(Vec3d.ZERO);
            ServerWorld w = server.getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(root.getString("dim", "minecraft:overworld"))));
            if (w == null) w = server.getOverworld();
            p.teleport(w, root.getDouble("x", 0), root.getDouble("y", 100), root.getDouble("z", 0), Set.of(),
                root.getFloat("yaw", 0), root.getFloat("pitch", 0), true);
            p.changeGameMode(GameMode.valueOf(root.getString("gamemode", "SURVIVAL")));
            p.setHealth(root.getFloat("health", 20));
            p.getHungerManager().setFoodLevel(root.getInt("food", 20));
            p.setExperienceLevel(root.getInt("level", 0));
            p.experienceProgress = root.getFloat("progress", 0);
            p.totalExperience = root.getInt("total", 0);
            p.playerScreenHandler.sendContentUpdates();
            return true;
        } catch (Exception e) {
            e.printStackTrace(); // the file is kept, so nothing is lost
            p.sendMessage(Text.literal("Couldn't restore your inventory. It is still saved in config/scriptedsmp-practice.").formatted(Formatting.RED), false);
            return false;
        }
    }

    // ------------------------------------------------------------------ arena
    static int radius(Mode m) { return m.lunge() ? 76 : 56; } // lava lake

    /** A slot far away from spawn where no mountain reaches into the arena. */
    static BlockPos findSpot(ServerWorld w, int slot) {
        var generator = w.getChunkManager().getChunkGenerator();
        var noise = w.getChunkManager().getNoiseConfig();
        for (int row = 0; row < 8; row++) {
            int x = BASE + slot * SPACING;
            int z = BASE + row * SPACING;
            boolean clear = true;
            // asks the terrain noise for the height, without generating hundreds of chunks
            for (int dx = -64; dx <= 64 && clear; dx += 32) {
                for (int dz = -64; dz <= 64 && clear; dz += 32) {
                    clear = generator.getHeight(x + dx, z + dz, Heightmap.Type.WORLD_SURFACE_WG, w, noise) < LAVA - 5;
                }
            }
            if (clear) return new BlockPos(x, FLOOR, z);
        }
        return new BlockPos(BASE + slot * SPACING, FLOOR, BASE);
    }

    static void set(ServerWorld w, BlockPos pos, BlockState state) {
        Arenas.set(w, pos, state);
    }

    static void buildArena(ServerWorld w, Session s) {
        int cx = s.center.getX(), cz = s.center.getZ();
        int r = s.mode == Mode.LUNGERACE ? 64 : s.mode.lunge() ? 16 : s.arena + 4;
        for (int x = (cx - r) >> 4; x <= (cx + r) >> 4; x++) {
            for (int z = (cz - r) >> 4; z <= (cz + r) >> 4; z++) {
                w.setChunkForced(x, z, true);
                s.forced.add(new long[]{x, z});
            }
        }
        Arenas.build(w, s);
    }

    /** Removes rails, fire, webs and anything else that appeared above the floor. */
    static void sweep(ServerWorld w, Session s) {
        for (BlockPos pos : s.floor) {
            for (int dy = 1; dy <= (s.mode.duel() ? 10 : s.mode == Mode.MLG ? 6 : 4); dy++) {
                BlockPos up = pos.up(dy);
                if (!s.built.containsKey(up) && !w.getBlockState(up).isAir()) set(w, up, Blocks.AIR.getDefaultState());
            }
        }
        for (Entity e : w.getEntitiesByClass(Entity.class, box(s), e -> !(e instanceof PlayerEntity) && e != s.bot)) {
            e.discard();
        }
    }

    static void relight(ServerWorld w, ServerPlayerEntity p, Session s) {
        int r = radius(s.mode) + 4;
        for (int x = (s.center.getX() - r) >> 4; x <= (s.center.getX() + r) >> 4; x++) {
            for (int z = (s.center.getZ() - r) >> 4; z <= (s.center.getZ() + r) >> 4; z++) {
                p.networkHandler.sendPacket(new LightUpdateS2CPacket(new ChunkPos(x, z), w.getLightingProvider(), null, null));
            }
        }
    }

    static Box box(Session s) {
        int r = radius(s.mode) + 8;
        return new Box(s.center.getX() - r, LAVA - 4, s.center.getZ() - r,
            s.center.getX() + r, FLOOR + 80, s.center.getZ() + r);
    }

    /** Anything left around the platform (spilled water, stray fire, blocks placed off the floor). */
    static void wipe(ServerWorld w, Session s) {
        int cx = s.center.getX(), cz = s.center.getZ();
        int r = Math.max(28, s.arena + 3);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = cx + dx, z = cz + dz;
                Work.add(() -> {
                    BlockPos.Mutable pos = new BlockPos.Mutable();
                    for (int y = LAVA + 1; y <= FLOOR + 82; y++) {
                        pos.set(x, y, z);
                        if (!w.getBlockState(pos).isAir()) set(w, pos, Blocks.AIR.getDefaultState());
                    }
                });
            }
        }
    }

    /** keepShell: the next arena stands on the same spot and reuses the lava and wall. */
    static void clearArena(MinecraftServer server, Session s, boolean keepShell) {
        ServerWorld w = server.getOverworld();
        try {
            sweep(w, s);
            Arenas.remove(w, s);
            if (!keepShell) {
                DIRTY.add(s.center);
                Arenas.removeShell(w, s);
                wipe(w, s);
            }
        } catch (Throwable t) {
            t.printStackTrace();
        }
        if (VexFight.uses(s)) VexFight.remove(server, s);
        else if (s.bot != null) s.bot.discard();
        for (long[] c : s.forced) w.setChunkForced((int) c[0], (int) c[1], false);
        if (s.was != null) server.setDifficulty(s.was, true);
    }

    /**
     * Moves the bot one lunge further on. The direction changes by at most 35 degrees each time,
     * so you never have to spin around, and it curves back before reaching the edge of the lava.
     */
    static void hop(ServerWorld w, Session s, boolean first) {
        ServerPlayerEntity p = w.getServer().getPlayerManager().getPlayer(s.player);
        double facing = p == null ? 0 : Math.toRadians(p.getYaw()) + Math.PI / 2;
        facing += Math.toRadians(RNG.nextDouble() * 60 - 30);
        double dist = 6 + s.diff + RNG.nextDouble() * 2;
        double x = s.anchor.x + Math.cos(facing) * dist, z = s.anchor.z + Math.sin(facing) * dist;
        double cx = s.center.getX() + 0.5, cz = s.center.getZ() + 0.5;
        if (Math.hypot(x - cx, z - cz) > 12) { // too near the edge: head back across
            double home = Math.atan2(cz - s.anchor.z, cx - s.anchor.x);
            x = s.anchor.x + Math.cos(home) * dist;
            z = s.anchor.z + Math.sin(home) * dist;
        }
        s.anchor = new Vec3d(x, FLOOR + 2 + RNG.nextInt(2), z); // it just hangs there
        placeBot(s);
    }

    // ------------------------------------------------------------------ bot
    static void spawnBot(ServerWorld w, Session s) {
        if (!s.mode.hasBot() || VexFight.uses(s)) return;
        MannequinEntity bot = EntityType.MANNEQUIN.create(w, SpawnReason.COMMAND);
        if (bot == null) throw new IllegalStateException("couldn't create the bot");
        NbtCompound nbt = new NbtCompound();
        nbt.putBoolean("hide_description", true);
        bot.readData(NbtReadView.create(ErrorReporter.EMPTY, w.getRegistryManager(), nbt));
        bot.setCustomName(Text.literal("Practice bot"));
        bot.setCustomNameVisible(true);
        bot.addCommandTag(TAG);
        bot.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(1024);
        bot.setHealth(1024);

        if (s.mode.duel()) {
            dressBot(w, s, bot);
        } else {
            boolean diamond = s.variant.equals("diamond");
            String tier = diamond ? "diamond_" : "netherite_";
            bot.equipStack(EquipmentSlot.HEAD, gear(w, tier + "helmet", 1, "protection", 4));
            bot.equipStack(EquipmentSlot.CHEST, gear(w, tier + "chestplate", 1, "protection", 4));
            bot.equipStack(EquipmentSlot.LEGS, gear(w, tier + "leggings", 1, "protection", 4));
            bot.equipStack(EquipmentSlot.FEET, gear(w, tier + "boots", 1, "protection", 4));
            if (shields(s)) bot.equipStack(EquipmentSlot.OFFHAND, redShield());
        }
        if (s.mode == Mode.ANCHOR || s.mode == Mode.CRYSTAL || s.mode == Mode.CRYSTALPVP) {
            ItemStack totems = new ItemStack(Items.TOTEM_OF_UNDYING);
            totems.set(DataComponentTypes.MAX_STACK_SIZE, 99);
            totems.setCount(99);
            bot.equipStack(EquipmentSlot.OFFHAND, totems);
        }
        s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        bot.refreshPositionAndAngles(s.anchor.x, s.anchor.y, s.anchor.z, 180, 0);
        s.bot = bot;
        w.spawnEntity(bot);
    }

    static ItemStack redShield() {
        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.set(DataComponentTypes.BASE_COLOR, net.minecraft.util.DyeColor.RED); // easy to see when it's up
        return shield;
    }

    /** the bot wears exactly what your kit has */
    static void dressBot(ServerWorld w, Session s, LivingEntity bot) {
        EquipmentSlot[] armour = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 0; i < 4; i++) bot.equipStack(armour[i], s.kit.getOrDefault(36 + i, ItemStack.EMPTY).copy());
        ItemStack weapon = weapon(s.kit, s.mode == Mode.AXE);
        bot.equipStack(EquipmentSlot.MAINHAND, weapon.copy());
        ItemStack off = s.kit.getOrDefault(40, ItemStack.EMPTY);
        bot.equipStack(EquipmentSlot.OFFHAND, has(s.kit, Items.SHIELD) ? redShield() : off.copy());
        if (s.mode == Mode.CRYSTALPVP) {
            ItemStack totems = new ItemStack(Items.TOTEM_OF_UNDYING);
            totems.set(DataComponentTypes.MAX_STACK_SIZE, 99);
            totems.setCount(99);
            bot.equipStack(EquipmentSlot.OFFHAND, totems);
        }
        Twists.apply(bot, s.twist);
    }

    static java.util.Collection<Session> allSessions() {
        List<Session> all = new ArrayList<>(SESSIONS.values());
        all.addAll(Duels.arenas());
        return all;
    }

    static boolean has(Map<Integer, ItemStack> kit, net.minecraft.item.Item item) {
        return kit.values().stream().anyMatch(stack -> stack.isOf(item));
    }

    /** what the training dummy holds */
    static ItemStack weapon(Map<Integer, ItemStack> kit, boolean axeMode) {
        for (ItemStack stack : kit.values()) if (stack.isIn(axeMode ? ItemTags.AXES : ItemTags.SWORDS)) return stack;
        return kit.getOrDefault(0, ItemStack.EMPTY);
    }

    static boolean shields(Session s) {
        return s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB || (s.hard && (s.mode == Mode.DIVEBOMB || s.mode == Mode.LUNGEMACE));
    }

    static void placeBot(Session s) {
        if (s.bot == null) return;
        if (s.bot instanceof ServerPlayerEntity b) {
            b.teleport((ServerWorld) b.getEntityWorld(), s.anchor.x, s.anchor.y, s.anchor.z, Set.of(), 180, 0, true);
        } else s.bot.refreshPositionAndAngles(s.anchor.x, s.anchor.y, s.anchor.z, s.bot.getYaw(), s.bot.getPitch());
        s.bot.setVelocity(Vec3d.ZERO);
    }

    static void raiseShield(Session s, boolean up) {
        s.shieldOn = up && s.bot != null;
        if (s.bot == null) return;
        if (up) s.bot.setCurrentHand(Hand.OFF_HAND);
        else s.bot.clearActiveItem();
    }

    /** Returns whether the hit should really land on the bot. It can never die. */
    static boolean botDamaged(Session s, DamageSource source, float amount) {
        if (VexFight.uses(s)) { // a real player: vanilla rules, but only while the round is on
            if (s.layout > 0 || s.resetIn > 0 || s.done) return false;
            if (source.getAttacker() instanceof ServerPlayerEntity p && p.getUuid().equals(s.player)) {
                if (s.mode == Mode.BOXING && s.age - s.lastBoom >= 10) {
                    s.lastBoom = s.age;
                    punch(p, (ServerWorld) p.getEntityWorld(), s, true);
                }
            }
            return true;
        }
        ServerWorld w = (ServerWorld) s.bot.getEntityWorld();
        ServerPlayerEntity p = w.getServer().getPlayerManager().getPlayer(s.player);
        if (p == null) return false;

        if (source.isIn(DamageTypeTags.IS_EXPLOSION)) {
            if (s.mode.boom() && s.resetIn == 0 && s.layout == 0) {
                if (s.mode != Mode.CART) w.sendEntityStatus(s.bot, (byte) 35); // pop
                exploded(p, s);
            }
            return false;
        }
        if (source.getAttacker() != p || s.layout > 0) return false;
        if (s.mode.duel()) return true; // the standing dummy
        if (s.mode == Mode.BOW) {
            if (source.getSource() != p && !s.done && s.resetIn == 0) {
                source.getSource().discard();
                arrowHit(p, w, s);
            }
            return false;
        }
        if (source.getSource() != p) return false; // only direct hits from here on
        ItemStack weapon = p.getMainHandStack();
        boolean axe = weapon.isIn(ItemTags.AXES);
        boolean mace = weapon.isOf(Items.MACE);
        boolean smash = mace && p.fallDistance > 1.5 && !p.isGliding();
        sparks(w, s, ParticleTypes.CRIT, 12);

        if (s.mode == Mode.LUNGEMACE && !s.running) {
            startLunge(p, w, s);
            return false;
        }
        if (s.done || s.resetIn > 0) return false;

        // stun slam: a hit from the floor throws you up, so the slam itself happens in the air
        if (s.mode == Mode.STUNSLAM && p.isOnGround() && p.fallDistance <= 1.5) {
            s.launchIn = 1;
            sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f);
            bar(p, "Up you go - axe, then mace", Formatting.AQUA);
            return false;
        }

        if (s.shieldOn) {
            if (axe) {
                raiseShield(s, false);
                s.shieldDownFor = shieldDownTicks(s);
                if (s.mode == Mode.STUNWEB) { // it flies back; web the spot where it lands
                    s.bot.takeKnockback(1.0 + RNG.nextDouble() * 0.6, p.getX() - s.bot.getX(), p.getZ() - s.bot.getZ());
                }
                sound(p, SoundEvents.ITEM_SHIELD_BREAK.value(), 1.0f);
                bar(p, s.mode == Mode.STUNWEB ? "Shield down - web it!" : "Shield down - mace it!", Formatting.YELLOW);
            } else {
                sound(p, SoundEvents.ITEM_SHIELD_BLOCK.value(), 1.0f);
                if (s.mode == Mode.STUNSLAM && mace) miss(p, s, "Blocked! Axe the shield first");
            }
            return false;
        }

        if ((s.mode == Mode.DIVEBOMB || s.mode == Mode.LUNGEMACE) && !smash) {
            bar(p, !mace ? "Use the mace" : p.isGliding() ? "Hit while gliding - swap to the chestplate first"
                : "No smash - you need to be falling", Formatting.RED);
            return true;
        }

        switch (s.mode) {
            case SWORD -> {
                // hits closer together than the bot's hurt time don't count, so spam clicking gains nothing
                // (the attack cooldown is already reset by the time we get here, so it can't be used)
                if (s.groundTicks > 0 && s.age - s.groundTicks < 10) return true;
                // a spammed swing is weak: it breaks the combo instead of counting
                if (amount < 9) {
                    s.streak = 0;
                    bar(p, "Too early - wait for your attack to recharge", Formatting.RED);
                    return true;
                }
                s.streak = s.age - s.groundTicks <= 30 ? s.streak + 1 : 1; // groundTicks = last good hit
                s.groundTicks = s.age;
                if (s.streak > s.best) s.best = s.streak;
                if (s.streak >= 3) record(p, s, s.streak);
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, Math.min(2.0f, 0.6f + s.streak * 0.1f));
                bar(p, "Combo " + s.streak + "   Best " + s.best, Formatting.GOLD);
            }
            case STUNSLAM, DIVEBOMB -> {
                if (smash) {
                    score(p, s);
                    if (s.mode == Mode.STUNSLAM && !s.done) s.launchIn = 2;
                } else if (s.mode == Mode.STUNSLAM) {
                    bar(p, "No smash - fall onto it with the mace", Formatting.RED);
                }
            }
            case LUNGEMACE -> {
                score(p, s);
                if (!s.done) {
                    s.resetIn = 0; // keep going from the air, no reset between hits
                    hop(w, s, false);
                    if (s.hard) raiseShield(s, true);
                }
            }
            case LUNGERACE -> {
                s.hits++;
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f + s.hits * 0.1f);
                int goal = Integer.parseInt(s.variant);
                if (s.hits >= goal) {
                    int time = (int) (s.age - s.raceStart);
                    record(p, s, time);
                    finish(p, s, goal + " hits in " + describe(s.mode, time));
                } else {
                    bar(p, "Hit " + s.hits + "/" + goal, Formatting.GREEN);
                    hop(w, s, false);
                }
            }
            case RUSH -> {
                // only charged swings count, same as the combo drill
                if (amount < 9 || s.groundTicks > 0 && s.age - s.groundTicks < 10) return true;
                s.groundTicks = s.age;
                s.running = true;
                s.hits++;
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
            }
            default -> { }
        }
        return true;
    }

    static int shieldDownTicks(Session s) {
        if (s.mode == Mode.STUNSLAM && s.variant.equals("firework")) return 70 - s.diff * 15;
        if (s.mode == Mode.STUNWEB) return 44 - s.diff * 8;
        if (s.mode == Mode.STUNSLAM) return 30 - s.diff * 9; // easy 1.5s, hard 0.6s
        return 20;
    }

    static void arrowHit(ServerPlayerEntity p, ServerWorld w, Session s) {
        if (s.hits == 0) s.raceStart = s.age;
        s.hits++;
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f + s.hits * 0.1f);
        sparks(w, s, ParticleTypes.HAPPY_VILLAGER, 20);
        if (s.hits >= TRIES && !setting(p.getUuid(), "free")) {
            int time = (int) (s.age - s.raceStart);
            record(p, s, time);
            finish(p, s, "10 arrows in " + describe(s.mode, time));
            return;
        }
        bar(p, "Hit " + s.hits + (setting(p.getUuid(), "free") ? "" : "/" + TRIES), Formatting.GREEN);
        double a = RNG.nextDouble() * Math.PI * 2, d = 3 + RNG.nextDouble() * 9;
        s.anchor = new Vec3d(s.center.getX() + 0.5 + Math.cos(a) * d, FLOOR + 1, s.center.getZ() + 0.5 + Math.sin(a) * d);
        placeBot(s);
    }

    static void sparks(ServerWorld w, Session s, ParticleEffect type, int count) {
        w.spawnParticles(type, s.bot.getX(), s.bot.getY() + 1.1, s.bot.getZ(), count, 0.35, 0.6, 0.35, 0.1);
    }

    static void startLunge(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.running = true;
        s.groundTicks = 0;
        s.raceStart = s.age;
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f);
        // the platforms head off the way you are looking
        s.heading = Math.toRadians(p.getYaw()) + Math.PI / 2;
        hop(w, s, true);
        if (s.hard && s.mode == Mode.LUNGEMACE) raiseShield(s, true);
        if (s.mode == Mode.LUNGEMACE) launch(p, 0, LAUNCH, 0);
    }

    static void launch(ServerPlayerEntity p, double x, double y, double z) {
        p.setVelocity(x, y, z);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }

    // ------------------------------------------------------------------ rounds
    static void score(ServerPlayerEntity p, Session s) {
        s.streak++;
        s.hits++;
        s.tries++;
        s.best = Math.max(s.best, s.streak);
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        sparks((ServerWorld) s.bot.getEntityWorld(), s, ParticleTypes.TOTEM_OF_UNDYING, 30);
        bar(p, "Streak " + s.streak + "   Try " + s.tries + "/" + tries(s), Formatting.GREEN);
        record(p, s, s.streak);
        if (s.tries >= tries(s) && !setting(p.getUuid(), "free")) finish(p, s, s.hits + "/" + tries(s) + " done, best streak " + s.best);
        else s.resetIn = s.mode == Mode.STUNSLAM ? 2 : 30; // stun slam shields again at once
    }

    static int tries(Session s) { return s.mode == Mode.MLG && s.variant.equals("random") ? 5 : TRIES; }

    static void miss(ServerPlayerEntity p, Session s, String why) {
        s.streak = 0;
        s.tries++;
        boolean free = setting(p.getUuid(), "free");
        bar(p, why + (free ? "   Try " + s.tries : "   Try " + s.tries + "/" + tries(s)), Formatting.RED);
        if (!free && s.tries >= tries(s)) finish(p, s, s.hits + "/" + tries(s) + " done, best streak " + s.best);
        else s.resetIn = s.mode == Mode.STUNSLAM ? 2 : 20;
    }

    static void finish(ServerPlayerEntity p, Session s, String result) {
        s.done = true;
        s.resetIn = 0;
        s.again = 60;
        raiseShield(s, false);
        p.sendMessage(Text.literal("Done! " + result + ". Going again in 3s (F resets now).").formatted(Formatting.GOLD), false);
    }

    static void restart(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.done = false;
        s.again = 0;
        s.tries = s.hits = s.streak = s.best = 0;
        resetRound(p, w, s);
    }

    /** true = the key was used for practice, so don't swap hands */
    public static boolean resetKey(ServerPlayerEntity p) {
        Session s = SESSIONS.get(p.getUuid());
        if (s == null || !setting(p.getUuid(), "fkey")) return false;
        ServerWorld w = p.getEntityWorld().getServer().getOverworld();
        s.layout = 0;
        s.wins = s.losses = s.combo = 0;
        s.age = 0; // moves you back in front of the bot
        restart(p, w, s);
        s.age = 1;
        p.setHealth(p.getMaxHealth());
        menu(p); // change mode or difficulty, or just close it and go
        return true;
    }

    /** Arenas are never damaged by explosions. */
    public static boolean protects(ServerWorld w, Vec3d at) {
        if (Duels.digs(at)) return false;
        if (w != w.getServer().getOverworld()) return false;
        for (Session s : SESSIONS.values()) if (near(s.center, at)) return Arenas.field(s.map) == null;
        return Duels.protects(at);
    }

    static boolean near(BlockPos center, Vec3d at) {
        return Math.abs(at.x - center.getX()) < 80 && Math.abs(at.z - center.getZ()) < 80 && at.y > FLOOR - 40;
    }

    // ------------------------------------------------------------------ settings
    static final String[] SETTINGS = {"nofall", "god", "fkey", "maps", "layout", "botcrit", "botweb", "botbuild", "botpearl", "botheal", "free", "botkit"};

    static boolean setting(UUID id, String key) {
        return SETTING_CACHE.computeIfAbsent(id, k -> readData("settings", k)).getBoolean(key, !key.equals("god") && !key.equals("free"));
    }

    static void set(UUID id, String key, boolean value) {
        setting(id, key);
        NbtCompound all = SETTING_CACHE.get(id);
        all.putBoolean(key, value);
        writeData("settings", id, all);
    }

    static final Map<UUID, NbtCompound> SETTING_CACHE = new ConcurrentHashMap<>();

    static String openData(ServerPlayerEntity p) {
        StringBuilder out = new StringBuilder("practice|");
        for (String key : SETTINGS) out.append(setting(p.getUuid(), key) ? '1' : '0');
        out.append('|');
        for (ServerPlayerEntity other : p.getEntityWorld().getServer().getPlayerManager().getPlayerList()) {
            if (other != p) out.append(other.getGameProfile().name()).append(',');
        }
        return out.toString();
    }

    /** Puts the player, bot and arena back to the start of a round. */
    static void resetRound(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.resetIn = 0;
        s.shieldDownFor = 0;
        s.startTick = -1;
        s.running = false;
        s.groundTicks = 0;
        s.launchIn = 0;
        s.waterless = 0;
        s.flew = false;
        s.splat = false;
        s.landed = false;
        s.settled = 0;
        s.cartWait = 0;
        s.dressed = false; // vexbot: copy your kit again
        s.again = 0;
        s.clock = s.mode.limit();
        s.popAt = s.popped = 0;
        s.mark = null;
        if (s.threat != null) s.threat.discard();
        s.threat = null;
        if (s.mode == Mode.BOXING) s.hits = s.tries = 0;
        if (s.clock > 0) s.hits = 0;
        for (BlockPos pos : s.placed) {
            if (!s.built.containsKey(pos)) set(w, pos, Blocks.AIR.getDefaultState());
        }
        s.placed.clear();
        boolean arranging = s.layout > 0;

        // stun slam and sword leave you where you are unless you fell
        boolean fell = p.getY() < FLOOR - 3;
        if (s.mode.boom() || s.mode.lunge() || s.mode.duel() || s.mode == Mode.STUNWEB || s.mode == Mode.MLG) sweep(w, s);

        double px = s.center.getX() + 0.5, py = FLOOR + 1, pz = s.center.getZ() - 5.5;
        float yaw = 0;
        if (s.mode == Mode.LUNGERACE) {
            s.progress = s.checkpoint = 0;
            Vec3d a = s.route.get(1), b = s.route.get(5);
            px = a.x;
            pz = a.z;
            yaw = (float) Math.toDegrees(Math.atan2(-(b.x - a.x), b.z - a.z));
        }
        Arenas.repair(w, s);
        s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
        if (s.mode == Mode.MLG) s.anchor = s.anchor.add(0, 0, 9); // out of the landing spot
        if (s.mode.duel()) s.anchor = s.anchor.add(0, 0, 4);
        if (s.map.equals("molefield")) { // you each start in your own little room
            pz = s.center.getZ() - Arenas.CAVE_SPAWN + 0.5;
            s.anchor = new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + Arenas.CAVE_SPAWN + 0.5);
        }
        if (s.variant.equals("custom")) s.kit = Kits.load(w, "custom", s.player);
        if (s.mode.duel() && s.npc() && s.bot != null) dressBot(w, s, s.bot);
        placeBot(s);
        raiseShield(s, shields(s) && !s.mode.lunge()); // lunge: not until you start
        if (s.mode == Mode.MLG) {
            if (s.variant.equals("random")) {
                // five rounds, each a different one
                if (s.tries == 0 || s.queue.isEmpty()) {
                    s.queue.clear();
                    for (String v : Catalog.entry("mlg").variants()) if (!v.equals("random")) s.queue.add(v);
                    java.util.Collections.shuffle(s.queue, RNG);
                }
                s.mlg = s.queue.remove(0);
            } else s.mlg = s.variant;
            mlgTower(w, s);
        }
        if (s.mode.duel()) {
            Twists.apply(p, s.twist);
            p.clearStatusEffects();
            p.setHealth(p.getMaxHealth());
            p.setAbsorptionAmount(0);
            p.extinguish();
        }

        boolean move = s.age == 0 || fell || arranging || s.mode.lunge() || s.mode.boom()
            || s.mode == Mode.DIVEBOMB || s.mode == Mode.MLG || s.mode.duel() || s.mode.limit() > 0;
        float pitch = 5;
        if (!arranging && s.mode == Mode.DIVEBOMB && s.variant.equals("sky")) {
            py = FLOOR + 36;
            pz = s.center.getZ() - 26.5;
            pitch = 45;
        }
        if (!arranging && s.mode == Mode.MLG) {
            py = FLOOR + 28 + RNG.nextInt(14);
            px += RNG.nextInt(9) - 4;
            pz = s.center.getZ() + 0.5 + RNG.nextInt(7) - 4;
            if (s.mlg.equals("ladder")) { // right next to the post you hang the ladder on
                px = s.center.getX() + 0.5;
                pz = s.center.getZ() - 0.5;
            }
            pitch = 70;
        }
        if (move) {
            p.setVelocity(Vec3d.ZERO);
            p.teleport(w, px, py, pz, Set.of(), yaw, pitch, true);
            p.fallDistance = 0;
            kit(p, w, s);
        }
        if (arranging) return;
        if (s.mode == Mode.DIVEBOMB) {
            if (s.variant.equals("sky")) launch(p, 0, -0.2, 0.45);
            s.running = true;
        }
        if (s.mode == Mode.MLG) {
            launch(p, 0, 0, 0);
            s.running = true;
            bar(p, "MLG: " + Catalog.entry("mlg").labels()[List.of(Catalog.entry("mlg").variants()).indexOf(s.mlg)], Formatting.AQUA);
        }
    }

    /** the post a ladder can be placed on */
    static void mlgTower(ServerWorld w, Session s) {
        BlockState state = s.mlg.equals("ladder") ? Blocks.STRIPPED_OAK_LOG.getDefaultState() : Blocks.AIR.getDefaultState();
        for (int y = 1; y <= 8; y++) set(w, s.center.up(y), y == 1 ? state : Blocks.AIR.getDefaultState());
    }

    // ------------------------------------------------------------------ kits
    static ItemStack gear(ServerWorld w, String item, int count, Object... enchants) {
        Item it = Registries.ITEM.get(Identifier.ofVanilla(item));
        ItemStack stack = new ItemStack(it, count);
        for (int i = 0; i + 1 < enchants.length; i += 2) {
            RegistryKey<Enchantment> key = RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.ofVanilla((String) enchants[i]));
            stack.addEnchantment(w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(key), (Integer) enchants[i + 1]);
        }
        return stack;
    }

    static void kit(ServerPlayerEntity p, ServerWorld w, Session s) {
        p.playerScreenHandler.getCraftingInput().clear();
        p.playerScreenHandler.setCursorStack(ItemStack.EMPTY);
        var inv = p.getInventory();
        inv.clear();
        String file = Kits.name(s.mode, s.variant);
        if (file != null) {
            if (file.equals("custom")) { // exactly as you built it
                Kits.load(w, file, s.kitOwner != null ? s.kitOwner : p.getUuid()).forEach((slot, stack) -> inv.setStack(slot, stack.copy()));
                p.playerScreenHandler.sendContentUpdates();
                return;
            }
            fileKit(p, w, s, file);
            return;
        }
        boolean diamond = s.mode == Mode.SWORDPVP || s.mode == Mode.UHC || (s.mode == Mode.SWORD || s.mode.duel()) && s.variant.equals("diamond");
        String tier = diamond ? "diamond_" : "netherite_";
        p.equipStack(EquipmentSlot.HEAD, gear(w, tier + "helmet", 1, "protection", 4, "unbreaking", 3, "mending", 1));
        p.equipStack(EquipmentSlot.LEGS, gear(w, tier + "leggings", 1, "protection", 4, "unbreaking", 3, "mending", 1));
        p.equipStack(EquipmentSlot.FEET, s.mode == Mode.MLG ? ItemStack.EMPTY
            : gear(w, tier + "boots", 1, "protection", 4, "feather_falling", 4, "unbreaking", 3, "mending", 1));
        ItemStack chest = gear(w, tier + "chestplate", 1, "protection", 4, "unbreaking", 3, "mending", 1);
        boolean wings = s.mode == Mode.DIVEBOMB || (s.mode == Mode.STUNSLAM && s.variant.equals("firework"));
        p.equipStack(EquipmentSlot.CHEST, wings && s.layout == 0
            ? gear(w, "elytra", 1, "unbreaking", 3, "mending", 1) : chest.copy());

        ItemStack sword = gear(w, tier + "sword", 1, "sharpness", 5, "sweeping_edge", 3, "unbreaking", 3, "mending", 1);
        ItemStack axe = gear(w, tier + "axe", 1, "sharpness", 5, "unbreaking", 3, "mending", 1);
        ItemStack mace = gear(w, "mace", 1, "density", 5, "wind_burst", 1, "unbreaking", 3, "mending", 1);
        ItemStack spear = gear(w, "netherite_spear", 1, "lunge", 3, "sharpness", 5, "unbreaking", 3, "mending", 1);
        ItemStack charges = gear(w, "wind_charge", 64);
        ItemStack rockets = gear(w, "firework_rocket", 64);
        ItemStack shield = gear(w, "shield", 1, "unbreaking", 3, "mending", 1);
        ItemStack totem = gear(w, "totem_of_undying", 1);
        ItemStack arrows = gear(w, "arrow", 64);
        ItemStack crossbow = gear(w, "crossbow", 1, "quick_charge", 3, "piercing", 4, "unbreaking", 3, "mending", 1);

        Map<Integer, ItemStack> k = new LinkedHashMap<>();
        switch (s.mode) {
            case STUNSLAM -> {
                k.put(0, axe); k.put(1, mace);
                if (s.variant.equals("firework")) { k.put(2, rockets); k.put(3, chest); }
                else k.put(2, charges);
            }
            case STUNWEB -> { k.put(0, axe); k.put(1, gear(w, "cobweb", 64)); }
            case DIVEBOMB -> {
                k.put(0, mace);
                k.put(1, chest);
                k.put(2, s.variant.equals("wind") ? charges : rockets);
                if (s.hard) k.put(3, axe);
            }
            case LUNGEMACE -> { k.put(0, spear); k.put(1, mace); k.put(2, charges); if (s.hard) k.put(3, axe); }
            case LUNGERACE -> k.put(0, spear);
            case SWORD, RUSH -> k.put(0, sword);
            case DEFUSE -> k.put(0, sword);
            case CART -> {
                k.put(0, gear(w, "rail", 64));
                k.put(1, gear(w, "tnt_minecart", 1));
                if (s.variant.equals("crossbow")) {
                    k.put(2, gear(w, "flint_and_steel", 1, "unbreaking", 3, "mending", 1));
                    k.put(3, crossbow);
                } else {
                    k.put(2, gear(w, "bow", 1, "flame", 1, "power", 5, "infinity", 1, "unbreaking", 3));
                }
                k.put(9, arrows);
                k.put(40, totem);
            }
            case CRYSTAL -> { k.put(0, sword); k.put(1, gear(w, "obsidian", 64)); k.put(2, gear(w, "end_crystal", 64)); k.put(40, totem); }
            case ANCHOR -> { k.put(0, sword); k.put(1, gear(w, "respawn_anchor", 64)); k.put(2, gear(w, "glowstone", 64)); k.put(40, totem); }
            case BOW -> {
                k.put(0, s.variant.equals("crossbow") ? crossbow : gear(w, "bow", 1, "power", 5, "infinity", 1, "unbreaking", 3));
                k.put(9, arrows);
            }
            case MLG -> {
                k.put(0, switch (s.mlg) {
                case "cobweb" -> gear(w, "cobweb", 1);
                case "ladder" -> gear(w, "ladder", 8);
                case "vines" -> gear(w, "twisting_vines", 8);
                case "slime" -> gear(w, "slime_block", 1);
                case "hay" -> gear(w, "hay_block", 1);
                case "snow" -> gear(w, "powder_snow_bucket", 1);
                case "boat" -> gear(w, "oak_boat", 1);
                case "wind" -> gear(w, "wind_charge", 8);
                case "pearl" -> gear(w, "ender_pearl", 4);
                case "scaffold" -> gear(w, "scaffolding", 16);
                case "bed" -> gear(w, "red_bed", 1);
                case "honey" -> gear(w, "honey_block", 1);
                case "minecart" -> gear(w, "rail", 1);
                case "elytra" -> gear(w, "elytra", 1);
                default -> gear(w, "water_bucket", 1);
                });
                if (s.mlg.equals("minecart")) k.put(1, gear(w, "minecart", 1));
                if (s.mlg.equals("elytra")) k.put(1, gear(w, "firework_rocket", 8));
            }
        }
        // the offhand isn't part of the saved hotbar order
        ItemStack off = k.remove(40);
        place(p, s, k);
        if (off != null) p.equipStack(EquipmentSlot.OFFHAND, off);
        p.playerScreenHandler.sendContentUpdates();
    }

    /** a kit from a file, rearranged the way this player last had it */
    static void fileKit(ServerPlayerEntity p, ServerWorld w, Session s, String file) {
        Map<Integer, ItemStack> kit = Kits.load(w, file, p.getUuid());
        NbtCompound order = readData("layouts", p.getUuid()).getCompoundOrEmpty("kit_" + file);
        var inv = p.getInventory();
        Set<Integer> used = new HashSet<>();
        for (int slot = 0; slot < inv.size(); slot++) {
            int from = order.getInt("" + slot, -1);
            if (from >= 0 && kit.containsKey(from) && used.add(from)) inv.setStack(slot, kit.get(from).copy());
        }
        kit.forEach((slot, stack) -> {
            if (used.contains(slot)) return;
            if (slot < inv.size() && inv.getStack(slot).isEmpty()) inv.setStack(slot, stack.copy());
            else inv.insertStack(stack.copy());
        });
        p.playerScreenHandler.sendContentUpdates();
    }

    static void saveKitOrder(ServerPlayerEntity p, Session s, String file) {
        Map<Integer, ItemStack> kit = Kits.load(p.getEntityWorld().getServer().getOverworld(), file, p.getUuid());
        NbtCompound order = new NbtCompound();
        Set<Integer> used = new HashSet<>();
        var inv = p.getInventory();
        for (int slot = 0; slot < inv.size(); slot++) {
            for (var e : kit.entrySet()) {
                if (used.contains(e.getKey()) || !ItemStack.areItemsAndComponentsEqual(e.getValue(), inv.getStack(slot))) continue;
                used.add(e.getKey());
                order.putInt("" + slot, e.getKey());
                break;
            }
        }
        NbtCompound all = readData("layouts", p.getUuid());
        all.put("kit_" + file, order);
        writeData("layouts", p.getUuid(), all);
    }

    static ItemStack potion(Item item, RegistryEntry<Potion> type) {
        return PotionContentsComponent.createStack(item, type);
    }

    /** Building blocks, carts and arrows never run out; gear never wears down. */
    static void refill(ServerPlayerEntity p, Session s) {
        var inv = p.getInventory();
        boolean haveCart = false;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.isDamageable() && stack.getDamage() > 0) stack.setDamage(0);
            if (stack.isOf(Items.TNT_MINECART)) haveCart = true;
            if (s.mode.duel() || s.mode.friendOnly() || s.mode == Mode.MLG) continue; // those are limited, like a real fight
            if (stack.isOf(Items.WIND_CHARGE) || stack.isOf(Items.RAIL) || stack.isOf(Items.COBWEB) || stack.isOf(Items.ARROW)
                || stack.isOf(Items.OBSIDIAN) || stack.isOf(Items.END_CRYSTAL) || stack.isOf(Items.RESPAWN_ANCHOR)
                || stack.isOf(Items.GLOWSTONE) || stack.isOf(Items.FIREWORK_ROCKET)) {
                if (stack.getCount() < 64) stack.setCount(64);
            }
        }
        // one cart at a time: the next one arrives a second after you use it
        if (s.mode == Mode.CART) {
            if (haveCart || !p.playerScreenHandler.getCursorStack().isEmpty()) s.cartWait = 0;
            else if (++s.cartWait >= 20) {
                s.cartWait = 0;
                if (inv.getStack(1).isEmpty()) inv.setStack(1, new ItemStack(Items.TNT_MINECART));
                else inv.insertStack(new ItemStack(Items.TNT_MINECART));
            }
        }
    }

    // ------------------------------------------------------------------ tick
    static void tick(MinecraftServer server) {
        ChestMenu.runClicks();
        Work.tick();
        if (Work.idle()) DIRTY.clear();
        STRAYS.forEach(Entity::discard);
        STRAYS.clear();
        for (Session s : new ArrayList<>(SESSIONS.values())) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.player);
            if (p == null) continue;
            try {
                tickOne(server, p, s);
            } catch (Throwable t) {
                t.printStackTrace();
                end(p);
                p.sendMessage(Text.literal("Practice stopped because of an error. Your stuff is back.").formatted(Formatting.RED), false);
            }
        }
    }

    static void tickOne(MinecraftServer server, ServerPlayerEntity p, Session s) {
        ServerWorld w = server.getOverworld();
        double dx = p.getX() - s.center.getX(), dz = p.getZ() - s.center.getZ();
        if (p.getEntityWorld() != w || dx * dx + dz * dz > 200 * 200) { end(p); return; }
        if (s.mode.duel() && s.layout == 0) Twists.tick(w, s.twist, s.age, s.arena, s.center, p, s.bot); // teleported away
        s.age++;
        s.lived++;
        // the map is placed over a few ticks; send the light once it is all there
        if (!s.lit && s.lived > 5 && Work.idle()) { s.lit = true; s.litAt = s.lived + 5; }
        if (s.litAt > 0 && (s.lived == s.litAt || s.lived == s.litAt + 40)) relight(w, p, s);

        if (p.age % 10 == 0 && !s.mode.duel()) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 4, false, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 60, 0, false, false, false));
        }
        if (!s.mode.duel() || s.mode == Mode.SUMO || s.mode == Mode.BOXING || setting(p.getUuid(), "god")) {
            p.setHealth(p.getMaxHealth());
            p.extinguish();
        }
        if ((s.mode == Mode.SUMO || s.mode == Mode.BOXING) && p.age % 10 == 0) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 60, 4, false, false, false));
        }
        fuses(w, box(s));
        if (s.map.equals("molefield") && p.age % 40 == 0) p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        if (s.mode == Mode.UHC) { // no natural regeneration, apples and heads only
            p.getHungerManager().setFoodLevel(17);
            p.getHungerManager().setSaturationLevel(0);
        } else p.getHungerManager().setFoodLevel(20);
        refill(p, s);
        if (s.lived % 5 == 0) for (ItemEntity item : w.getEntitiesByClass(ItemEntity.class, box(s), e -> !s.mode.duel() || e.getItemAge() > 200)) item.discard();

        if (s.mode.hasBot() && !VexFight.uses(s)) {
            if (s.bot == null || s.bot.isRemoved()) spawnBot(w, s);
            s.bot.setHealth(s.bot.getMaxHealth());
            if (!s.mode.duel() || s.npc()) s.bot.extinguish(); // in a duel, fire and lava count
        }

        // lunge race: off the track means back to where you last stood
        if (s.mode == Mode.LUNGERACE && s.layout == 0 && p.getY() < FLOOR - 6) {
            Vec3d back = s.route.get(Math.max(1, s.checkpoint - 1)), ahead = s.route.get(Math.min(s.route.size() - 1, s.checkpoint + 4));
            float yaw = (float) Math.toDegrees(Math.atan2(-(ahead.x - back.x), ahead.z - back.z));
            p.teleport(w, back.x, FLOOR + 1, back.z, Set.of(), yaw, 5, true);
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            s.progress = s.checkpoint;
            return;
        }

        // fell into the lava (or far out of the arena): back to the platform
        if (p.getY() < (s.mode == Mode.SUMO ? FLOOR - 4 : s.map.equals("classic") ? LAVA + 1.5 : FLOOR - 14) || dx * dx + dz * dz > (Math.max(radius(s.mode), s.arena * 1.5) + 6) * (Math.max(radius(s.mode), s.arena * 1.5) + 6)) {
            if (s.layout > 0) { s.age = 0; resetRound(p, w, s); s.age = 1; return; }
            // lunge platforms move, so go back to one that still exists
            BlockPos home = s.mode.lunge() && !s.pads.isEmpty() ? s.pads.get(0) : s.center;
            p.teleport(w, home.getX() + 0.5, FLOOR + 1, home.getZ() - 2.5, Set.of(), p.getYaw(), 5, true);
            p.setVelocity(Vec3d.ZERO);
            p.fallDistance = 0;
            if (!s.done && s.resetIn == 0 && (s.mode == Mode.DIVEBOMB || s.mode == Mode.MLG || s.mode == Mode.LUNGEMACE && s.running)) miss(p, s, "Fell");
            else if (s.mode.duel()) lose(p, s);
            else { s.streak = 0; if (!s.done) resetRound(p, w, s); }
            return;
        }

        if (s.layout > 0) {
            s.layout--;
            boolean skip = p.isSneaking() && s.layout < LAYOUT_TICKS - 20;
            if (skip || s.layout == 0) {
                s.layout = 0;
                collectLoose(p);
                String file = Kits.name(s.mode, s.variant);
                if (file != null && !file.equals("custom")) saveKitOrder(p, s, file);
                else saveLayout(p, s);
                p.closeHandledScreen();
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.5f);
                bar(p, "Layout saved - go!", Formatting.GREEN);
                s.age = 0;
                resetRound(p, w, s);
                s.age = 1;
            } else if (s.layout % 20 == 0) {
                bar(p, "Arrange your items: " + s.layout / 20 + "s  (sneak to skip)", Formatting.YELLOW);
                sound(p, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.0f);
            }
        } else if (s.resetIn > 0) {
            if (--s.resetIn == 0) {
                if (Kits.name(s.mode, s.variant) == null) saveLayout(p, s);
                resetRound(p, w, s);
            }
        } else if (!s.done) {
            play(p, w, s);
        } else if (s.again > 0 && --s.again == 0) {
            restart(p, w, s);
        }
        if (s.launchIn > 0 && --s.launchIn == 0) {
            launch(p, 0, LAUNCH, 0);
            p.fallDistance = 0;
            sound(p, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), 1.0f);
        }
        moveBot(w, s);
    }

    /** creeper pvp rules: every creeper is lit the moment it appears and blows up almost at once */
    static void fuses(ServerWorld w, Box area) {
        for (var creeper : w.getEntitiesByClass(net.minecraft.entity.mob.CreeperEntity.class, area, c -> !c.isIgnited())) {
            ((com.scriptedsmp.mixin.CreeperFuseAccessor) creeper).scriptedsmp$setFuseTime(16);
            creeper.ignite();
        }
    }

    /** a twist picked in the middle of a session starts straight away */
    static void twistNow(ServerPlayerEntity p, String twist) {
        Session s = SESSIONS.get(p.getUuid());
        if (s == null || !s.mode.duel()) return;
        s.twist = twist;
        Twists.apply(p, twist);
        p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
        if (s.bot != null) Twists.apply(s.bot, twist);
    }

    static void play(ServerPlayerEntity p, ServerWorld w, Session s) {
        // broken shield comes back after a second
        if (s.shieldDownFor > 0) {
            if (s.mode == Mode.STUNWEB) {
                BlockPos at = s.bot.getBlockPos();
                for (BlockPos pos : new BlockPos[]{at, at.up()}) {
                    if (w.getBlockState(pos).isOf(Blocks.COBWEB)) {
                        set(w, pos, Blocks.AIR.getDefaultState());
                        s.shieldDownFor = 0;
                        score(p, s);
                        return;
                    }
                }
            }
            if (--s.shieldDownFor == 0) {
                raiseShield(s, true);
                if (s.mode == Mode.STUNSLAM || s.mode == Mode.STUNWEB) miss(p, s, "Too slow");
            }
        }

        // firework stun slam glides for you too
        if (s.mode == Mode.STUNSLAM && s.variant.equals("firework") && p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)
            && !p.isOnGround() && !p.isGliding() && p.getY() > FLOOR + 3) p.startGliding();
        if (s.mode == Mode.DIVEBOMB && s.running) {
            if (!p.isOnGround()) s.flew = true;
            // auto glide: as long as the elytra is on and you're in the air, you're flying
            if (p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA) && !p.isOnGround() && !p.isGliding()
                && (!s.variant.equals("wind") || p.getVelocity().y < 0 && p.getY() > FLOOR + 4)) p.startGliding();
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            // taking off from the ground: only a landing after flying counts as a miss
            boolean counts = s.variant.equals("sky") || (s.flew && p.getY() < FLOOR + 3);
            if (counts && s.groundTicks > 4) miss(p, s, "Missed");
        }
        if (s.mode == Mode.LUNGERACE) race(p, s);
        if (s.mode.limit() > 0) { timedRound(p, w, s); return; }
        if (s.mode == Mode.LUNGEMACE && s.running) {
            s.groundTicks = p.isOnGround() ? s.groundTicks + 1 : 0;
            if (s.groundTicks > 120) miss(p, s, "Too slow");
        }

        if (s.mode == Mode.MLG && s.running) {
            if (s.splat) {
                s.running = false;
                miss(p, s, "Splat");
                if (!s.done) s.resetIn = 30;
            } else {
                // reached the bottom, one way or another, and still alive half a second later
                if (p.getY() < FLOOR + 4 || p.hasVehicle() || p.isTouchingWater() || p.isClimbing()) s.landed = true;
                if (s.landed && ++s.settled >= 12) {
                    s.running = false;
                    p.stopRiding();
                    score(p, s);
                    if (!s.done) s.resetIn = 30;
                }
            }
        }

        if (s.mode.boom() && !(s.mode == Mode.CRYSTAL && s.variant.equals("combo"))) {
            if (s.startTick < 0) {
                Block first = s.mode == Mode.CRYSTAL ? Blocks.OBSIDIAN : s.mode == Mode.ANCHOR ? Blocks.RESPAWN_ANCHOR : Blocks.RAIL;
                for (BlockPos pos : s.floor) {
                    if (w.getBlockState(pos.up()).isOf(first)) { s.startTick = s.age; break; }
                }
            } else {
                int ticks = s.age - s.startTick;
                int limit = s.diff == 0 ? 60 : s.diff == 1 ? 40 : 25;
                if (ticks > limit) {
                    s.streak = 0;
                    bar(p, String.format("Miss, over %.2fs", limit / 20.0), Formatting.RED);
                    s.resetIn = 20;
                } else {
                    bar(p, String.format("%.2fs", ticks / 20.0), Formatting.YELLOW);
                }
            }
        }
    }

    /** carts appear next to you with a fuse: hit them first */
    static void defuseRound(ServerPlayerEntity p, ServerWorld w, Session s) {
        if (s.threat != null) {
            if (s.threat.isRemoved()) {
                s.hits++;
                sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2f);
                s.threat = null;
                s.popAt = s.age + 10 + RNG.nextInt(20);
            } else if (s.age >= s.popped) {
                w.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, s.threat.getX(), s.threat.getY() + 0.5, s.threat.getZ(), 1, 0, 0, 0, 0);
                sound(p, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 1.0f);
                s.threat.discard();
                s.threat = null;
                s.popAt = s.age + 20;
                bar(p, "Boom - too slow", Formatting.RED);
            }
            return;
        }
        if (s.age < s.popAt) return;
        double a = RNG.nextDouble() * Math.PI * 2;
        double x = p.getX() + Math.cos(a) * 2.4, z = p.getZ() + Math.sin(a) * 2.4;
        if (!s.floor.contains(BlockPos.ofFloored(x, FLOOR, z))) return;
        s.threat = new net.minecraft.entity.vehicle.TntMinecartEntity(EntityType.TNT_MINECART, w);
        s.threat.setPosition(x, FLOOR + 1.1, z);
        w.spawnEntity(s.threat);
        sound(p, SoundEvents.ENTITY_TNT_PRIMED, 1.4f);
        s.popped = s.age + (s.diff == 0 ? 45 : s.diff == 1 ? 30 : 20);
    }

    /** boxing: first to twenty hits */
    static void punch(ServerPlayerEntity p, ServerWorld w, Session s, boolean yours) {
        if (s.resetIn > 0) return;
        if (yours) s.hits++; else s.tries++;
        bar(p, "You " + s.hits + " - " + s.tries + " Bot", yours ? Formatting.GREEN : Formatting.RED);
        if (yours) sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        if (s.hits < 20 && s.tries < 20 || setting(p.getUuid(), "free")) return;
        if (s.hits >= 20) { s.wins++; s.streak++; record(p, s, s.streak); } else { s.losses++; s.streak = 0; }
        bar(p, (s.hits >= 20 ? "Round won!   " : "Round lost!   ") + s.wins + " - " + s.losses, s.hits >= 20 ? Formatting.GREEN : Formatting.RED);
        s.hits = s.tries = 0;
        s.resetIn = 40;
    }

    /** sumo: the bot went over the edge */
    static void ringOut(ServerPlayerEntity p, ServerWorld w, Session s) {
        s.wins++;
        s.streak++;
        record(p, s, s.streak);
        sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
        bar(p, "Ring out!   You " + s.wins + " - " + s.losses + " Bot", Formatting.GREEN);
        placeBot(s);
        s.resetIn = 30;
    }

    /** totem swaps, pearl targets and hit rush: as many as you can before the time is up */
    static void timedRound(ServerPlayerEntity p, ServerWorld w, Session s) {
        if (s.mode == Mode.RUSH && !s.running) return; // the clock starts with your first hit
        if (s.mode == Mode.DEFUSE) defuseRound(p, w, s);

        if (!setting(p.getUuid(), "free") && --s.clock <= 0) {
            s.running = false;
            record(p, s, s.hits);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f);
            finish(p, s, "Time! " + describe(s.mode, s.hits));
        } else if (s.popped == 0 || s.clock % 20 == 0) {
            if (s.clock % 10 == 0) bar(p, (s.clock + 19) / 20 + "s left   " + describe(s.mode, s.hits), Formatting.YELLOW);
        }
    }

    /** follows you along the track; skipping across a gap doesn't count */
    static void race(ServerPlayerEntity p, Session s) {
        int found = -1;
        double nearest = 6 * 6;
        for (int i = Math.max(0, s.progress - 12); i < Math.min(s.route.size(), s.progress + 32); i++) {
            Vec3d at = s.route.get(i);
            double dx = p.getX() - at.x, dz = p.getZ() - at.z, d = dx * dx + dz * dz;
            if (d < nearest) { nearest = d; found = i; }
        }
        if (found >= 0 && p.getY() < FLOOR + 14) {
            s.progress = found;
            if (p.isOnGround()) s.checkpoint = found;
        }
        if (!s.running && s.progress > 3) {
            s.running = true;
            s.raceStart = s.age;
            sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f);
        }
        if (!s.running) return;
        int time = (int) (s.age - s.raceStart);
        if (s.progress >= s.route.size() - 3) {
            s.running = false;
            record(p, s, time);
            sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            bar(p, "FINISH!  " + describe(s.mode, time), Formatting.GREEN);
            finish(p, s, "Finished in " + describe(s.mode, time));
        } else {
            bar(p, String.format("%.1fs   %d%%", time / 20.0, s.progress * 100 / s.route.size()), Formatting.YELLOW);
        }
    }

    static void exploded(ServerPlayerEntity p, Session s) {
        if (s.mode == Mode.CRYSTAL && s.variant.equals("combo")) {
            int gap = s.age - s.lastBoom;
            if (gap < 3) return; // one crystal, several damage events
            s.combo = gap <= 40 ? s.combo + 1 : 1;
            s.lastBoom = s.age;
            s.startTick = -1;
            sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, Math.min(2f, 0.6f + s.combo * 0.1f));
            bar(p, s.combo == 1 ? "Combo 1 - keep them coming" : String.format("Combo %d   %.2fs since the last", s.combo, gap / 20.0), Formatting.GREEN);
            if (s.combo >= 2) record(p, s, gap);
            return;
        }
        if (s.startTick < 0) return;
        int ticks = s.age - s.startTick;
        s.streak++;
        s.best = s.best == 0 ? ticks : Math.min(s.best, ticks); // best = fastest
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f);
        sparks((ServerWorld) s.bot.getEntityWorld(), s, ParticleTypes.TOTEM_OF_UNDYING, 30);
        bar(p, String.format("Boom in %.2fs   Fastest %.2fs   Streak %d", ticks / 20.0, s.best / 20.0, s.streak), Formatting.GREEN);
        record(p, s, ticks);
        s.resetIn = 34; // 1.7 seconds
    }

    /** Looks at the closest player, stays where it belongs, and wanders a little in easy divebomb. */
    static void moveBot(ServerWorld w, Session s) {
        if (VexFight.uses(s)) { VexFight.tick(w, s); return; }
        LivingEntity bot = s.bot;
        if (bot == null) return;
        if (s.mode.duel()) {
            placeBot(s);
        } else if (s.mode == Mode.SWORD || s.mode == Mode.RUSH || s.mode == Mode.STUNWEB) {
            // real knockback; only brought back if it is knocked off or too far away
            Vec3d at = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
            if (at.y < FLOOR - 2 || at.squaredDistanceTo(s.anchor) > 19 * 19) placeBot(s);
        } else {
            boolean wanders = (s.mode == Mode.DIVEBOMB && !s.hard) || (s.mode == Mode.BOW && s.diff > 0);
            if (wanders && s.layout == 0) {
                if (s.wander == null || s.wander.squaredDistanceTo(s.anchor) > 100) s.wander = s.anchor;
                if (--s.wanderIn <= 0) {
                    s.wanderIn = 15 + RNG.nextInt(20);
                    double range = 2 + RNG.nextDouble();
                    double angle = RNG.nextInt(4) * Math.PI / 2;
                    Vec3d from = s.mode == Mode.BOW ? s.anchor : new Vec3d(s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() + 0.5);
                    s.wander = from.add(Math.cos(angle) * range, 0, Math.sin(angle) * range);
                }
                Vec3d step = s.wander.subtract(s.anchor);
                if (step.length() > 0.2) step = step.normalize().multiply(s.diff == 0 ? 0.12 : 0.2);
                s.anchor = s.anchor.add(step);
            }
            placeBot(s);
        }

        PlayerEntity near = w.getClosestPlayer(bot, 128);
        if (near != null) {
            double x = near.getX() - bot.getX(), z = near.getZ() - bot.getZ();
            double y = near.getEyeY() - bot.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90;
            float pitch = (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));
            bot.setYaw(yaw);
            bot.setHeadYaw(yaw);
            bot.setBodyYaw(yaw);
            bot.setPitch(pitch);
        }
    }

    static void lose(ServerPlayerEntity p, Session s) {
        if (setting(p.getUuid(), "free")) { // endless: top up and carry on, nothing resets
            ServerWorld w = p.getEntityWorld().getServer().getOverworld();
            p.setHealth(p.getMaxHealth());
            p.clearStatusEffects();
            kit(p, w, s);
            p.teleport(w, s.center.getX() + 0.5, FLOOR + 1, s.center.getZ() - 5.5, Set.of(), 0, 5, true);
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 40, 4, false, false, false));
            bar(p, "Refilled - keep going", Formatting.GREEN);
            return;
        }
        if (s.resetIn > 0) return;
        s.losses++;
        s.streak = 0;
        bar(p, "Round lost   You " + s.wins + " - " + s.losses + " Bot", Formatting.RED);
        sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f);
        s.resetIn = 40;
    }

    // ------------------------------------------------------------------ feedback
    static void bar(ServerPlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), true); // above the hotbar, out of the way
    }

    static void sound(ServerPlayerEntity p, SoundEvent sound, float pitch) {
        p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundCategory.PLAYERS, 1.0f, pitch);
    }
}
