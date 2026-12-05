package vexbot.settings;

import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.class_2168;
import net.minecraft.class_2172;
import vexbot.i18n.VexText;
import vexbot.perf.LagMinimizer;
import vexbot.team.TeamManager;
import vexbot.util.NameTagColour;
import vexbot.util.NameTagPainter;

public final class SettingsCli {
   private static final List<SettingsCli.SettingDef> SETTINGS = withTechniques(
      List.of(
         def(
            "riptideanywhere",
            new String[]{"riptide_anywhere", "dryriptide", "riptide"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.riptideAnywhere()),
            (s, v) -> s.setRiptideAnywhere(parseBool(v, s.riptideAnywhere())),
            null,
            "Riptide without rain/water (Trident Mace on dry ground)"
         ),
         def(
            "equiparmor",
            new String[]{"equip_armor", "armor"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.equipArmor()),
            (s, v) -> s.setEquipArmor(parseBool(v, s.equipArmor())),
            null,
            "Auto-equip better armour from inventory"
         ),
         def(
            "revengemode",
            new String[]{"revenge", "revenge_mode"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.revengeMode()),
            (s, v) -> s.setRevengeMode(parseBool(v, s.revengeMode())),
            null,
            "Retaliate when a player hits the bot"
         ),
         def(
            "bunnyhop",
            new String[]{"bunny_hop", "bhop"},
            SettingsCli.Kind.ENUM,
            s -> s.bunnyHopMode().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setBunnyHopMode(parseEnum(v, vexbot.BotSettings.BunnyHopMode.class, "bunnyhop")),
            enumNames(vexbot.BotSettings.BunnyHopMode.class),
            "Sprint-jump: off, on, smart"
         ),
         def(
            "retreat",
            new String[]{"retreattoheal", "heal"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.retreat()),
            (s, v) -> s.setRetreat(parseBool(v, s.retreat())),
            null,
            "Flee combat to eat when HP is low"
         ),
         def(
            "retreattohealthreshold",
            new String[]{"healthreshold", "retreathearts", "healhearts"},
            SettingsCli.Kind.NUMBER,
            s -> hearts(s.retreatHealthHearts()),
            (s, v) -> s.setRetreatHealthHearts(parseHearts(v)),
            null,
            "Hearts left at which the bot retreats to heal (0.5–10, default 4)"
         ),
         def("targetplayers", new String[]{"target_players", "players"}, SettingsCli.Kind.BOOL, s -> onOff(s.targetPlayers()), (s, v) -> {
            s.setTargetPlayers(parseBool(v, s.targetPlayers()));
            s.reconcileAutoTarget();
         }, null, "Auto-target includes real players"),
         def("autotarget", new String[]{"auto_target"}, SettingsCli.Kind.BOOL, s -> onOff(s.autoTarget()), (s, v) -> {
            boolean next = parseBool(v, s.autoTarget());
            if (next && !s.targetPlayers() && !s.targetBots() && !s.targetMobs()) {
               throw new IllegalArgumentException("Enable targetplayers, targetbots, or targetmobs first.");
            } else {
               s.setAutoTarget(next);
            }
         }, null, "Hunt automatically when no team directive"),
         def("targetbots", new String[]{"target_bots", "bots"}, SettingsCli.Kind.BOOL, s -> onOff(s.targetBots()), (s, v) -> {
            s.setTargetBots(parseBool(v, s.targetBots()));
            s.reconcileAutoTarget();
         }, null, "Auto-target includes other VexBots"),
         def("targetmobs", new String[]{"target_mobs", "mobs"}, SettingsCli.Kind.BOOL, s -> onOff(s.targetMobs()), (s, v) -> {
            s.setTargetMobs(parseBool(v, s.targetMobs()));
            s.reconcileAutoTarget();
         }, null, "Auto-target includes hostile mobs"),
         def(
            "usepotions",
            new String[]{"potions", "use_potions"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.usePotions()),
            (s, v) -> s.setUsePotions(parseBool(v, s.usePotions())),
            null,
            "Pot up, re-pot, splash heal when low"
         ),
         def(
            "carting",
            new String[]{"usecarting", "use_carting", "tntcarting"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useCarting()),
            (s, v) -> s.setUseCarting(parseBool(v, s.useCarting())),
            null,
            "TNT minecart PvP when items are available"
         ),
         def(
            "stats",
            new String[]{"telemetry", "livestats"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.statsEnabled()),
            (s, v) -> s.setStatsEnabled(parseBool(v, s.statsEnabled())),
            null,
            "Anonymous usage stats for the public VexBot stats page (mods.icondice.org/vexbot/stats): bots online, kills, deaths, damage, blocks, armour, totems, teams, command and add-on names, the most-used bot names. Never player names, UUIDs, IPs, coordinates or chat. Global, ON by default"
         ),
         def(
            "attackrange",
            new String[]{"attack_range", "reach", "meleerange", "melee_range"},
            SettingsCli.Kind.NUMBER,
            s -> String.format(Locale.ROOT, "%.2f", s.attackRange()) + (Math.abs(s.attackRange() - 3.0) < 1.0E-6 ? " (vanilla)" : ""),
            (s, v) -> s.setAttackRange(parseAttackRange(v)),
            null,
            "Melee reach in blocks (1.0–6.0, default 3.0 = vanilla; \"default\" resets it)",
            "1.0–6.0 (blocks), or \"default\""
         ),
         def(
            "bridgemode",
            new String[]{"bridge_mode", "bridge", "bridging"},
            SettingsCli.Kind.ENUM,
            s -> s.bridgeMode().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setBridgeMode(parseBridgeMode(v)),
            new String[]{"ninja", "god", "moonwalk"},
            "How bots bridge a gap: ninja (crouch backwards, safest), god (sprint forwards, fast), moonwalk (sideways)"
         ),
         def(
            "wander",
            new String[]{"wanderwhenidle", "wander_when_idle"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.wanderWhenIdle()),
            (s, v) -> s.setWanderWhenIdle(parseBool(v, s.wanderWhenIdle())),
            null,
            "Idle bots live within 10 blocks of where they started: stroll, visit beds, crafting tables and chests, go into houses and stand around in groups. /vexbot wander <bot> <radius> gives a bot its own area"
         ),
         def(
            "ignorecreative",
            new String[]{"ignore_creative", "creative"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.ignoreCreative()),
            (s, v) -> s.setIgnoreCreative(parseBool(v, s.ignoreCreative())),
            null,
            "Do not attack creative-mode players"
         ),
         def(
            "gamelogs",
            new String[]{"gamelog", "logs", "logging", "loglevel", "log_level"},
            SettingsCli.Kind.ENUM,
            s -> s.gameLogs().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setGameLogs(parseGameLogs(v, s.gameLogs())),
            new String[]{"detailed", "brief", "simple"},
            "How much VexBot writes to the server log: detailed (the play-by-play — every step of a regear, a status line per bot every 5s), brief (one line per thing that actually happens — the default), simple (warnings and errors only). Warnings and errors always show, whatever this is set to (GLOBAL)"
         ),
         def(
            "botdontleave",
            new String[]{"dontleave", "keepbots", "persistbots", "botspersist"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.botDontLeave()),
            (s, v) -> s.setBotDontLeave(parseBool(v, s.botDontLeave())),
            null,
            "Bots survive a world restart — gear, position and health are saved on exit and restored on the next start (GLOBAL, applies to every bot)"
         ),
         def(
            "botadvancements",
            new String[]{"bot_advancements", "advancements"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.botAdvancements()),
            (s, v) -> s.setBotAdvancements(parseBool(v, s.botAdvancements())),
            null,
            "Bots earn advancements like players (GLOBAL). Default OFF: each bot item swap re-checked ~1,300 advancement criteria — a big share of the server tick with many bots"
         ),
         def(
            "lagminimizer",
            new String[]{"lag_minimizer", "lagminimiser", "antilag", "lagreducer"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.lagMinimizer()),
            (s, v) -> s.setLagMinimizer(parseBool(v, s.lagMinimizer())),
            null,
            "Lag Minimizer (GLOBAL). Always on: when VexBot is lagging the server, bots that no player is fighting or watching think less often, so your own fights stay smooth. Does nothing while the server keeps up"
         ),
         def(
            "botlocatorbar",
            new String[]{"locatorbar", "botwaypoints", "locator", "botsonlocatorbar"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.botLocatorBar()),
            (s, v) -> s.setBotLocatorBar(parseBool(v, s.botLocatorBar())),
            null,
            "Bots show on players' locator bars (GLOBAL). Default OFF: a crowd of bots fills the bar and their waypoint updates are the biggest share of what a player near bots is sent"
         ),
         def(
            "botspawnmobs",
            new String[]{"bot_spawn_mobs", "botsspawnmobs", "botmobspawning"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.botSpawnMobs()),
            (s, v) -> s.setBotSpawnMobs(parseBool(v, s.botSpawnMobs())),
            null,
            "Mobs spawn around bots like around players (GLOBAL, default ON — bots keep mob farms running). OFF = only real players make mobs spawn: much cheaper with many bots"
         ),
         def(
            "witherdeatheffect",
            new String[]{"wither_death_effect", "witherdeath", "deathsound", "witherdeathsound"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.witherDeathEffect()),
            (s, v) -> s.setWitherDeathEffect(parseBool(v, s.witherDeathEffect())),
            null,
            "Play the wither 'released' roar when any player dies, bot or human (GLOBAL, default OFF). Uses vanilla's own wither sound, so nothing is needed on the client. Every player online hears it, in every dimension — the Nether and the End hear an Overworld death. A mass kill plays it once, not once a bot"
         ),
         def(
            "botsimulationdistance",
            new String[]{"bot_simulation_distance", "botsimdistance", "botsimdist", "botchunkradius"},
            SettingsCli.Kind.NUMBER,
            s -> s.botSimulationDistance() == 0 ? "0 (server's)" : s.botSimulationDistance() + " chunks",
            (s, v) -> s.setBotSimulationDistance((int)Math.round(parseRange(v, 0.0, 32.0, "botsimulationdistance", "chunks"))),
            null,
            "How many chunks around each bot keep ticking (GLOBAL, default 4; real players keep the server's simulation distance). Lower = much cheaper with many bots, most of all spread-out ones. §e0§r = the server's distance",
            "0–32 (chunks)"
         ),
         def(
            "spawnspertick",
            new String[]{"spawns_per_tick", "spawnrate", "spawn_rate", "massspawnrate"},
            SettingsCli.Kind.NUMBER,
            s -> s.spawnsPerTick() == 0 ? "0 (automatic)" : s.spawnsPerTick() + " a tick",
            (s, v) -> s.setSpawnsPerTick((int)Math.round(parseRange(v, 0.0, 20.0, "spawnspertick", "a tick"))),
            null,
            "How many bots a mass spawn puts into the world per tick (GLOBAL, default 0 = automatic). Placing a bot is the expensive half of a join, so this is what decides whether a big wave arrives smoothly or as one lag spike. §e0§r = start at 3 a tick (1000 bots in about 17s) and follow the server's tick time up or down; pin a number to override that",
            "0–20 (bots a tick)"
         ),
         def(
            "enderpearl",
            new String[]{"useenderpearl", "use_ender_pearl", "pearl"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useEnderPearl()),
            (s, v) -> s.setUseEnderPearl(parseBool(v, s.useEnderPearl())),
            null,
            "Pearl away instead of retreating on foot when low HP"
         ),
         def(
            "pearlchasing",
            new String[]{"pearlchase", "chasepearl", "offensivepearl"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.pearlChasing()),
            (s, v) -> s.setPearlChasing(parseBool(v, s.pearlChasing())),
            null,
            "Pearl toward the target to close distance (pearl chasing)"
         ),
         def(
            "botleaveondeath",
            new String[]{"leaveondeath", "leaveonkill", "removeondeath", "kickondeath"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.botLeaveOnDeath()),
            (s, v) -> s.setBotLeaveOnDeath(parseBool(v, s.botLeaveOnDeath())),
            null,
            "Bot disconnects when killed (off = it respawns and keeps playing)"
         ),
         def(
            "kitpotiondosplash",
            new String[]{"kitpotionsplash", "splashkit", "kitsplash"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.kitPotionDoSplash()),
            (s, v) -> s.setKitPotionDoSplash(parseBool(v, s.kitPotionDoSplash())),
            null,
            "Throw Kit Potions as splashes — everyone in range gets the kit (off = right-click restocks you)"
         ),
         def(
            "gotomining",
            new String[]{"gotomine", "gotodig", "marchmining"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.gotoMining()),
            (s, v) -> s.setGotoMining(parseBool(v, s.gotoMining())),
            null,
            "/vexbot goto and team goto mine through blocks in the way (off = walk, climb and swim only)"
         ),
         def(
            "advancedspawn",
            new String[]{"kitspawn", "spawnwithkit", "advspawn"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.advancedSpawn()),
            (s, v) -> s.setAdvancedSpawn(parseBool(v, s.advancedSpawn())),
            null,
            "Enable /vexbot spawn <name> <pos> <kit> and /vexbot team <team> massspawn <amount> <kit|randomgear>"
         ),
         def(
            "silent",
            new String[]{"silentcommands", "quiet", "nomessages"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.silentCommands()),
            (s, v) -> s.setSilentCommands(parseBool(v, s.silentCommands())),
            null,
            "Suppress VexBot command confirmation messages, and the §ejoined the game§r line when a bot joins (a mass spawn no longer buries chat). Players are unaffected"
         ),
         def(
            "orbitalstrike",
            new String[]{"orbital", "osc", "orbitalstrikecannon"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useOrbitalStrike()),
            (s, v) -> s.setUseOrbitalStrike(parseBool(v, s.useOrbitalStrike())),
            null,
            "§cVERY DESTRUCTIVE§r — bots FIRE an Orbital Strike Cannon rod if their kit has one. Works with both OSC datapacks (Stepan1411's, and Orbital Strike Cannon Datapack & Mod: Nuke, Stab, Law-Nuke, Wither Nuke, Arrow Shot, Wolf Rod). Nukes are fired from 32+ blocks and the bot runs from the strike"
         ),
         def(
            "buildup",
            new String[]{"scaffold", "scaffolding", "towerup"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useScaffolding()),
            (s, v) -> s.setUseScaffolding(parseBool(v, s.useScaffolding())),
            null,
            "Bots build to elevated targets that built/flew up (never to wind-charge launches)"
         ),
         def(
            "nametagcolour",
            new String[]{"nametagcolor", "namecolour", "namecolor", "tagcolour", "tagcolor"},
            SettingsCli.Kind.ENUM,
            s -> s.nameTagColour(),
            (s, v) -> s.setNameTagColour(NameTagColour.parse(v)),
            NameTagColour.suggestions(),
            "Colour of the floating nametag: a colour name (red, teal, crimson, lavender …) or none"
         ),
         def(
            "pearlcatchtype",
            new String[]{"pearlcatch_type", "pearltype", "catchtype"},
            SettingsCli.Kind.ENUM,
            s -> s.pearlCatchType().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setPearlCatchType(parsePearlCatchType(v)),
            new String[]{"smart", "standard", "higher", "instant", "angle"},
            "Which pearl catch the bot does. §esmart§r is the default and picking anything else is NOT RECOMMENDED — smart chooses per situation and will beat a fixed choice: right on top of you and grounded it uses standard, far out it uses angle and hands the descent to the spear dash, and the rest of the time it uses higher for the most height. The fixed ones: standard = straight up, pearl then charge. higher = charge its own feet first, then throw at the PEAK of that launch. instant = charge in the offhand, both throws back to back, for finishing someone low. angle = aim at them instead of straight up, landing out over them. Wall catches are automatic in all of them"
         ),
         def(
            "chorusescape",
            new String[]{"chorus", "chorusfruit", "chorusteleport"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.chorusEscape()),
            (s, v) -> s.setChorusEscape(parseBool(v, s.chorusEscape())),
            null,
            "Bots trapped in a cobweb and boxed in eat a chorus fruit (if they have one) to teleport out"
         ),
         def(
            "fireescape",
            new String[]{"firebucket", "escapefire", "lavaescape", "waterdouse"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.fireEscape()),
            (s, v) -> s.setFireEscape(parseBool(v, s.fireEscape())),
            null,
            "Burning bots with no Fire Resistance water-bucket their own feet to douse, then take the water back (default off)"
         ),
         def(
            "enderchestregear",
            new String[]{"enderregear", "ender_chest_regear", "echestregear"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.enderChestRegear()),
            (s, v) -> s.setEnderChestRegear(parseBool(v, s.enderChestRegear())),
            null,
            "Regear out of the ENDER CHEST, the way it is done on an SMP: pearl away, put the chest down beside itself, take the shulker out, restock from it, put the shulker back and take the chest with it. It waits for room before opening anything and breaks off if the opponent closes in. Needs an ender chest in the bag and a useful shulker inside it. Default ON"
         ),
         def(
            "shulkersteal",
            new String[]{"stealshulker", "shulker_steal", "raidshulker"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.shulkerSteal()),
            (s, v) -> s.setShulkerSteal(parseBool(v, s.shulkerSteal())),
            null,
            "Bots mine an opponent's placed shulker box mid-resupply and take the drop"
         ),
         def(
            "webescape",
            new String[]{"web_escape", "cobwebescape", "escapecobwebs"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.webEscape()),
            (s, v) -> s.setWebEscape(parseBool(v, s.webEscape())),
            null,
            "Webbed bots escape: water bucket first, then ender pearl, then mining (head-only webs pearl out)"
         ),
         def(
            "waterbucketclutch",
            new String[]{"waterbucketcluch", "water_bucket_clutch", "mlgclutch", "waterclutch"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.waterBucketClutch()),
            (s, v) -> s.setWaterBucketClutch(parseBool(v, s.waterBucketClutch())),
            null,
            "Falling bots do a water-bucket MLG clutch to negate fall damage (difficulty 'clutch' sets the success rate)"
         ),
         def(
            "usebows",
            new String[]{"bows", "usebow", "bowing"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useBows()),
            (s, v) -> s.setUseBows(parseBool(v, s.useBows())),
            null,
            "Bot may bow/crossbow a FAR target instead of chasing (cart PvP flame-bow unaffected)"
         ),
         def(
            "cartdoctrine",
            new String[]{"cart_doctrine", "cartrule", "cartplay"},
            SettingsCli.Kind.ENUM,
            s -> s.cartDoctrine().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setCartDoctrine(parseEnum(v, vexbot.BotSettings.CartDoctrine.class, "cartdoctrine")),
            enumNames(vexbot.BotSettings.CartDoctrine.class),
            "How the bot decides WHEN to cart. §erelentless§r (default) carts whenever the cooldown is up — the long-standing behaviour. Every cart TECHNIQUE (block cart, offhand cart, distance-scaled insta-cart, arrow-miss recovery, two-crossbow chains) runs in both modes. §eguide§r adds expert cart DOCTRINE on top: melee is the primary weapon and carts open a health gap or take the kill — it will not cart from sword range with no HP lead, leaves an exchange at 7 hearts, and keeps a wider self-blast distance as its health falls"
         ),
         def(
            "healing",
            new String[]{"healingmode", "healing_mode", "healstyle"},
            SettingsCli.Kind.ENUM,
            s -> s.healingMode().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setHealingMode(parseEnum(v, vexbot.BotSettings.HealingMode.class, "healing")),
            enumNames(vexbot.BotSettings.HealingMode.class),
            "How a bot heals under pressure. §eadvanced§r (default) BUYS the gap first: a short 10-12 block pearl, or a web on the opponent, or a knockback hit to shove them off — then eats. §eold§r is the long-standing behaviour: break off and run to eat, which hands the opponent a free window"
         ),
         def(
            "offhand",
            new String[]{"prefer", "offhandpref", "offhand_preference"},
            SettingsCli.Kind.ENUM,
            s -> s.offhandPreference().name().toLowerCase(Locale.ROOT),
            (s, v) -> s.setOffhandPreference(parseEnum(v, vexbot.BotSettings.OffhandPreference.class, "offhand")),
            enumNames(vexbot.BotSettings.OffhandPreference.class),
            "What the bot keeps in its off-hand. §eauto§r (default) is the old kit-dependent rule — a pure-sword bot shields while healthy and totems low down, every other kit totems always — which is why the off-hand looked inconsistent as gear changed. §etotem§r and §eshield§r are explicit and ignore the kit; §eshield§r still swaps to a totem at §eoffhandtotemhearts§r (default 4 hearts)"
         ),
         def(
            "offhandtotemhearts",
            new String[]{"offhand_totem_hearts", "totemhearts"},
            SettingsCli.Kind.NUMBER,
            s -> hearts(s.offhandTotemHearts()),
            (s, v) -> s.setOffhandTotemHearts(parseHearts(v)),
            null,
            "Health, in HEARTS, at which an explicit §eshield§r off-hand preference gives way to a totem. Ignored under §eauto§r and §etotem§r"
         ),
         def(
            "strafeincombo",
            new String[]{"strafe_in_combo", "combostrafe"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.strafeInCombo()),
            (s, v) -> s.setStrafeInCombo(parseBool(v, s.strafeInCombo())),
            null,
            "Keep strafing while comboing instead of standing square to the target. Realism — a human never stops moving mid-combo. Default ON"
         ),
         def(
            "buildupminheight",
            new String[]{"buildup_min_height", "towerminheight", "buildupheight"},
            SettingsCli.Kind.NUMBER,
            s -> String.valueOf(s.buildUpMinHeight()),
            (s, v) -> s.setBuildUpMinHeight(parseRange(v, 1.0, 32.0, "buildupminheight", "blocks")),
            null,
            "How far ABOVE the bot a target must be before buildup towers at it (1-32, default 4). Lower it and bots tower at someone standing on a single block",
            "1–32 (blocks)"
         ),
         def(
            "botping",
            new String[]{"bot_ping", "bot-ping", "ping", "latency"},
            SettingsCli.Kind.NUMBER,
            s -> s.botPing() + " ms",
            (s, v) -> s.setBotPing((int)Math.round(parseRange(v, 0.0, 5000.0, "botping", "ms"))),
            null,
            "The ping bots show in the tab list, in milliseconds (0-5000, default 0). Only what the tab list shows - the bots do not play any slower",
            "0–5000 (ms)"
         ),
         def(
            "placeblocksmoving",
            new String[]{"place_blocks_moving", "placeblockswhilemoving", "jumpplace", "blockhop"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.placeBlocksMoving()),
            (s, v) -> s.setPlaceBlocksMoving(parseBool(v, s.placeBlocksMoving())),
            null,
            "On a long run to its target (over 20 blocks) the bot sprint-jumps and places a block where each jump lands, lands on it and jumps off it — until it is 7 blocks away. Uses ordinary building blocks, never obsidian, anchors or glowstone. Default OFF"
         ),
         def(
            "chasespread",
            new String[]{"chase_spread", "spread"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.chaseSpread()),
            (s, v) -> s.setChaseSpread(parseBool(v, s.chaseSpread())),
            null,
            "Bots running in on the same target spread out side by side instead of one clump — about 2 blocks apart from 17 blocks out, closing up by 7 blocks so the fight itself is unchanged. Default ON"
         ),
         def(
            "macetotem",
            new String[]{"mace_totem", "macetotemguard", "totemonmacedive", "maceland"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.maceTotem()),
            (s, v) -> s.setMaceTotem(parseBool(v, s.maceTotem())),
            null,
            "When someone is about to land on the bot with a mace (elytra mace, wind charge drop, a fall) and its offhand has no totem, it holds a totem in its main hand until they land. A totem already in the offhand needs nothing. Default ON"
         ),
         def(
            "speednojump",
            new String[]{"speed_no_jump", "speed2nojump", "nojumpspeed", "speednohop"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.speedNoJump()),
            (s, v) -> s.setSpeedNoJump(parseBool(v, s.speedNoJump())),
            null,
            "Bots with Speed II or higher run instead of sprint-jumping while chasing or following: at that speed a sprint is faster than a sprint-jump. Jumps over blocks, crits and jump resets still happen. Default ON"
         ),
         def(
            "doblockexplosion",
            new String[]{"do_block_explosion", "blockexplosion", "blockexplosions", "explosionblockdamage"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.doBlockExplosion()),
            (s, v) -> s.setDoBlockExplosion(parseBool(v, s.doBlockExplosion())),
            null,
            "Whether explosions someone sets off break blocks: end crystals, respawn anchors, beds and TNT. Off = they still hurt, but no block breaks and no fire. The global setting covers every real player and bot NOT on a team; a team's own setting covers its members. Default ON"
         ),
         def(
            "lootpackradius",
            new String[]{"loot_pack_radius", "shulkerloot", "packloot"},
            SettingsCli.Kind.NUMBER,
            s -> String.valueOf(s.lootPackRadius()),
            (s, v) -> s.setLootPackRadius(parseRange(v, 0.0, 256.0, "lootpackradius", "blocks")),
            null,
            "How far around itself a bot must see NO enemy before it packs surplus loot into an empty shulker box instead of dropping it (0-256, default 100). §e0§r turns the packing off",
            "0–256 (blocks)"
         ),
         def(
            "pickuploot",
            new String[]{"pickup_loot", "lootpickup", "takeloot", "pickup"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.pickupLoot()),
            (s, v) -> s.setPickupLoot(parseBool(v, s.pickupLoot())),
            null,
            "Bots pick items up off the ground: FFA loot runs, kill-drop hoovering, walking to a better dropped armour piece, and plain walk-over pickup. Turn it OFF and a bot takes nothing off the floor — it will not eat the items you dropped. Default ON"
         ),
         def(
            "hitweb",
            new String[]{"hit_web", "knockbackweb", "webhit"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.hitWeb()),
            (s, v) -> s.setHitWeb(parseBool(v, s.hitWeb())),
            null,
            "When webbing, 50% chance to KNOCKBACK-hit the opponent then place the web where they'll land (instead of a normal web)"
         ),
         def(
            "panicweb",
            new String[]{"panic_web", "panicwebbing", "retreatweb"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.panicWeb()),
            (s, v) -> s.setPanicWeb(parseBool(v, s.panicWeb())),
            null,
            "Panic webbing: a low-health bot backing off to heal webs whoever chases it within 8 blocks, about once a second, and keeps running. Needs cobwebs and usecobwebs on. Default OFF"
         ),
         def(
            "riptidechase",
            new String[]{"riptide_chase", "tridentchase"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.riptideChase()),
            (s, v) -> s.setRiptideChase(parseBool(v, s.riptideChase())),
            null,
            "A bot with a Riptide trident launches itself after a target running away, chaining launches in rain (needs rain, water or riptideanywhere). Default ON"
         ),
         def(
            "voicelines",
            new String[]{"voice_lines", "voicelines", "botchat", "taunts"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.voiceLines()),
            (s, v) -> s.setVoiceLines(parseBool(v, s.voiceLines())),
            null,
            "Bots play your audio clips when things happen (spawn, fight, kill, death, totem pop, heal). Put .ogg files in the vexbot_voicelines folder, then /vexbot voicelines reload. Default OFF"
         ),
         def(
            "voicelinedistance",
            new String[]{"voice_line_distance", "voicedistance", "voicelinerange"},
            SettingsCli.Kind.NUMBER,
            s -> s.voiceLineDistance() + " blocks",
            (s, v) -> s.setVoiceLineDistance((int)Math.round(parseRange(v, 4.0, 256.0, "voicelinedistance", "blocks"))),
            null,
            "How far away players hear a bot's voice lines (GLOBAL, default 48)",
            "4–256 (blocks)"
         ),
         def(
            "voicelinevolume",
            new String[]{"voice_line_volume", "voicevolume"},
            SettingsCli.Kind.PERCENT,
            s -> s.voiceLineVolume() + "%",
            (s, v) -> s.setVoiceLineVolume(parsePercent(v)),
            null,
            "How loud bots' voice lines are (GLOBAL, 0–100%, default 100%)"
         ),
         def(
            "vexnav",
            new String[]{"vex_nav", "fieldnav", "navengine"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.vexNav()),
            (s, v) -> s.setVexNav(parseBool(v, s.vexNav())),
            null,
            "VexNav pathfinding: when the straight line is blocked, bots (chasing, walking, goto) route round walls, lava, webs and drops, through doors, up ladders and vines, across gaps and through water, from shared maps built on their own CPU core. Aerial mode: an elytra bot flying in to a far target routes around what blocks the straight line. Close-range fighting is untouched. Wandering and goto always use it. Default ON"
         ),
         def(
            "fastshield",
            new String[]{"fastshieldcooldown", "fast_shield_cooldown", "shieldcd"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.fastShieldCooldown()),
            (s, v) -> s.setFastShieldCooldown(parseBool(v, s.fastShieldCooldown())),
            null,
            "Shield disable cooldown 2.5s instead of 5s"
         ),
         def(
            "shieldcooldown",
            new String[]{"shield_cooldown", "sheildcooldown", "shieldcooldownseconds", "shielddisable"},
            SettingsCli.Kind.NUMBER,
            s -> s.shieldCooldown() < 0.0 ? "default" : fmt(s.shieldCooldown()) + " s",
            (s, v) -> s.setShieldCooldown(parseShieldCooldown(v)),
            null,
            "How many seconds a shield stays down after an axe (or any shield-breaking hit) disables it (0-60). 0 = the shield comes straight back up. Default = the weapon's own time (5s for an axe, 2.5s with fastshield on). Applies to bots and players",
            "0–60 (seconds) or default"
         ),
         def(
            "speardash",
            new String[]{"use_spear_dash", "spear"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useSpearDash()),
            (s, v) -> s.setUseSpearDash(parseBool(v, s.useSpearDash())),
            null,
            "Horizontal spear dash at wind-charge apex"
         ),
         def(
            "backstab",
            new String[]{"backstabbing", "back_stab"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useBackstab()),
            (s, v) -> s.setUseBackstab(parseBool(v, s.useBackstab())),
            null,
            "Beat a raised shield by getting BEHIND it instead of stunning it: spear-dash past the target, turn 180° and mace their back. The easier answer to a shield. Turning this ON turns stunslam OFF — they are alternatives, and a bot cannot commit to both"
         ),
         def(
            "stunslam",
            new String[]{"stun_slam", "stun"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useStunSlam()),
            (s, v) -> s.setUseStunSlam(parseBool(v, s.useStunSlam())),
            null,
            "Axe-disable a raised shield, then smash through it. Turning this ON turns backstab OFF — they are alternatives"
         ),
         def(
            "stunslamchance",
            new String[]{"stun_slam_chance", "stunslampercent", "stun_slam_percent"},
            SettingsCli.Kind.PERCENT,
            s -> s.stunSlamChance() + "%",
            (s, v) -> s.setStunSlamChance(parsePercent(v)),
            null,
            "Stun slam attempt chance (0–100%) when stun slam is enabled"
         ),
         def(
            "webdrain",
            new String[]{"web_drain", "drain"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useWebDrain()),
            (s, v) -> s.setUseWebDrain(parseBool(v, s.useWebDrain())),
            null,
            "Scoop a webbed target's escape water with an empty bucket"
         ),
         def(
            "webdrainchance",
            new String[]{"web_drain_chance", "webdrainpercent", "web_drain_percent"},
            SettingsCli.Kind.PERCENT,
            s -> s.webDrainChance() + "%",
            (s, v) -> s.setWebDrainChance(parsePercent(v)),
            null,
            "Web drain chance (0–100%) per opportunity when web drain is enabled"
         ),
         def(
            "jumpresetchance",
            new String[]{"jump_reset_chance", "jumpreset", "jump_reset"},
            SettingsCli.Kind.PERCENT,
            s -> s.jumpResetChance() + "%",
            (s, v) -> s.setJumpResetChance(parsePercent(v)),
            null,
            "Jump-reset chance (0–100%): jump before the opponent's hit to cut knockback taken"
         ),
         def(
            "counterstunchance",
            new String[]{"counter_stun_chance", "counterstun", "counter_stun"},
            SettingsCli.Kind.PERCENT,
            s -> s.counterStunChance() + "%",
            (s, v) -> s.setCounterStunChance(parsePercent(v)),
            null,
            "Counter-stun chance (0–100%): fly out (jump + S) of a hard incoming hit"
         ),
         def(
            "shieldmacedive",
            new String[]{"shield_on_mace_dive", "shieldmace", "macedive"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.shieldOnMaceDive()),
            (s, v) -> s.setShieldOnMaceDive(parseBool(v, s.shieldOnMaceDive())),
            null,
            "Raise shield against incoming fall attacks"
         ),
         def(
            "pearlcatch",
            new String[]{"use_pearl_catch", "pearl_catch"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.usePearlCatch()),
            (s, v) -> s.setUsePearlCatch(parseBool(v, s.usePearlCatch())),
            null,
            "Wind charge + pearl stack for bigger mace falls"
         ),
         def(
            "elytraglide",
            new String[]{"elytra_glide", "glide"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.elytraGlide()),
            (s, v) -> s.setElytraGlide(parseBool(v, s.elytraGlide())),
            null,
            "Pearl-catch glides the elytra onto far targets before smashing"
         ),
         def(
            "usecobwebs",
            new String[]{"cobwebs", "use_cobwebs"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useCobwebs()),
            (s, v) -> s.setUseCobwebs(parseBool(v, s.useCobwebs())),
            null,
            "Place cobwebs to slow targets"
         ),
         def(
            "elytramace",
            new String[]{"useelytramace", "use_elytra_mace", "elytra"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useElytraMace()),
            (s, v) -> s.setUseElytraMace(parseBool(v, s.useElytraMace())),
            null,
            "Elytra + wind charge mace dive combo"
         ),
         def(
            "elytraspear",
            new String[]{"useelytraspear", "use_elytra_spear", "spearfly"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.useElytraSpear()),
            (s, v) -> s.setUseElytraSpear(parseBool(v, s.useElytraSpear())),
            null,
            "Elytra + rocket spear charge-attack fly-through"
         ),
         def(
            "shulker-regear",
            new String[]{"shulkerregear", "shulker_regear", "regearshulker", "regear-shulker", "boxregear"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.shulkerRegear()),
            (s, v) -> s.setShulkerRegear(parseBool(v, s.shulkerRegear())),
            null,
            "Break off and regear from a shulker box the bot is CARRYING: retreat, place the box, take what it needs, mine the box back up. Also fires when the box holds a straight upgrade - a better armour piece than the one worn, or a totem when the bot has none - not only when a supply has run low. Off leaves the bot to fight with what it is holding, and disables the ender-chest regear with it. Default ON"
         ),
         def(
            "tags",
            new String[]{"tag", "nametags", "nametag", "prefixtags", "showtags"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.showTags()),
            (s, v) -> {
               s.setShowTags(parseBool(v, s.showTags()));
               NameTagPainter.repaint();
            },
            null,
            "Bold prefix tags on floating nametags: light-blue BOT on every bot, yellow DEV on the developers. Also toggled with /vexbot tag on|off. Default OFF"
         ),
         def(
            "spread-out",
            new String[]{"spreadout", "spread_out", "disperse", "nozerg"},
            SettingsCli.Kind.BOOL,
            s -> onOff(s.spreadOut()),
            (s, v) -> s.setSpreadOut(parseBool(v, s.spreadOut())),
            null,
            "With more than 100 bots on a team, the team forms up in a rectangle behind its target while CHASING instead of collapsing into one pile. Drops the formation and fights normally the moment anyone is in contact. Per team: /vexbot team <team> spread-out true|false. Default OFF"
         )
      )
   );
   private static final Map<String, SettingsCli.SettingDef> BY_KEY = new LinkedHashMap<>();

