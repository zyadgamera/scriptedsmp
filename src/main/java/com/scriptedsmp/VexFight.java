package com.scriptedsmp;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import vexbot.BotSettings;
import vexbot.DifficultyParams;
import vexbot.api.VexBotEvents;
import vexbot.bot.BotManager;
import vexbot.kit.KitManager;

import java.util.Set;

/**
 * The fighting bot is a VexBot (a separate mod that has to be installed next to this one). This class
 * only spawns it, gives it a copy of your inventory, picks its difficulty and tells it when to fight.
 * Everything it does in the fight is VexBot's own AI.
 */
final class VexFight {
    private static final String NAME = "PracticeBot";

    static boolean uses(Practice.Session s) { return s.mode.duel() && !s.npc(); }

    private static String name(Practice.Session s) { return NAME + s.slot; }

    private static boolean has(ServerPlayerEntity p, net.minecraft.item.Item item) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.size(); i++) if (inv.getStack(i).isOf(item)) return true;
        return false;
    }

    /** VexBot's own presets, made a bit fairer below god and quicker with water */
    private static DifficultyParams params(int diff) {
        DifficultyParams d = DifficultyParams.forPreset(switch (diff) {
            case 0 -> BotSettings.Difficulty.EASY;
            case 1 -> BotSettings.Difficulty.MEDIUM;
            case 2 -> BotSettings.Difficulty.EXPERT;
            default -> BotSettings.Difficulty.PERFECT;
        });
        if (diff < 3) {
            d.accuracy = Math.min(d.accuracy, diff == 0 ? 0.3 : diff == 1 ? 0.45 : 0.7);
            d.shieldReactionMs = Math.max(d.shieldReactionMs, diff == 0 ? 900 : diff == 1 ? 600 : 350);
        }
        double water = diff == 0 ? 0.9 : diff == 1 ? 0.45 : diff == 2 ? 0.2 : 0.1;
        d.webDrainDelaySeconds = water;
        d.webEscapeDelaySeconds = water;
        return d;
    }

    /** VexBot's switches, set to match what is actually in the kit */
    private static void settings(ServerPlayerEntity p, Practice.Session s) {
        boolean cart = has(p, Items.TNT_MINECART), web = has(p, Items.COBWEB), pearl = has(p, Items.ENDER_PEARL);
        BotSettings.useCarting = cart;
        BotSettings.useCobwebs = web;
        BotSettings.hitWeb = web && s.diff > 0;
        BotSettings.panicWeb = web && s.diff > 0; // webs itself when it has to get away
        BotSettings.useEnderPearl = pearl;
        BotSettings.pearlChasing = pearl;
        BotSettings.usePearlCatch = pearl && s.diff >= 2;
        BotSettings.useElytraMace = has(p, Items.ELYTRA) && has(p, Items.MACE);
        BotSettings.useElytraSpear = has(p, Items.ELYTRA) && has(p, Items.NETHERITE_SPEAR);
        BotSettings.useBows = has(p, Items.BOW) || has(p, Items.CROSSBOW);
        BotSettings.usePotions = true;
        BotSettings.webEscape = true;
        BotSettings.breakWebs = true;
        BotSettings.retreat = s.diff > 0;
        BotSettings.fastShieldCooldown = false; // an axe disables its shield like anyone's
        BotSettings.autoTarget = false;
        BotSettings.targetPlayers = true;
        BotSettings.targetBots = false;
        BotSettings.targetMobs = false;
        BotSettings.wanderWhenIdle = false;
        BotSettings.pickupLoot = false;
    }

    static void tick(ServerWorld w, Practice.Session s) {
        MinecraftServer server = w.getServer();
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(s.player);
        if (p == null) return;
        String name = name(s);
        ServerPlayerEntity bot = BotManager.resolveTrackedBotPlayer(server, name);
        if (bot == null || bot.isRemoved()) {
            s.bot = null;
            s.engaged = false;
            // wait for the map, then ask VexBot for a player; it joins a few ticks later
            if (!s.lit || s.spawnWait-- > 0) return;
            boolean leaving = BotManager.isTrackedBotName(name); // the old one hasn't gone yet
            s.spawnWait = leaving ? 10 : 60;
            Vec3d at = s.anchor;
            if (!leaving && !BotManager.spawn(server, name, at.x, at.y, at.z, 180, 0, "minecraft:overworld")) {
                Practice.bar(p, "VexBot couldn't spawn the bot: " + BotManager.lastSpawnFailure(), Formatting.RED);
            }
            return;
        }
        if (s.bot != bot) { s.bot = bot; s.dressed = false; }
        boolean fighting = s.layout == 0 && s.resetIn == 0 && !s.done;
        if (!s.dressed && s.layout == 0) dress(w, s, p, bot);

        if (!fighting || !s.dressed) {
            if (s.engaged) { BotManager.clearAttackTarget(name); s.engaged = false; }
            if (bot.squaredDistanceTo(s.anchor) > 1) Practice.placeBot(s);
            bot.setHealth(bot.getMaxHealth());
            return;
        }
        if (!s.engaged || s.age % 40 == 0) {
            BotManager.setAttackTarget(name, p.getGameProfile().name());
            s.engaged = true;
        }

        Vec3d here = new Vec3d(bot.getX(), bot.getY(), bot.getZ());
        double fx = here.x - s.center.getX(), fz = here.z - s.center.getZ();
        if (s.mode == Practice.Mode.SUMO) {
            if (here.y < Practice.FLOOR - 3) { Practice.ringOut(p, w, s); return; }
        } else if (here.y < Practice.FLOOR - 14 || Math.max(Math.abs(fx), Math.abs(fz)) > s.arena + 8) Practice.placeBot(s);
        if (s.mode == Practice.Mode.UHC) { // no natural regeneration for either side
            bot.getHungerManager().setFoodLevel(17);
            bot.getHungerManager().setSaturationLevel(0);
        }
        tridentStab(s, p, bot);
        if (s.mode == Practice.Mode.CREEPER && s.age % (110 - s.diff * 20) == 0) creeper(w, bot, p);
    }

    /** the bot gets a copy of your inventory, slot for slot, with the same counts */
    private static void dress(ServerWorld w, Practice.Session s, ServerPlayerEntity p, ServerPlayerEntity bot) {
        ItemStack[] kit = new ItemStack[41];
        for (int i = 0; i < 41; i++) kit[i] = p.getInventory().getStack(i).copy();
        bot.changeGameMode(GameMode.SURVIVAL);
        bot.clearStatusEffects();
        KitManager.apply(bot, kit);
        bot.addCommandTag(Practice.TAG);
        BotSettings.botDifficulties.put(name(s), params(s.diff));
        settings(p, s);
        Twists.apply(bot, s.twist);
        bot.setHealth(bot.getMaxHealth());
        bot.setAbsorptionAmount(0);
        bot.getHungerManager().setFoodLevel(20);
        bot.getHungerManager().setSaturationLevel(5);
        bot.extinguish();
        Practice.placeBot(s);
        s.dressed = true;
    }

    /** VexBot only melees with swords, axes, maces and spears, so a trident-only kit needs help */
    private static void tridentStab(Practice.Session s, ServerPlayerEntity p, ServerPlayerEntity bot) {
        if (s.age % (18 - s.diff * 2) != 0 || bot.distanceTo(p) > 3 || bot.isUsingItem() || !bot.canSee(p)) return;
        var inv = bot.getInventory();
        int trident = -1;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack item = inv.getStack(i);
            if (item.isIn(ItemTags.SWORDS) || item.isIn(ItemTags.AXES) || item.isOf(Items.MACE)) return;
            if (i < 9 && trident < 0 && item.isOf(Items.TRIDENT)) trident = i;
        }
        if (trident < 0) return;
        inv.setSelectedSlot(trident);
        bot.attack(p);
        bot.swingHand(Hand.MAIN_HAND, true);
    }

    static void init() {
        // the normal way a death is stopped is in Practice; this catches any death that gets past it
        VexBotEvents.registerDeathListener((dead, killer) -> {
            for (Practice.Session s : Practice.allSessions()) {
                if (s.bot != dead) continue;
                dead.getInventory().clear(); // nothing to drop
                botDied(s);
                s.spawnWait = 20;
            }
        });
    }

    /** VexBot doesn't know creeper pvp, so throwing the eggs is done here */
    private static void creeper(ServerWorld w, ServerPlayerEntity bot, ServerPlayerEntity p) {
        if (bot.squaredDistanceTo(p) > 144) return;
        var inv = bot.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack egg = inv.getStack(i);
            if (!egg.isOf(Items.CREEPER_SPAWN_EGG)) continue;
            Vec3d to = new Vec3d(p.getX() - bot.getX(), 0, p.getZ() - bot.getZ()).normalize().multiply(2);
            BlockPos at = BlockPos.ofFloored(bot.getX() + to.x, bot.getY(), bot.getZ() + to.z);
            if (EntityType.CREEPER.spawn(w, at, SpawnReason.MOB_SUMMONED) == null) return;
            egg.decrement(1);
            bot.swingHand(Hand.MAIN_HAND, true);
            w.playSound(null, at, SoundEvents.ENTITY_CREEPER_PRIMED, net.minecraft.sound.SoundCategory.HOSTILE, 1, 1);
            return;
        }
    }

    /** you beat it */
    static void botDied(Practice.Session s) {
        ServerPlayerEntity bot = (ServerPlayerEntity) s.bot;
        bot.setHealth(bot.getMaxHealth());
        bot.clearStatusEffects();
        bot.extinguish();
        ServerPlayerEntity p = bot.getEntityWorld().getServer().getPlayerManager().getPlayer(s.player);
        if (p == null || s.resetIn > 0) return;
        s.wins++;
        s.streak++;
        Practice.record(p, s, s.streak);
        Practice.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f);
        Practice.bar(p, "Round won!   You " + s.wins + " - " + s.losses + " Bot", Formatting.GREEN);
        if (Practice.setting(p.getUuid(), "free")) s.dressed = false; // endless: refill and go again
        else s.resetIn = 40;
    }

    static void remove(MinecraftServer server, Practice.Session s) {
        String name = name(s);
        BotManager.clearAttackTarget(name);
        BotSettings.botDifficulties.remove(name);
        ServerPlayerEntity bot = BotManager.resolveTrackedBotPlayer(server, name);
        if (bot != null) bot.getInventory().clear(); // nothing to drop
        if (BotManager.isTrackedBotName(name)) BotManager.kill(server, name);
        s.bot = null;
        s.engaged = false;
    }

    /** VexBot brings its bots back after a restart; ours should not outlive their session */
    static void sweepStrays(MinecraftServer server) {
        for (String name : Set.copyOf(BotManager.getBotNames())) {
            if (!name.startsWith(NAME)) continue;
            if (Practice.allSessions().stream().noneMatch(s -> name(s).equals(name))) BotManager.kill(server, name);
        }
    }
}
