package com.scriptedsmp;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.Thickness;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.text.object.PlayerTextObjectContents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.minecraft.world.World;

import java.util.*;

/** /smp spleef <p1> <p2> <rounds> : best-of-N snow spleef high in the sky over spikes. */
public final class Spleef {
    private Spleef() {}

    // ---- arena geometry (platform is 13x13, centred on 0,0; players stand on y=250)
    static final int CX = 0, CZ = 0;
    static final int PLAT_Y = 249;       // snow layer, players stand at y=250
    static final int PLAT_R = 6;         // radius -> 13 x 13
    static final int SPIKE_FLOOR_Y = PLAT_Y - 31;   // dripstone floor, 31 below the platform surface = ~30 block drop
    static final int SPIKE_R = 10;
    static final int LOSE_Y = SPIKE_FLOOR_Y + 6;    // fallback in case a player somehow dodges the spikes
    static final String SHOVEL_TAG = "scriptedsmp_spleef";

    enum Phase { COUNTDOWN, PLAYING, BETWEEN, ENDING }

    static boolean active = false;
    static Phase phase;
    static int timer;
    static UUID id1, id2;
    static String n1, n2;
    static int s1, s2, totalRounds, round;
    static UUID pendingLoser;
    static final Map<UUID, Saved> SAVED = new HashMap<>();
    static final Map<UUID, Saved> PENDING_RETURN = new HashMap<>();

    record Saved(RegistryKey<World> dim, double x, double y, double z, float yaw, float pitch, GameMode mode) {}