   private SettingsCli() {
   }

   private static List<SettingsCli.SettingDef> withTechniques(List<SettingsCli.SettingDef> base) {
      ArrayList<SettingsCli.SettingDef> out = new ArrayList<>(base);
      Set<String> taken = new HashSet<>();

      for (SettingsCli.SettingDef d : base) {
         taken.add(normalize(d.key));

         for (String a : d.aliases) {
            taken.add(normalize(a));
         }
      }

      taken.add("pearlcatchglide");

      for (TechniquesCli.SettingView v : TechniquesCli.settingViews()) {
         if (taken.add(normalize(v.key()))) {
            List<String> aliases = new ArrayList<>();

            for (String a : v.aliases()) {
               if (taken.add(normalize(a))) {
                  aliases.add(a);
               }
            }

            boolean bool = v.enumValues() == null;
            out.add(
               def(
                  v.key(),
                  aliases.toArray(String[]::new),
                  bool ? SettingsCli.Kind.BOOL : SettingsCli.Kind.ENUM,
                  s -> v.get().apply(s.techniqueConfig()),
                  (s, val) -> {
                     if (!bool && !Arrays.asList(v.enumValues()).contains(val.toLowerCase(Locale.ROOT))) {
                        throw new IllegalArgumentException("'§e" + val + "§r' is not an option. Use: " + String.join(", ", v.enumValues()) + ".");
                     } else {
                        v.set()
                           .accept(
                              s.techniqueConfig(), bool ? onOff(parseBool(val, "on".equals(v.get().apply(s.techniqueConfig())))) : val.toLowerCase(Locale.ROOT)
                           );
                     }
                  },
                  v.enumValues(),
                  v.description()
               )
            );
         }
      }

      return List.copyOf(out);
   }

