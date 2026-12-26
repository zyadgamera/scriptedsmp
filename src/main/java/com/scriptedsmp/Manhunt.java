package com.scriptedsmp;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import com.mojang.datafixers.util.Pair;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureKeys;
import net.minecraft.util.math.GlobalPos;

import java.util.*;

/** /smp manhunt ... : hunters get a tracking compass (Curse of Vanishing) pointing at the nearest speedrunner. */
public final class Manhunt {
    private Manhunt() {}

    static final Set<UUID> HUNTERS = new LinkedHashSet<>();
    static final Set<UUID> RUNNERS = new LinkedHashSet<>();
    static boolean active = false;
    static final String TAG = "scriptedsmp_tracker";
    static final int RANGE = 50000;

    // ------------------------------------------------------------------ command
    static LiteralArgumentBuilder<ServerCommandSource> command() {
        LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("manhunt");

        root.then(CommandManager.literal("stop").executes(ctx -> {
            if (!active) { ctx.getSource().sendError(Text.literal("No manhunt is running.")); return 0; }
            stop(ctx.getSource().getServer(), "Manhunt stopped.");
            return 1;
        }));

        // manhunt <hunter> <runner> <tp> [hunter2 [runner2]]
        RequiredArgumentBuilder<ServerCommandSource, ?> tp = CommandManager.argument("teleport", BoolArgumentType.bool())
            .executes(ctx -> start(ctx, false, false));
        RequiredArgumentBuilder<ServerCommandSource, ?> h2 = CommandManager.argument("hunter2", EntityArgumentType.player())
            .executes(ctx -> start(ctx, true, false));
        RequiredArgumentBuilder<ServerCommandSource, ?> r2 = CommandManager.argument("runner2", EntityArgumentType.player())
            .executes(ctx -> start(ctx, true, true));
        h2.then(r2);
        tp.then(h2);

        root.then(CommandManager.argument("hunter", EntityArgumentType.player())
            .then(CommandManager.argument("runner", EntityArgumentType.player()).then(tp)));
        return root;
    }

    private static int start(CommandContext<ServerCommandSource> ctx, boolean has2, boolean hasRunner2) {
        try {
            ServerCommandSource src = ctx.getSource();
            MinecraftServer server = src.getServer();
            ServerPlayerEntity h1 = EntityArgumentType.getPlayer(ctx, "hunter");
            ServerPlayerEntity r1 = EntityArgumentType.getPlayer(ctx, "runner");
            boolean teleport = BoolArgumentType.getBool(ctx, "teleport");
            List<ServerPlayerEntity> hunters = new ArrayList<>(List.of(h1));
            List<ServerPlayerEntity> runners = new ArrayList<>(List.of(r1));
            if (has2) hunters.add(EntityArgumentType.getPlayer(ctx, "hunter2"));
            if (hasRunner2) runners.add(EntityArgumentType.getPlayer(ctx, "runner2"));

            Set<UUID> seen = new HashSet<>();
            for (ServerPlayerEntity p : hunters) if (!seen.add(p.getUuid())) { src.sendError(Text.literal("A player can't be listed twice.")); return 0; }
            for (ServerPlayerEntity p : runners) if (!seen.add(p.getUuid())) { src.sendError(Text.literal("A player can't be both hunter and speedrunner (or listed twice).")); return 0; }

            if (active) stop(server, null);
            HUNTERS.clear(); RUNNERS.clear();
            for (ServerPlayerEntity p : hunters) HUNTERS.add(p.getUuid());
            for (ServerPlayerEntity p : runners) RUNNERS.add(p.getUuid());
            active = true;

            if (teleport) {
                src.sendFeedback(() -> Text.literal("Searching for a village / outpost within 50k blocks... this can take a few seconds."), false);
                List<ServerPlayerEntity> all = new ArrayList<>(hunters);
                all.addAll(runners);
                if (!teleportToStructure(server, all)) {
                    src.sendError(Text.literal("Couldn't find a safe structure spot, nobody was teleported. Manhunt still started."));
                }
            }
            for (ServerPlayerEntity p : hunters) giveCompass(p);
            broadcast(server, Text.literal("Manhunt started! Hunters: " + names(server, HUNTERS) + " | Speedrunners: " + names(server, RUNNERS))
                .formatted(Formatting.GOLD));
            return 1;
        } catch (Exception e) {
            ctx.getSource().sendError(Text.literal("Manhunt failed: " + e));
            return 0;
        }
    }