    // ------------------------------------------------------------------ command
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("spleef");
        root.then(CommandManager.literal("stop").executes(ctx -> {
            if (!active) { ctx.getSource().sendError(Text.literal("No spleef match is running.")); return 0; }
            finish(ctx.getSource().getServer(), "Spleef stopped.");
            return 1;
        }));
        root.then(CommandManager.argument("player1", EntityArgumentType.player())
            .then(CommandManager.argument("player2", EntityArgumentType.player())
                .then(CommandManager.argument("rounds", IntegerArgumentType.integer(1, 20)).executes(ctx -> {
                    ServerPlayerEntity a = EntityArgumentType.getPlayer(ctx, "player1");
                    ServerPlayerEntity b = EntityArgumentType.getPlayer(ctx, "player2");
                    int rounds = IntegerArgumentType.getInteger(ctx, "rounds");
                    if (a.getUuid().equals(b.getUuid())) { ctx.getSource().sendError(Text.literal("Pick two different players.")); return 0; }
                    if (active) { ctx.getSource().sendError(Text.literal("A spleef match is already running. Use /smp spleef stop")); return 0; }
                    start(ctx.getSource().getServer(), a, b, rounds);
                    return 1;
                }))));
        return root;
    }

    // ------------------------------------------------------------------ events
    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Spleef::tick);

        // a fall onto the spikes would kill: turn it into a lost round instead
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (active && entity instanceof ServerPlayerEntity p && isPlayer(p)) {
                if (phase == Phase.PLAYING && pendingLoser == null) pendingLoser = p.getUuid();
                p.setHealth(p.getMaxHealth());
                p.fallDistance = 0;
                return false;
            }
            return true;
        });

        // someone who was offline when the match ended gets sent home on join
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            Saved s = PENDING_RETURN.remove(p.getUuid());
            if (s != null) restore(server, p, s);
        });
    }

    static boolean isPlayer(ServerPlayerEntity p) { return p.getUuid().equals(id1) || p.getUuid().equals(id2); }

    // ------------------------------------------------------------------ match flow
    static void start(MinecraftServer server, ServerPlayerEntity a, ServerPlayerEntity b, int rounds) {
        active = true;
        id1 = a.getUuid(); id2 = b.getUuid();
        n1 = a.getName().getString(); n2 = b.getName().getString();
        s1 = 0; s2 = 0; round = 0; totalRounds = rounds;
        pendingLoser = null;
        SAVED.clear();
        for (ServerPlayerEntity p : List.of(a, b)) {
            SAVED.put(p.getUuid(), new Saved(p.getEntityWorld().getRegistryKey(), p.getX(), p.getY(), p.getZ(),
                p.getYaw(), p.getPitch(), p.interactionManager.getGameMode()));
        }
        ServerWorld ow = server.getOverworld();
        forceChunks(ow, true);
        buildArena(ow);
        for (ServerPlayerEntity p : List.of(a, b)) {
            removeShovels(p);
            giveShovel(p);
        }
        beginRound(server);
    }

    static void beginRound(MinecraftServer server) {
        round++;
        pendingLoser = null;
        ServerWorld ow = server.getOverworld();
        buildPlatform(ow);
        discardItems(ow);
        for (ServerPlayerEntity p : players(server)) {
            p.changeGameMode(GameMode.ADVENTURE); // can't break anything while counting down
            p.setHealth(p.getMaxHealth());
            p.getHungerManager().setFoodLevel(20);
            p.getHungerManager().setSaturationLevel(20f);
            p.clearStatusEffects();
            p.fallDistance = 0;
            p.setVelocity(0, 0, 0);
            place(p, ow);
        }
        phase = Phase.COUNTDOWN;
        timer = 60;
        sendTitle(players(server), Text.literal("Round " + round).formatted(Formatting.GOLD, Formatting.BOLD),
            Text.literal("First to " + (totalRounds / 2 + 1) + " wins · " + totalRounds + " round" + (totalRounds == 1 ? "" : "s")).formatted(Formatting.GRAY), 0, 30, 5);
    }

    static void tick(MinecraftServer server) {
        if (!active) return;
        ServerPlayerEntity a = server.getPlayerManager().getPlayer(id1);
        ServerPlayerEntity b = server.getPlayerManager().getPlayer(id2);
        if (a == null || b == null) {
            finish(server, "Spleef cancelled: a player left the server.");
            return;
        }
        ServerWorld ow = server.getOverworld();
        switch (phase) {
            case COUNTDOWN -> {
                for (ServerPlayerEntity p : List.of(a, b)) lock(p, ow);
                if (timer == 59 || timer == 40 || timer == 20) {
                    int n = timer == 59 ? 3 : timer == 40 ? 2 : 1;
                    sendTitle(List.of(a, b), Text.literal(String.valueOf(n)).formatted(Formatting.YELLOW, Formatting.BOLD), Text.empty(), 0, 15, 5);
                    sound(ow, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1f, 1f);
                }
                if (--timer <= 0) {
                    for (ServerPlayerEntity p : List.of(a, b)) p.changeGameMode(GameMode.SURVIVAL);
                    sendTitle(List.of(a, b), Text.literal("GO!").formatted(Formatting.GREEN, Formatting.BOLD), Text.empty(), 0, 15, 5);
                    sound(ow, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1f, 2f);
                    phase = Phase.PLAYING;
                }
            }
            case PLAYING -> {
                discardItems(ow);
                if (pendingLoser == null) {
                    if (a.getY() < LOSE_Y || a.getEntityWorld() != ow) pendingLoser = a.getUuid();
                    else if (b.getY() < LOSE_Y || b.getEntityWorld() != ow) pendingLoser = b.getUuid();
                }
                if (pendingLoser != null) roundOver(server, a, b);
            }
            case BETWEEN -> {
                for (ServerPlayerEntity p : List.of(a, b)) { p.setHealth(p.getMaxHealth()); p.fallDistance = 0; }
                if (--timer <= 0) beginRound(server);
            }
            case ENDING -> {
                for (ServerPlayerEntity p : List.of(a, b)) { p.setHealth(p.getMaxHealth()); p.fallDistance = 0; }
                if (--timer <= 0) finish(server, null);
            }
        }
    }

    static void roundOver(MinecraftServer server, ServerPlayerEntity a, ServerPlayerEntity b) {
        boolean aLost = pendingLoser.equals(id1);
        if (aLost) s2++; else s1++;
        ServerPlayerEntity winner = aLost ? b : a;
        ServerPlayerEntity loser = aLost ? a : b;
        int ws = aLost ? s2 : s1, ls = aLost ? s1 : s2;
        ServerWorld ow = server.getOverworld();

        sendTitle(List.of(winner), Text.literal("Round Won!").formatted(Formatting.GREEN, Formatting.BOLD), score(winner, ws, loser, ls), 0, 50, 10);
        sendTitle(List.of(loser), Text.literal("Round Lost!").formatted(Formatting.RED, Formatting.BOLD), score(loser, ls, winner, ws), 0, 50, 10);
        sound(ow, SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);

        int need = totalRounds / 2 + 1;
        boolean matchDone = round >= totalRounds || s1 >= need || s2 >= need;
        // freeze + heal the loser so they don't take damage on the spikes
        for (ServerPlayerEntity p : List.of(a, b)) { p.setHealth(p.getMaxHealth()); p.fallDistance = 0; }
        pendingLoser = null;
        if (matchDone) {
            phase = Phase.ENDING;
            timer = 100;
            Text who = s1 == s2 ? Text.literal("It's a draw!").formatted(Formatting.YELLOW, Formatting.BOLD)
                : Text.literal((s1 > s2 ? n1 : n2) + " wins the match!").formatted(Formatting.GOLD, Formatting.BOLD);
            server.getPlayerManager().broadcast(Text.literal("[Spleef] ").formatted(Formatting.AQUA)
                .append(who).append(Text.literal("  " + n1 + " " + s1 + " - " + s2 + " " + n2).formatted(Formatting.WHITE)), false);
        } else {
            phase = Phase.BETWEEN;
            timer = 60;
        }
    }

    /** end of the match (or /smp spleef stop): remove everything and send players back */
    static void finish(MinecraftServer server, String msg) {
        if (!active) return;
        active = false;
        ServerWorld ow = server.getOverworld();
        // move players off the arena before removing it
        for (UUID id : List.of(id1, id2)) {
            Saved s = SAVED.get(id);
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p != null) {
                removeShovels(p);
                if (s != null) restore(server, p, s);
            } else if (s != null) {
                PENDING_RETURN.put(id, s);
            }
        }
        discardItems(ow);
        clearArena(ow);
        forceChunks(ow, false);
        SAVED.clear();
        if (msg != null) server.getPlayerManager().broadcast(Text.literal("[Spleef] " + msg).formatted(Formatting.AQUA), false);
    }

    static void restore(MinecraftServer server, ServerPlayerEntity p, Saved s) {
        removeShovels(p);
        p.changeGameMode(s.mode());
        p.clearStatusEffects();
        p.fallDistance = 0;
        p.setVelocity(0, 0, 0);
        ServerWorld w = server.getWorld(s.dim());
        if (w == null) w = server.getOverworld();
        p.teleport(w, s.x(), s.y(), s.z(), Set.of(), s.yaw(), s.pitch(), true);
        p.setHealth(p.getMaxHealth());
    }

    // ------------------------------------------------------------------ players
    static List<ServerPlayerEntity> players(MinecraftServer server) {
        List<ServerPlayerEntity> l = new ArrayList<>();
        ServerPlayerEntity a = server.getPlayerManager().getPlayer(id1);
        ServerPlayerEntity b = server.getPlayerManager().getPlayer(id2);
        if (a != null) l.add(a);
        if (b != null) l.add(b);
        return l;
    }

    static double startX(ServerPlayerEntity p) { return p.getUuid().equals(id1) ? CX - 3.5 : CX + 4.5; }
    static float startYaw(ServerPlayerEntity p) { return p.getUuid().equals(id1) ? -90f : 90f; }

    static void place(ServerPlayerEntity p, ServerWorld ow) {
        p.teleport(ow, startX(p), PLAT_Y + 1, CZ + 0.5, Set.of(), startYaw(p), 0f, true);
    }

    /** keeps a player frozen in place and looking straight ahead during the countdown */
    static void lock(ServerPlayerEntity p, ServerWorld ow) {
        p.setVelocity(0, 0, 0);
        p.networkHandler.requestTeleport(startX(p), PLAT_Y + 1, CZ + 0.5, startYaw(p), 0f);
    }

    static void giveShovel(ServerPlayerEntity p) {
        ItemStack s = new ItemStack(Items.DIAMOND_SHOVEL);
        RegistryEntry<Enchantment> eff = ((ServerWorld) p.getEntityWorld()).getRegistryManager()
            .getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        s.addEnchantment(eff, 5);
        NbtCompound tag = new NbtCompound();
        tag.putBoolean(SHOVEL_TAG, true);
        s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
        s.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Spleef Shovel").formatted(Formatting.AQUA));
        s.set(DataComponentTypes.UNBREAKABLE, net.minecraft.util.Unit.INSTANCE);
        p.getInventory().offerOrDrop(s);
    }

    static void removeShovels(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isOf(Items.DIAMOND_SHOVEL)) {
                NbtComponent c = s.get(DataComponentTypes.CUSTOM_DATA);
                if (c != null && c.copyNbt().contains(SHOVEL_TAG)) p.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }
    }

    // ------------------------------------------------------------------ arena
    static void forceChunks(ServerWorld w, boolean on) {
        for (int cx = (CX - 12) >> 4; cx <= (CX + 12) >> 4; cx++)
            for (int cz = (CZ - 12) >> 4; cz <= (CZ + 12) >> 4; cz++)
                w.setChunkForced(cx, cz, on);
    }

    static void buildArena(ServerWorld w) {
        // open air between the spikes and the platform
        for (int y = SPIKE_FLOOR_Y + 1; y <= PLAT_Y + 6; y++)
            for (int x = -SPIKE_R; x <= SPIKE_R; x++)
                for (int z = -SPIKE_R; z <= SPIKE_R; z++)
                    set(w, x, y, z, Blocks.AIR.getDefaultState());
        // dripstone floor with spikes pointing up
        BlockState spike = Blocks.POINTED_DRIPSTONE.getDefaultState()
            .with(Properties.VERTICAL_DIRECTION, Direction.UP)
            .with(Properties.THICKNESS, Thickness.TIP);
        for (int x = -SPIKE_R; x <= SPIKE_R; x++)
            for (int z = -SPIKE_R; z <= SPIKE_R; z++) {
                set(w, x, SPIKE_FLOOR_Y, z, Blocks.DRIPSTONE_BLOCK.getDefaultState());
                set(w, x, SPIKE_FLOOR_Y + 1, z, spike);
            }
        buildPlatform(w);
    }

    static void buildPlatform(ServerWorld w) {
        // wipe anything left above/at the platform (dropped blocks, etc.), then lay fresh snow
        for (int x = -PLAT_R - 2; x <= PLAT_R + 2; x++)
            for (int z = -PLAT_R - 2; z <= PLAT_R + 2; z++) {
                for (int y = PLAT_Y; y <= PLAT_Y + 4; y++) set(w, x, y, z, Blocks.AIR.getDefaultState());
            }
        for (int x = -PLAT_R; x <= PLAT_R; x++)
            for (int z = -PLAT_R; z <= PLAT_R; z++)
                set(w, x, PLAT_Y, z, Blocks.SNOW_BLOCK.getDefaultState());
    }

    static void clearArena(ServerWorld w) {
        for (int y = SPIKE_FLOOR_Y; y <= PLAT_Y + 6; y++)
            for (int x = -SPIKE_R - 1; x <= SPIKE_R + 1; x++)
                for (int z = -SPIKE_R - 1; z <= SPIKE_R + 1; z++)
                    set(w, x, y, z, Blocks.AIR.getDefaultState());
    }

    static void set(ServerWorld w, int dx, int y, int dz, BlockState s) {
        w.setBlockState(new BlockPos(CX + dx, y, CZ + dz), s, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    /** snowballs dropped from breaking snow blocks would pile up on the platform */
    static void discardItems(ServerWorld w) {
        net.minecraft.util.math.Box box = new net.minecraft.util.math.Box(CX - 14, SPIKE_FLOOR_Y - 2, CZ - 14, CX + 14, PLAT_Y + 10, CZ + 14);
        for (ItemEntity e : w.getEntitiesByClass(ItemEntity.class, box, i -> true)) e.discard();
    }

    // ------------------------------------------------------------------ text / sound
    static Text head(ServerPlayerEntity p) {
        return Text.object(new PlayerTextObjectContents(ProfileComponent.ofStatic(p.getGameProfile()), true));
    }

    static Text score(ServerPlayerEntity me, int mine, ServerPlayerEntity other, int theirs) {
        return Text.empty().append(head(me)).append(Text.literal(" " + mine + " - " + theirs + " ").formatted(Formatting.WHITE))
            .append(head(other));
    }

    static void sendTitle(List<ServerPlayerEntity> to, Text title, Text sub, int in, int stay, int out) {
        for (ServerPlayerEntity p : to) {
            p.networkHandler.sendPacket(new TitleFadeS2CPacket(in, stay, out));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(sub));
            p.networkHandler.sendPacket(new TitleS2CPacket(title));
        }
    }

    static void sound(ServerWorld w, SoundEvent ev, float vol, float pitch) {
        w.playSound(null, CX + 0.5, PLAT_Y + 1, CZ + 0.5, ev, SoundCategory.PLAYERS, vol, pitch);
    }
}
