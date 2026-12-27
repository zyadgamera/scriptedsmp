package com.scriptedsmp;

/** What the menu shows. Shared by the server and the screen. */
public final class Catalog {
    public record Entry(String id, String title, String icon, String help, boolean pvp, String[] variants, String[] labels) {}

    private static Entry make(boolean pvp, String id, String title, String icon, String help, String... pairs) {
        String[] v = new String[pairs.length / 2], l = new String[pairs.length / 2];
        for (int i = 0; i < v.length; i++) { v[i] = pairs[i * 2]; l[i] = pairs[i * 2 + 1]; }
        return new Entry(id, title, icon, help, pvp, v, l);
    }
    private static Entry e(String id, String title, String icon, String help, String... pairs) { return make(false, id, title, icon, help, pairs); }
    private static Entry pvp(String id, String title, String icon, String help, String... pairs) { return make(true, id, title, icon, help, pairs); }

    public static final String[] DIFFICULTIES = {"Easy", "Normal", "Hard", "God", "NPC"};
    public static final String[] LEVEL_HELP = {
        "Slow, misses a lot, no tricks",
        "Fair fight: shields, heals, simple wind charge smashes",
        "W/S-taps, pearl catches, stun slams, lunge swaps, elytra mace",
        "Everything, side pearl catches, double smashes, instant reactions",
        "Just stands there",
    };

    public static final Entry[] MODES = {
        pvp("swordpvp", "Sword", "diamond_sword", "Diamond armour, one sword, pure timing."),
        pvp("smp", "SMP", "golden_apple", "Sword, axe, shield, webs, water, pearls, pots.", "netherite", "Netherite", "diamond", "Diamond", "money", "Money SMP"),
        pvp("axe", "Axe", "netherite_axe", "Axe and shield. Break the block, punish."),
        pvp("nethpot", "Neth Pot", "splash_potion", "Netherite with a bag full of healing."),
        pvp("potpvp", "Pot", "splash_potion", "Diamond sword and a bag of pots."),
        pvp("spearpvp", "Spear Mace", "netherite_spear", "Lunge in, smash down."),
        pvp("uhc", "UHC", "lava_bucket", "Diamond gear, webs, buckets, bows."),
        pvp("cartpvp", "Cart PvP", "tnt_minecart", "Sword fight where both sides can cart."),

        pvp("crystalpvp", "Crystal PvP", "end_crystal", "Obsidian, crystals, anchors, totems. Ground breaks."),
        pvp("creeper", "Creeper PvP", "creeper_spawn_egg", "Spawn creepers and knock them into each other."),
        pvp("trident", "Trident PvP", "trident", "Riptide, water buckets, ice and webs."),
        pvp("mole", "Mole PvP", "diamond_shovel", "Dig under them. The whole floor breaks."),
        pvp("kit", "Kit Fights", "anvil", "Lots of community kits, or your own.", "mace", "Mace", "netherite", "Netherite", "diamond", "Diamond",
            "smpclassic", "SMP Classic", "lifesteal", "Lifesteal", "macelifesteal", "Mace Lifesteal", "cartmace", "Cart Mace", "proelix", "Proelix",
            "mafia", "Mafia", "archer", "Archer", "donut", "DrDonut", "instacart", "Insta Cart", "custom", "Your own"),

        pvp("sumo", "Sumo", "stick", "Knock the other one off the platform."),
        pvp("boxing", "Boxing", "leather_chestplate", "No damage. First to 20 hits."),

        e("sword", "Sword Combo", "netherite_sword", "Keep the combo going. No spam.", "netherite", "Netherite", "diamond", "Diamond"),
        e("stunslam", "Stun Slam", "mace", "Hit to get launched, axe, then mace.", "wind", "Wind charge", "firework", "Firework"),
        e("stunweb", "Stun Web", "cobweb", "Axe the shield, then web the bot."),
        e("divebomb", "Dive Bomb", "elytra", "Swap to the chestplate, then mace it.", "sky", "Start in sky", "ground", "Firework takeoff", "wind", "Wind charge takeoff"),
        e("lungemace", "Lunge Mace", "netherite_spear", "Hit it, then lunge after it and mace it."),
        e("lungerace", "Lunge Race", "feather", "Lunge down the track to the finish line.", "uturn", "U-turn", "straight", "Straight", "snake", "Snake"),
        e("cart", "Cart", "tnt_minecart", "Rail, TNT cart, light it up.", "bow", "Flame bow", "crossbow", "Crossbow"),
        e("crystal", "Crystal", "end_crystal", "Obsidian, crystal, hit it.", "speed", "Speed test", "combo", "Combo"),
        e("anchor", "Anchor", "respawn_anchor", "Anchor speed test, timed in seconds."),
        e("bow", "Aim", "bow", "Land 10 shots. The bot moves each time.", "bow", "Bow", "crossbow", "Crossbow"),
        e("mlg", "MLG", "water_bucket", "Catch your fall.", "water", "Water", "cobweb", "Cobweb", "ladder", "Ladder",
            "vines", "Vines", "slime", "Slime", "hay", "Hay bale", "snow", "Powder snow", "boat", "Boat", "wind", "Wind charge",
            "pearl", "Ender pearl", "scaffold", "Scaffolding", "bed", "Bed", "honey", "Honey block", "minecart", "Minecart",
            "elytra", "Elytra", "random", "Random"),
        e("totem", "Totem Swap", "totem_of_undying", "60s: your totem pops, put a new one in your offhand."),
        e("pearl", "Pearl Aim", "ender_pearl", "60s: pearl onto as many gold blocks as you can."),
        e("rush", "Hit Rush", "iron_sword", "30s: land as many charged hits as you can."),
        e("defuse", "Cart Defuse", "rail", "60s: TNT carts appear next to you. Hit them first."),
        e("webout", "Web Escape", "string", "60s: you get webbed over and over. Get out."),
    };