   public static String techniqueCategory(String key) {
      for (TechniquesCli.SettingView v : TechniquesCli.settingViews()) {
         if (normalize(v.key()).equals(normalize(key))) {
            return v.category();
         }
      }

      return null;
   }

   public static List<String> settingKeys() {
      return SETTINGS.stream().map(s -> s.key).toList();
   }

   public static CompletableFuture<Suggestions> suggestSettings(class_2168 source, SuggestionsBuilder builder) {
      return class_2172.method_9265(settingKeys(), builder);
   }

   public static CompletableFuture<Suggestions> suggestValues(class_2168 source, SuggestionsBuilder builder, String settingRaw) {
      SettingsCli.SettingDef def = resolve(settingRaw);
      if (def == null) {
         return builder.buildFuture();
      } else if (def.kind == SettingsCli.Kind.BOOL) {
         return class_2172.method_9253(new String[]{"on", "off", "toggle", "true", "false"}, builder);
      } else if (def.kind == SettingsCli.Kind.PERCENT) {
         return class_2172.method_9253(new String[]{"0", "25", "50", "75", "100"}, builder);
      } else if (def.kind == SettingsCli.Kind.NUMBER) {
         return class_2172.method_9253(new String[]{"2", "3", "4", "5", "6", "8"}, builder);
      } else {
         return def.kind == SettingsCli.Kind.STRING
            ? class_2172.method_9265(TeamManager.teamNames(), builder)
            : class_2172.method_9253(def.enumValues, builder);
      }
   }