    // ------------------------------------------------------------------ events
    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!active || server.getTicks() % 10 != 0) return;
            for (UUID id : HUNTERS) {
                ServerPlayerEntity h = server.getPlayerManager().getPlayer(id);
                if (h != null) updateCompasses(server, h);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, np, alive) -> {
            if (active && HUNTERS.contains(np.getUuid())) giveCompass(np);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!active) return;
            MinecraftServer server = entity.getEntityWorld().getServer();
            if (server == null) return;
            if (entity instanceof ServerPlayerEntity p && RUNNERS.contains(p.getUuid())) {
                RUNNERS.remove(p.getUuid());
                broadcast(server, Text.literal(p.getName().getString() + " (speedrunner) died!").formatted(Formatting.RED));
                if (RUNNERS.isEmpty()) stop(server, "HUNTERS WIN! All speedrunners are dead.");
            } else if (entity instanceof EnderDragonEntity) {
                stop(server, "SPEEDRUNNERS WIN! The Ender Dragon is dead.");
            }
        });
    }

    static void stop(MinecraftServer server, String msg) {
        if (msg != null) broadcast(server, Text.literal(msg).formatted(Formatting.GREEN, Formatting.BOLD));
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) removeCompasses(p);
        HUNTERS.clear(); RUNNERS.clear();
        active = false;
    }

    // ------------------------------------------------------------------ compass
    static boolean isTracker(ItemStack s) {
        if (s.isEmpty() || !s.isOf(Items.COMPASS)) return false;
        NbtComponent c = s.get(DataComponentTypes.CUSTOM_DATA);
        return c != null && c.copyNbt().contains(TAG);
    }

    static void giveCompass(ServerPlayerEntity p) {
        removeCompasses(p);
        ItemStack s = new ItemStack(Items.COMPASS);
        NbtCompound tag = new NbtCompound();
        tag.putBoolean(TAG, true);
        s.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(tag));
        s.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Speedrunner Tracker").formatted(Formatting.RED));
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        try {
            RegistryEntry<net.minecraft.enchantment.Enchantment> van = w.getRegistryManager()
                .getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(net.minecraft.enchantment.Enchantments.VANISHING_CURSE);
            s.addEnchantment(van, 1);
        } catch (Exception ignored) {}
        point(s, p, targetFor(p));
        p.getInventory().offerOrDrop(s);
    }

    static void removeCompasses(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (isTracker(p.getInventory().getStack(i))) p.getInventory().setStack(i, ItemStack.EMPTY);
        }
    }

    static void updateCompasses(MinecraftServer server, ServerPlayerEntity h) {
        ServerPlayerEntity t = targetFor(h);
        for (int i = 0; i < h.getInventory().size(); i++) {
            ItemStack s = h.getInventory().getStack(i);
            if (isTracker(s)) point(s, h, t);
        }
    }

    /** nearest living speedrunner in the same dimension (else any speedrunner, whose last position is used) */
    static ServerPlayerEntity targetFor(ServerPlayerEntity h) {
        MinecraftServer server = ((ServerWorld) h.getEntityWorld()).getServer();
        ServerPlayerEntity best = null;
        double bd = Double.MAX_VALUE;
        for (UUID id : RUNNERS) {
            ServerPlayerEntity r = server.getPlayerManager().getPlayer(id);
            if (r == null || r.getEntityWorld() != h.getEntityWorld()) continue;
            double d = r.squaredDistanceTo(h);
            if (d < bd) { bd = d; best = r; }
        }
        return best;
    }

    static void point(ItemStack s, ServerPlayerEntity h, ServerPlayerEntity t) {
        if (t == null) { s.remove(DataComponentTypes.LODESTONE_TRACKER); return; }
        // any change to the item makes it bob in your hand. In the overworld a plain compass can be
        // aimed without touching the item at all
        if (t.getEntityWorld() == h.getEntityWorld() && h.getEntityWorld().getRegistryKey() == net.minecraft.world.World.OVERWORLD) {
            if (s.contains(DataComponentTypes.LODESTONE_TRACKER)) s.remove(DataComponentTypes.LODESTONE_TRACKER);
            h.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.PlayerSpawnPositionS2CPacket(
                net.minecraft.world.WorldProperties.SpawnPoint.create(net.minecraft.world.World.OVERWORLD, t.getBlockPos(), 0, 0)));
            return;
        }
        var old = s.get(DataComponentTypes.LODESTONE_TRACKER);
        if (old != null && old.target().isPresent() && old.target().get().dimension() == t.getEntityWorld().getRegistryKey()
            && old.target().get().pos().getSquaredDistance(t.getBlockPos()) < 144) return;
        GlobalPos gp = GlobalPos.create(t.getEntityWorld().getRegistryKey(), t.getBlockPos());
        s.set(DataComponentTypes.LODESTONE_TRACKER, new LodestoneTrackerComponent(Optional.of(gp), false));
    }

    // ------------------------------------------------------------------ random structure teleport
    private static boolean teleportToStructure(MinecraftServer server, List<ServerPlayerEntity> players) {
        ServerWorld ow = server.getOverworld();
        Random rng = ow.getRandom();
        Registry<Structure> reg = ow.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (int attempt = 0; attempt < 8; attempt++) {
            double ang = rng.nextDouble() * Math.PI * 2;
            double rad = Math.sqrt(rng.nextDouble()) * RANGE;
            BlockPos origin = new BlockPos((int) (Math.cos(ang) * rad), 64, (int) (Math.sin(ang) * rad));
            int roll = rng.nextInt(10);
            RegistryEntryList<Structure> list;
            try {
                if (roll < 6) {
                    list = reg.getOptional(StructureTags.VILLAGE).orElse(null);
                } else if (roll < 8) {
                    list = RegistryEntryList.of(reg.getOrThrow(StructureKeys.PILLAGER_OUTPOST));
                } else if (roll < 9) {
                    list = RegistryEntryList.of(reg.getOrThrow(StructureKeys.RUINED_PORTAL));
                } else {
                    list = RegistryEntryList.of(reg.getOrThrow(StructureKeys.DESERT_PYRAMID));
                }
            } catch (Exception e) { continue; }
            if (list == null) continue;
            Pair<BlockPos, RegistryEntry<Structure>> found;
            try {
                found = ow.getChunkManager().getChunkGenerator().locateStructure(ow, list, origin, 100, false);
            } catch (Exception e) { continue; }
            if (found == null) continue;
            BlockPos at = found.getFirst();
            if (Math.abs(at.getX()) > RANGE + 200 || Math.abs(at.getZ()) > RANGE + 200) continue;

            // hunters and runners start on opposite sides, each 100+ blocks from the structure
            double side = rng.nextDouble() * Math.PI * 2;
            int dx = (int) Math.round(Math.cos(side) * 115), dz = (int) Math.round(Math.sin(side) * 115);
            List<BlockPos> spots = new ArrayList<>();
            for (int i = 0; i < players.size(); i++) {
                BlockPos s = safeSpot(ow, HUNTERS.contains(players.get(i).getUuid())
                        ? at.add(dx, 0, dz) : at.add(-dx, 0, -dz), rng, 6 + i * 2, spots);
                if (s == null) { spots = null; break; }
                spots.add(s);
            }
            if (spots == null) continue;
            for (int i = 0; i < players.size(); i++) {
                BlockPos s = spots.get(i);
                ServerPlayerEntity p = players.get(i);
                p.teleport(ow, s.getX() + 0.5, s.getY(), s.getZ() + 0.5, Set.of(), p.getYaw(), p.getPitch(), true);
            }
            broadcast(server, Text.literal("Teleported to a structure near " + at.getX() + ", " + at.getZ()).formatted(Formatting.AQUA));
            return true;
        }
        return false;
    }

    /** find a standable, dry spot a few blocks away from the structure centre */
    private static BlockPos safeSpot(ServerWorld w, BlockPos center, Random rng, int radius, List<BlockPos> taken) {
        for (int i = 0; i < 40; i++) {
            int x = center.getX() + rng.nextInt(radius * 2 + 1) - radius;
            int z = center.getZ() + rng.nextInt(radius * 2 + 1) - radius;
            w.getChunk(x >> 4, z >> 4); // force-load
            int top = w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos feet = new BlockPos(x, top, z);
            BlockPos below = feet.down();
            BlockState bs = w.getBlockState(below);
            if (!bs.isSolidBlock(w, below)) continue;
            if (!w.getFluidState(feet).isEmpty() || !w.getFluidState(below).isEmpty()) continue;
            if (bs.isOf(Blocks.MAGMA_BLOCK) || bs.isOf(Blocks.CACTUS) || bs.isOf(Blocks.CAMPFIRE) || bs.isOf(Blocks.SOUL_CAMPFIRE)
                || bs.isOf(Blocks.ICE) || bs.isOf(Blocks.POWDER_SNOW)) continue;
            if (!w.getBlockState(feet).isAir() || !w.getBlockState(feet.up()).isAir()) continue;
            boolean dup = false;
            for (BlockPos t : taken) if (t.equals(feet)) dup = true;
            if (dup) continue;
            return feet;
        }
        return null;
    }

    // ------------------------------------------------------------------ helpers
    private static String names(MinecraftServer server, Set<UUID> ids) {
        StringJoiner j = new StringJoiner(", ");
        for (UUID id : ids) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
            j.add(p == null ? "?" : p.getName().getString());
        }
        return j.toString();
    }

    private static void broadcast(MinecraftServer server, Text t) {
        server.getPlayerManager().broadcast(t, false);
    }
}
