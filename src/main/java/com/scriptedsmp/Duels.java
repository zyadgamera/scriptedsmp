package com.scriptedsmp;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 1v1 against a friend: /duel name kit. Both get their own things back afterwards. */
public final class Duels {
    private static final class Match {
        final UUID[] players = new UUID[2];
        Practice.Session arena;
        int countdown = 100;
        int over;
        boolean done;
    }

    private record Invite(UUID from, Practice.Mode kit, String variant, long until) {}

    private static final List<Match> MATCHES = new ArrayList<>();
    private static final Map<UUID, Invite> INVITES = new HashMap<>(); // keyed by who was asked

    static boolean in(UUID id) { return match(id) != null; }

    private static Match match(UUID id) {
        for (Match m : MATCHES) if (id.equals(m.players[0]) || id.equals(m.players[1])) return m;
        return null;
    }

    static boolean digs(Vec3d at) {
        for (Match m : MATCHES) if (Practice.near(m.arena.center, at) && Arenas.field(m.arena.map) != null) return true;
        return false;
    }

    static boolean protects(Vec3d at) {
        for (Match m : MATCHES) if (Practice.near(m.arena.center, at)) return true;
        return false;
    }

    static LiteralArgumentBuilder<ServerCommandSource> command() {
        var target = CommandManager.argument("player", EntityArgumentType.player())
            .executes(ctx -> challenge(ctx.getSource().getPlayerOrThrow(),
                EntityArgumentType.getPlayer(ctx, "player").getGameProfile().name(), "swordpvp"));
        for (String[] kit : Catalog.DUEL_KITS) {
            target.then(CommandManager.literal(kit[0]).executes(ctx -> challenge(ctx.getSource().getPlayerOrThrow(),
                EntityArgumentType.getPlayer(ctx, "player").getGameProfile().name(), kit[0])));
        }
        return CommandManager.literal("duel")
            .then(CommandManager.literal("accept").executes(ctx -> accept(ctx.getSource().getPlayerOrThrow())))
            .then(CommandManager.literal("deny").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                Invite invite = INVITES.remove(p.getUuid());
                if (invite != null) {
                    ServerPlayerEntity from = p.getEntityWorld().getServer().getPlayerManager().getPlayer(invite.from);
                    if (from != null) say(from, p.getGameProfile().name() + " said no.", Formatting.RED);
                }
                return 1;
            }))
            .then(CommandManager.literal("leave").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                Match m = match(p.getUuid());
                if (m != null) lose(p.getEntityWorld().getServer(), m, p.getUuid());
                return 1;
            }))
            .then(target);
    }

    static int challenge(ServerPlayerEntity p, String name, String kit) {
        MinecraftServer server = p.getEntityWorld().getServer();
        ServerPlayerEntity other = server.getPlayerManager().getPlayer(name);
        Practice.Mode mode = null;
        for (Practice.Mode m : Practice.Mode.values()) if (m.id.equals(kit) && (m.duel() || m.friendOnly())) mode = m;
        String variant = "netherite";
        for (String smp : new String[]{"diamond", "nopearl", "strength"}) {
            if (kit.equals("smp_" + smp)) { mode = Practice.Mode.SMP; variant = smp; }
        }
        if (mode == null && List.of(Catalog.entry("kit").variants()).contains(kit)) { mode = Practice.Mode.KIT; variant = kit; }
        if (other == null || other == p || mode == null) {
            say(p, "Pick someone else who is online.", Formatting.RED);
            return 0;
        }
        if (in(p.getUuid()) || in(other.getUuid())) {
            say(p, "One of you is already in a duel.", Formatting.RED);
            return 0;
        }
        INVITES.put(other.getUuid(), new Invite(p.getUuid(), mode, variant, System.currentTimeMillis() + 60_000));
        String kitName = kit;
        for (String[] k : Catalog.DUEL_KITS) if (k[0].equals(kit)) kitName = k[1];
        say(p, "Sent " + name + " a " + kitName + " duel.", Formatting.GREEN);
        other.sendMessage(Text.literal(p.getGameProfile().name() + " wants a " + kitName + " duel  ").formatted(Formatting.GOLD)
            .append(Text.literal("[Accept]").styled(st -> st.withColor(Formatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent.RunCommand("/duel accept"))))
            .append(Text.literal("  "))
            .append(Practice.button("No", "/duel deny", Formatting.RED)), false);
        other.getEntityWorld().playSound(null, other.getX(), other.getY(), other.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP,
            net.minecraft.sound.SoundCategory.PLAYERS, 1, 1.6f);
        return 1;
    }

    private static int accept(ServerPlayerEntity p) {
        MinecraftServer server = p.getEntityWorld().getServer();
        Invite invite = INVITES.remove(p.getUuid());
        ServerPlayerEntity from = invite == null ? null : server.getPlayerManager().getPlayer(invite.from);
        if (from == null || invite.until < System.currentTimeMillis() || in(p.getUuid()) || in(from.getUuid())
            || StepBlock.playing(p.getUuid()) || StepBlock.playing(from.getUuid())) {
            say(p, "No duel to accept.", Formatting.RED);
            return 0;
        }
        start(server, from, p, invite.kit, invite.variant);
        return 1;
    }

    private static void start(MinecraftServer server, ServerPlayerEntity a, ServerPlayerEntity b, Practice.Mode kit, String variant) {
        ServerWorld w = server.getOverworld();
        ServerPlayerEntity[] both = {a, b};
        for (ServerPlayerEntity p : both) {
            if (Practice.SESSIONS.containsKey(p.getUuid())) Practice.end(p);
            // never overwrite a save that couldn't be given back
            if (java.nio.file.Files.exists(Practice.saveFile(p.getUuid()))) Practice.restore(p);
            if (java.nio.file.Files.exists(Practice.saveFile(p.getUuid())) || !Practice.save(p)) {
                for (ServerPlayerEntity q : both) say(q, "Couldn't save an inventory, duel cancelled.", Formatting.RED);
                if (p == b) Practice.restore(a);
                return;
            }
        }
        Practice.Session s = new Practice.Session();
        s.mode = kit;
        s.variant = variant;
        s.kitOwner = a.getUuid(); // a custom kit is the challenger's, for both of you
        s.twist = Twists.of(a.getUuid()); // the challenger picks the rules
        s.slot = 40;
        for (boolean taken = true; taken; ) {
            taken = false;
            for (Match m : MATCHES) if (m.arena.slot == s.slot) { s.slot++; taken = true; }
        }
        s.center = Practice.SPOTS.computeIfAbsent(s.slot, slot -> Practice.findSpot(w, slot));
        s.map = Arenas.pick(kit, "random", true, "");
        s.arena = Arenas.halfSize(kit, s.map);
        if (Practice.DIRTY.contains(s.center)) Work.flush();
        Practice.buildArena(w, s);

        Match match = new Match();
        match.arena = s;
        for (int i = 0; i < 2; i++) {
            ServerPlayerEntity p = both[i];
            match.players[i] = p.getUuid();
            Practice.recordArena(p.getUuid(), s);
            p.closeHandledScreen();
            p.stopRiding();
            double z = s.center.getZ() + 0.5 + (i == 0 ? -1 : 1) * Math.min(8, s.arena - 4);
            if (s.map.equals("molefield")) p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION, 72000, 0, false, false, false));
            p.changeGameMode(GameMode.SURVIVAL);
            p.clearStatusEffects();
            p.teleport(w, s.center.getX() + 0.5, Practice.FLOOR + 1, z, Set.of(), i == 0 ? 0 : 180, 5, true);
            p.setHealth(p.getMaxHealth());
            p.setAbsorptionAmount(0);
            p.getHungerManager().setFoodLevel(20);
            p.getHungerManager().setSaturationLevel(5);
            Practice.kit(p, w, s);
            Twists.apply(p, s.twist);
            p.setHealth(p.getMaxHealth());
            say(p, "Duel on " + s.map + ". /duel leave to give up.", Formatting.AQUA);
        }
        MATCHES.add(match);
    }

    static List<Practice.Session> arenas() {
        return MATCHES.stream().map(m -> m.arena).toList();
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Duels::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity p)) return true;
            Match m = match(p.getUuid());
            return m == null || (m.countdown <= 0 && !m.done);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayerEntity p)) return true;
            Match m = match(p.getUuid());
            if (m == null) return true;
            if (!m.done && ScriptedSmp.hasTotem(p)) return true;
            p.setHealth(p.getMaxHealth());
            lose(p.getEntityWorld().getServer(), m, p.getUuid());
            return false;
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.getPlayer().getUuid();
            INVITES.remove(id);
            Match m = match(id);
            if (m == null) return;
            if (!m.done) lose(server, m, id);
            Practice.giveBack(handler.getPlayer()); // the file stays, so joining again restores too
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> { MATCHES.clear(); INVITES.clear(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Match m : new ArrayList<>(MATCHES)) close(server, m);
            Work.flush();
        });
    }

    private static void tick(MinecraftServer server) {
        for (Match m : new ArrayList<>(MATCHES)) {
            ServerWorld w = server.getOverworld();
            if (m.done) {
                if (--m.over <= 0) close(server, m);
                continue;
            }
            if (m.countdown > 0) {
                m.countdown--;
                if (m.countdown % 20 == 0) {
                    String text = m.countdown == 0 ? "Fight!" : "" + m.countdown / 20;
                    for (UUID id : m.players) {
                        ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
                        if (p == null) continue;
                        p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(text).formatted(Formatting.GOLD, Formatting.BOLD)));
                        Practice.sound(p, SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), m.countdown == 0 ? 1.8f : 1.0f);
                    }
                }
            }
            for (UUID id : m.players) {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
                if (p == null) continue;
                if (m.arena.mode == Practice.Mode.UHC) {
                    p.getHungerManager().setFoodLevel(17);
                    p.getHungerManager().setSaturationLevel(0);
                }
                if (m.arena.mode == Practice.Mode.SUMO || m.arena.mode == Practice.Mode.BOXING) {
                    p.setHealth(p.getMaxHealth());
                    p.getHungerManager().setFoodLevel(20);
                    p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.RESISTANCE, 40, 4, false, false, false));
                }
                BlockPos c = m.arena.center;
                if (p.getEntityWorld() != w || p.getY() < Practice.FLOOR - (m.arena.mode == Practice.Mode.SUMO ? 4 : 14) || p.squaredDistanceTo(c.getX(), p.getY(), c.getZ()) > 100 * 100) {
                    lose(server, m, id);
                    break;
                }
            }
            Practice.fuses(w, Practice.box(m.arena));
            if (m.countdown <= 0) {
                m.arena.age++;
                Twists.tick(w, m.arena.twist, m.arena.age, m.arena.arena, m.arena.center,
                    server.getPlayerManager().getPlayer(m.players[0]), server.getPlayerManager().getPlayer(m.players[1]));
            }
            for (ItemEntity item : w.getEntitiesByClass(ItemEntity.class, Practice.box(m.arena), e -> e.getItemAge() > 1200)) item.discard();
        }
    }

    private static void lose(MinecraftServer server, Match m, UUID loser) {
        if (m.done) return;
        m.done = true;
        m.over = 80;
        UUID winner = loser.equals(m.players[0]) ? m.players[1] : m.players[0];
        ServerPlayerEntity won = server.getPlayerManager().getPlayer(winner);
        String name = won == null ? "Your opponent" : won.getGameProfile().name();
        for (UUID id : m.players) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null) continue;
            p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal(name + " wins!").formatted(Formatting.GOLD, Formatting.BOLD)));
            say(p, name + " wins the duel.", Formatting.GOLD);
            Practice.sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
        }
    }

    private static void close(MinecraftServer server, Match m) {
        MATCHES.remove(m);
        for (UUID id : m.players) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            if (p == null || p.isDisconnected()) continue;
            p.clearStatusEffects();
            Practice.restore(p);
        }
        Practice.clearArena(server, m.arena, false);
    }

    private static void say(ServerPlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), false);
    }
}