   public static int listAll(class_2168 source, GameplaySettingsScope scope) {
      if (!scope.teamExists()) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + scope.teamName() + "§r'."));
         return 0;
      } else {
         source.method_9226(() -> VexText.literal("[VexBot] Settings (" + scope.scopeLabel() + "):"), false);

         for (SettingsCli.SettingDef def : SETTINGS) {
            String current = def.getter.apply(scope);
            source.method_9226(() -> VexText.literal("  §e" + def.key + "§r = §f" + current + " §8— " + def.description), false);
         }

         source.method_9226(
            () -> VexText.literal("§8Use §e/vexbot " + (scope.isTeamScope() ? "teamsettings <team> " : "settings ") + "<setting> <value>§8 to change."), false
         );
         return SETTINGS.size();
      }
   }

   public static int showOne(class_2168 source, GameplaySettingsScope scope, String settingRaw) {
      if (!scope.teamExists()) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + scope.teamName() + "§r'."));
         return 0;
      } else {
         SettingsCli.SettingDef def = resolve(settingRaw);
         if (def == null) {
            source.method_9213(VexText.literal("[VexBot] Unknown setting '§e" + settingRaw + "§r'. Run §e/vexbot settings list§r for all keys."));
            return 0;
         } else if (!def.key.equals("lagminimizer")) {
            String current = def.getter.apply(scope);
            String options = def.kind == SettingsCli.Kind.BOOL
               ? "on, off, toggle"
               : (
                  def.kind == SettingsCli.Kind.PERCENT
                     ? "0–100 (percent)"
                     : (
                        def.kind == SettingsCli.Kind.NUMBER
                           ? (def.rangeHint != null ? def.rangeHint : "a number")
                           : (def.kind == SettingsCli.Kind.STRING ? "any team name" : String.join(", ", def.enumValues))
                     )
               );
            source.method_9226(() -> VexText.literal("[VexBot] " + scope.scopeLabel() + " §e" + def.key + "§r = §f" + current), false);
            source.method_9226(() -> VexText.literal("§8" + def.description + " — valid: " + options), false);
            return 1;
         } else {
            source.method_9226(() -> VexText.literal(LagMinimizer.status()), false);

            for (String line : LagMinimizer.EXPLANATION) {
               source.method_9226(() -> VexText.literal(line), false);
            }

            return 1;
         }
      }
   }

   public static void seedOverridesFromDivergence(String teamName) {
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team != null) {
         GameplaySettingsScope ts = GameplaySettingsScope.forTeam(teamName);
         GameplaySettingsScope gs = GameplaySettingsScope.global();

         for (SettingsCli.SettingDef def : SETTINGS) {
            try {
               if (!def.getter.apply(ts).equals(def.getter.apply(gs))) {
                  team.overriddenSettings.add(def.key);
               }
            } catch (RuntimeException var7) {
            }
         }
      }
   }

   public static int apply(class_2168 source, GameplaySettingsScope scope, String settingRaw, String valueRaw) {
      if (!scope.teamExists()) {
         source.method_9213(VexText.literal("[VexBot] No team named '§e" + scope.teamName() + "§r'."));
         return 0;
      } else {
         SettingsCli.SettingDef def = resolve(settingRaw);
         if (def != null && def.key.equals("lagminimizer") && !LagMinimizer.CAN_TURN_OFF) {
            source.method_9226(() -> VexText.literal(LagMinimizer.status()), false);

            for (String line : LagMinimizer.ALWAYS_ON) {
               source.method_9226(() -> VexText.literal(line), false);
            }

            return 1;
         } else if (def == null) {
            source.method_9213(VexText.literal("[VexBot] Unknown setting '§e" + settingRaw + "§r'. Run §e/vexbot settings list§r for all keys."));
            return 0;
         } else if (valueRaw != null && !valueRaw.isBlank()) {
            scope.ensureTeam();
            String before = def.getter.apply(scope);

            try {
               def.setter.accept(scope, valueRaw.trim());
            } catch (IllegalArgumentException var16) {
               source.method_9213(VexText.literal("[VexBot] " + var16.getMessage()));
               return 0;
            }

            String after = def.getter.apply(scope);
            List<String> followed = new ArrayList<>();
            List<String> kept = new ArrayList<>();
            String propagate = valueRaw.trim();
            if (def.kind == SettingsCli.Kind.BOOL && "toggle".equals(normalize(propagate))) {
               propagate = after;
            }

            if (scope.isTeamScope()) {
               TeamManager.BotTeam t = scope.team();
               if (t != null) {
                  t.overriddenSettings.add(def.key);
               }
            } else if (!def.key.equals("botleaveondeath")) {
               for (String teamName : TeamManager.teamNames()) {
                  GameplaySettingsScope ts = GameplaySettingsScope.forTeam(teamName);
                  TeamManager.BotTeam t = ts.team();
                  if (t != null) {
                     if (t.overriddenSettings.contains(def.key)) {
                        kept.add(teamName);
                     } else {
                        try {
                           def.setter.accept(ts, propagate);
                           followed.add(teamName);
                        } catch (IllegalArgumentException var15) {
                        }
                     }
                  }
               }
            }

            scope.persist(source.method_9211());
            vexbot.EffectiveSettings.invalidate();
            source.method_9226(() -> VexText.literal("[VexBot] " + scope.scopeLabel() + " §e" + def.key + "§r: §f" + before + " §7→ §f" + after), false);
            if (def.key.equals("lagminimizer") && !vexbot.BotSettings.lagMinimizer) {
               for (String line : LagMinimizer.OFF_WARNING) {
                  source.method_9226(() -> VexText.literal(line), false);
               }
            }

            if (!followed.isEmpty()) {
               source.method_9226(
                  () -> VexText.literal(
                     "§7[VexBot] Also applied to §f" + followed.size() + "§7 team(s) that were following the global: §f" + String.join(", ", followed) + "§7."
                  ),
                  false
               );
            }

            if (!kept.isEmpty()) {
               String shown = kept.size() <= 6 ? String.join(", ", kept) : String.join(", ", kept.subList(0, 6)) + " and " + (kept.size() - 6) + " more";
               String example = "/vexbot team " + kept.get(0) + " settings " + def.key + " " + after;
               source.method_9226(
                  () -> VexText.literal(
                     "§7[VexBot] §f"
                        + shown
                        + "§7 keep(s) its own §e"
                        + def.key
                        + "§7 — this global does not reach bots on them. Run §e"
                        + example
                        + "§7 to bring one into line."
                  ),
                  false
               );
            }

            if (def.key.equals("botdontleave")) {
               source.method_9226(
                  () -> VexText.literal("§7[VexBot] botdontleave is a §fGLOBAL§7 setting — it applies to every bot in the world, not just this team."), false
               );
               source.method_9226(
                  () -> VexText.literal(
                     "§7[VexBot] This is about §fLEAVING THE WORLD§7 — bots come back when you rejoin. If you wanted bots to stay after they §fDIE§7, that is §e/vexbot settings botleaveondeath false§7."
                  ),
                  false
               );
            }

            if (def.key.equals("doblockexplosion")) {
               String who = scope.teamName() == null
                  ? "every real player and bot that is §fNOT on a team§7. Team members follow their team's setting: §e/vexbot team <name> settings doblockexplosion§7"
                  : "every member of team §f" + scope.teamName() + "§7, players and bots";
               source.method_9226(() -> VexText.literal("§7[VexBot] Applies to " + who + "."), false);
            }

            if (def.key.equals("botleaveondeath")) {
               source.method_9226(
                  () -> VexText.literal(
                     "§7[VexBot] This is about §fDYING§7. If you wanted bots to survive closing and reopening the world, that is §e/vexbot settings botdontleave on§7."
                  ),
                  false
               );
            }

            if (def.key.equals("retreattohealthreshold") && !scope.retreat()) {
               String cmd = scope.teamName() == null ? "/vexbot settings retreat on" : "/vexbot team " + scope.teamName() + " settings retreat on";
               source.method_9226(
                  () -> VexText.literal(
                     "§7[VexBot] Bots heal at this many hearts where they stand. To make them §fback off§7 while they heal, also turn on §e" + cmd + "§7."
                  ),
                  false
               );
            }

            if (def.key.equals("orbitalstrike") && "on".equals(after)) {
               source.method_9226(
                  () -> VexText.literal(
                     "§c⚠ Orbital Strike is ON — this can be VERY destructive. Bots will fire Orbital Strike Cannon rods from their kit (rains thousands of TNT). Only use it where you're happy to nuke the terrain."
                  ),
                  false
               );
            }

            return 1;
         } else {
            return showOne(source, scope, settingRaw);
         }
      }
   }

   public static List<SettingsCli.Entry> entries(GameplaySettingsScope scope) {
      ArrayList<SettingsCli.Entry> out = new ArrayList<>(SETTINGS.size());

      for (SettingsCli.SettingDef d : SETTINGS) {
         out.add(new SettingsCli.Entry(d.key, d.kind.name(), d.description, distinctValues(d), safeGet(d, scope)));
      }

      return out;
   }

   public static String currentValue(GameplaySettingsScope scope, String key) {
      SettingsCli.SettingDef d = resolve(key);
      return d == null ? null : safeGet(d, scope);
   }

   private static String safeGet(SettingsCli.SettingDef d, GameplaySettingsScope scope) {
      try {
         return d.getter.apply(scope);
      } catch (Exception var3) {
         return "?";
      }
   }

   public static String click(GameplaySettingsScope scope, String key, boolean forward, boolean big) {
      SettingsCli.SettingDef d = resolve(key);
      if (d == null) {
         return "Unknown setting '" + key + "'.";
      } else {
         scope.ensureTeam();

         try {
            switch (d.kind) {
               case BOOL:
                  d.setter.accept(scope, "toggle");
                  break;
               case ENUM: {
                  List<String> vals = distinctValues(d);
                  if (vals.isEmpty()) {
                     return "That setting has no values to cycle.";
                  }

                  String cur = normalize(safeGet(d, scope));
                  int idx = 0;

                  for (int i = 0; i < vals.size(); i++) {
                     if (normalize(vals.get(i)).equals(cur)) {
                        idx = i;
                        break;
                     }
                  }

                  idx = (idx + (forward ? 1 : vals.size() - 1)) % vals.size();
                  d.setter.accept(scope, vals.get(idx));
                  break;
               }
               case PERCENT: {
                  int cur = (int)leadingNumber(safeGet(d, scope));
                  int step = big ? 25 : 5;
                  int next = Math.max(0, Math.min(100, cur + (forward ? step : -step)));
                  d.setter.accept(scope, String.valueOf(next));
                  break;
               }
               case STRING:
                  return "Set this one with §e/vexbot settings " + d.key + " <value>§r.";
               case NUMBER: {
                  double cur = leadingNumber(safeGet(d, scope));
                  double[] steps = numberSteps(d.key);
                  double step = big ? steps[1] : steps[0];
                  double next = cur + (forward ? step : -step);
                  d.setter.accept(scope, String.format(Locale.ROOT, "%.2f", next));
               }
            }

            return null;
         } catch (IllegalArgumentException var12) {
            return var12.getMessage();
         }
      }
   }

   public static double[] numberSteps(String key) {
      String var1 = normalize(key);

      return switch (var1) {
         case "attackrange" -> new double[]{0.25, 0.5};
         case "lootpackradius" -> new double[]{5.0, 25.0};
         case "buildupminheight" -> new double[]{1.0, 5.0};
         case "botping" -> new double[]{10.0, 50.0};
         default -> new double[]{0.5, 1.0};
      };
   }

   private static List<String> distinctValues(SettingsCli.SettingDef d) {
      if (d.enumValues == null) {
         return List.of();
      } else {
         LinkedHashMap<String, String> seen = new LinkedHashMap<>();

         for (String v : d.enumValues) {
            seen.putIfAbsent(normalize(v), v);
         }

         return List.copyOf(seen.values());
      }
   }

   private static double leadingNumber(String display) {
      Matcher m = Pattern.compile("-?\\d+(?:\\.\\d+)?").matcher(display);
      return m.find() ? Double.parseDouble(m.group()) : 0.0;
   }

   private static SettingsCli.SettingDef resolve(String raw) {
      return raw == null ? null : BY_KEY.get(normalize(raw));
   }

   private static String normalize(String raw) {
      return raw.toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
   }

   private static String onOff(boolean v) {
      return v ? "on" : "off";
   }

   private static boolean parseBool(String raw, boolean current) {
      String n = normalize(raw);

      return switch (n) {
         case "on", "true", "yes", "enable", "enabled", "1" -> true;
         case "off", "false", "no", "disable", "disabled", "0" -> false;
         case "toggle" -> !current;
         default -> throw new IllegalArgumentException("Invalid boolean '§e" + raw + "§r'. Use: on, off, toggle.");
      };
   }

   private static String hearts(double v) {
      return v == Math.rint(v) ? String.valueOf((int)v) : String.valueOf(v);
   }

   private static double parseNumber(String raw) {
      double d = Double.parseDouble(raw);
      if (Double.isNaN(d)) {
         throw new NumberFormatException("Not a number: '" + raw + "'");
      } else {
         return d;
      }
   }

   private static double parseShieldCooldown(String raw) {
      String t = raw.trim().toLowerCase(Locale.ROOT);
      if (t.equals("default") || t.equals("vanilla") || t.equals("reset")) {
         return -1.0;
      } else {
         return !t.equals("off") && !t.equals("none")
            ? parseRange(t.endsWith("s") && !t.endsWith("seconds") ? t.substring(0, t.length() - 1) : t, 0.0, 60.0, "shieldcooldown", "seconds")
            : 0.0;
      }
   }

   private static double parseRange(String raw, double lo, double hi, String key, String unit) {
      String n = raw.trim();
      if (unit != null) {
         n = n.replaceAll("(?i)\\s*" + Pattern.quote(unit) + "$", "").trim();
      }

      try {
         return Math.clamp(parseNumber(n), lo, hi);
      } catch (NumberFormatException var9) {
         throw new IllegalArgumentException(
            key + " must be a number from §e" + fmt(lo) + "§r to §e" + fmt(hi) + "§r" + (unit == null ? "" : " " + unit) + " — got '§e" + raw + "§r'."
         );
      }
   }

   private static String fmt(double d) {
      return d == Math.rint(d) ? String.valueOf((long)d) : String.valueOf(d);
   }

   private static double parseHearts(String raw) {
      String n = raw.trim();
      if (n.toLowerCase(Locale.ROOT).endsWith("hearts")) {
         n = n.substring(0, n.length() - 6).trim();
      } else if (n.toLowerCase(Locale.ROOT).endsWith("hp")) {
         try {
            return Math.clamp(parseNumber(n.substring(0, n.length() - 2).trim()) / 2.0, 0.5, 10.0);
         } catch (NumberFormatException var4) {
         }
      }

      try {
         return Math.clamp(parseNumber(n), 0.5, 10.0);
      } catch (NumberFormatException var3) {
         throw new IllegalArgumentException("Invalid hearts value '§e" + raw + "§r'. Use a number from 0.5 to 10.");
      }
   }

   private static int parsePercent(String raw) {
      String n = raw.trim();
      if (n.endsWith("%")) {
         n = n.substring(0, n.length() - 1).trim();
      }

      try {
         return Math.clamp((long)Integer.parseInt(n), 0, 100);
      } catch (NumberFormatException var3) {
         throw new IllegalArgumentException("Invalid percent '§e" + raw + "§r'. Use an integer from 0 to 100.");
      }
   }

   private static <E extends Enum<E>> E parseEnum(String raw, Class<E> type, String label) {
      String n = normalize(raw);

      for (E constant : (Enum[])type.getEnumConstants()) {
         if (normalize(constant.name()).equals(n)) {
            return constant;
         }
      }

      String valid = String.join(", ", enumNames(type));
      throw new IllegalArgumentException("Invalid " + label + " '§e" + raw + "§r'. Use: " + valid + ".");
   }

   private static TechniqueConfig.PearlCatchVariant parsePearlCatchType(String raw) {
      String var1 = normalize(raw);

      return switch (var1) {
         case "smart", "auto", "best" -> TechniqueConfig.PearlCatchVariant.SMART;
         case "standard", "still", "normal" -> TechniqueConfig.PearlCatchVariant.STANDARD;
         case "higher", "windcharge", "wc", "jump", "high" -> TechniqueConfig.PearlCatchVariant.HIGHER;
         case "instant", "quick", "fast", "offhand" -> TechniqueConfig.PearlCatchVariant.INSTANT;
         case "angle", "angled", "diagonal" -> TechniqueConfig.PearlCatchVariant.ANGLE;
         default -> throw new IllegalArgumentException("Invalid pearlcatchtype '§e" + raw + "§r'. Use: smart, standard, higher, instant, angle.");
      };
   }

   private static double parseAttackRange(String raw) {
      String v = raw.trim().toLowerCase(Locale.ROOT);
      if (!v.equals("default") && !v.equals("vanilla") && !v.equals("reset")) {
         double d;
         try {
            d = Double.parseDouble(v);
         } catch (NumberFormatException var5) {
            throw new IllegalArgumentException("attackrange must be a number of blocks (1.0–6.0), or 'default' for vanilla 3.0.");
         }

         if (!(d < 1.0) && !(d > 6.0)) {
            return d;
         } else {
            throw new IllegalArgumentException("attackrange must be between 1.0 and 6.0 blocks (vanilla is 3.0).");
         }
      } else {
         return 3.0;
      }
   }

   private static vexbot.BotSettings.GameLogs parseGameLogs(String v, vexbot.BotSettings.GameLogs fallback) {
      if (v == null) {
         return fallback;
      } else {
         String var2 = v.toLowerCase(Locale.ROOT);

         return switch (var2) {
            case "detailed", "detail", "verbose", "all", "full" -> vexbot.BotSettings.GameLogs.DETAILED;
            case "brief", "normal", "default", "short" -> vexbot.BotSettings.GameLogs.BRIEF;
            case "simple", "quiet", "minimal", "off", "none" -> vexbot.BotSettings.GameLogs.SIMPLE;
            default -> throw new IllegalArgumentException("Invalid gamelogs '§e" + v + "§r'. Use: detailed, brief, simple.");
         };
      }
   }

   private static vexbot.BotSettings.BridgeMode parseBridgeMode(String raw) {
      String var1 = normalize(raw);

      return switch (var1) {
         case "ninja", "crouch", "safe", "backwards" -> vexbot.BotSettings.BridgeMode.NINJA;
         case "god", "godbridge", "gobridge", "fast" -> vexbot.BotSettings.BridgeMode.GOD;
         case "moonwalk", "moon", "sideways" -> vexbot.BotSettings.BridgeMode.MOONWALK;
         default -> throw new IllegalArgumentException("Invalid bridgemode '§e" + raw + "§r'. Use: ninja, god, moonwalk.");
      };
   }

   private static <E extends Enum<E>> String[] enumNames(Class<E> type) {
      return Arrays.stream(type.getEnumConstants()).map(e -> e.name().toLowerCase(Locale.ROOT)).toArray(String[]::new);
   }

   private static SettingsCli.SettingDef def(
      String key,
      String[] aliases,
      SettingsCli.Kind kind,
      Function<GameplaySettingsScope, String> getter,
      BiConsumer<GameplaySettingsScope, String> setter,
      String[] enumValues,
      String description
   ) {
      return def(key, aliases, kind, getter, setter, enumValues, description, null);
   }

   private static SettingsCli.SettingDef def(
      String key,
      String[] aliases,
      SettingsCli.Kind kind,
      Function<GameplaySettingsScope, String> getter,
      BiConsumer<GameplaySettingsScope, String> setter,
      String[] enumValues,
      String description,
      String rangeHint
   ) {
      return new SettingsCli.SettingDef(key, aliases, kind, getter, setter, enumValues, description, rangeHint);
   }

   static {
      for (SettingsCli.SettingDef def : SETTINGS) {
         BY_KEY.put(normalize(def.key), def);

         for (String alias : def.aliases) {
            BY_KEY.put(normalize(alias), def);
         }
      }
   }

   public record Entry(String key, String kind, String description, List<String> values, String value) {
   }

   private static enum Kind {
      BOOL,
      ENUM,
      PERCENT,
      STRING,
      NUMBER;
   }

   private record SettingDef(
      String key,
      String[] aliases,
      SettingsCli.Kind kind,
      Function<GameplaySettingsScope, String> getter,
      BiConsumer<GameplaySettingsScope, String> setter,
      String[] enumValues,
      String description,
      String rangeHint
   ) {
   }
}