    /** kits for friend duels: id, name */
    public static final String[][] DUEL_KITS = {
        {"swordpvp", "Sword"}, {"smp", "SMP"}, {"axe", "Axe"}, {"nethpot", "Neth Pot"},
        {"uhc", "UHC"}, {"potpvp", "Pot"}, {"spearpvp", "Spear"}, {"cartpvp", "Cart"}, {"macepvp", "Mace"}, {"elypvp", "Ely"},
        {"sumo", "Sumo"}, {"crystalpvp", "Crystal"}, {"creeper", "Creeper"}, {"trident", "Trident"}, {"mole", "Mole"}, {"custom", "Custom"},
        {"netherite", "Netherite"}, {"lifesteal", "Lifesteal"}, {"cartmace", "Cart Mace"}, {"archer", "Archer"}, {"donut", "DrDonut"}, {"proelix", "Proelix"}, {"mace", "Mace Kit"},
    };

    private static final String[] DUEL_MAPS = {"meadow", "desert", "quarry", "village", "river", "colosseum", "temple", "nether", "end",
        "cherry", "snowfield", "mushroom", "mesa", "harbor"};

    /** which maps make sense for which mode */
    public static String[] maps(String mode) {
        return switch (mode) {
            case "lungemace", "lungerace", "divebomb", "mlg", "totem", "pearl" -> new String[]{"classic"};
            case "crystal", "anchor" -> new String[]{"crystalfield", "classic"};
            case "crystalpvp" -> new String[]{"crystalfield"};
            case "cartpvp" -> new String[]{"cartfield"};
            case "mole" -> new String[]{"molefield"};
            case "elypvp" -> new String[]{"skyfield"};
            case "sumo" -> new String[]{"sumo"};
            case "defuse", "webout" -> new String[]{"classic"};
            case "stunslam", "stunweb", "bow" -> new String[]{"classic", "meadow", "desert", "cherry", "snowfield"};
            case "sword", "rush" -> new String[]{"meadow", "desert", "temple", "snowfield", "mesa", "cherry"};
            // fights never happen over lava: nobody gets wind charged off the map
            default -> DUEL_MAPS;
        };
    }

    /** drills where easy / normal / hard means something */
    public static boolean levels(String mode) { return !java.util.List.of("mlg", "lungerace", "totem", "pearl", "rush", "webout").contains(mode); }

    public static Entry entry(String id) {
        for (Entry entry : MODES) if (entry.id().equals(id)) return entry;
        return null;
    }
}
