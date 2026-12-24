package com.scriptedsmp;

/** What the menu shows. Shared by the server and the screen. */
public final class Catalog {
    public record Entry(String id, String title, String icon, String help, String[] variants, String[] labels) {}

    private static Entry e(String id, String title, String icon, String help, String... pairs) {
        String[] v = new String[pairs.length / 2], l = new String[pairs.length / 2];
        for (int i = 0; i < v.length; i++) { v[i] = pairs[i * 2]; l[i] = pairs[i * 2 + 1]; }
        return new Entry(id, title, icon, help, v, l);
    }

    public static final String[] DIFFICULTIES = {"Easy", "Normal", "Hard"};

    public static final Entry[] MODES = {
        e("smp", "SMP Duel", "golden_apple", "Fight a bot that walks, hits back and blocks.", "netherite", "Netherite", "diamond", "Diamond"),
        e("axe", "Axe Duel", "netherite_axe", "Axe and shield. Break its block, punish.", "netherite", "Netherite", "diamond", "Diamond"),
        e("sword", "Sword Combo", "netherite_sword", "Keep the combo going. W-tap!", "netherite", "Netherite", "diamond", "Diamond"),
        e("stunslam", "Stun Slam", "mace", "Axe the shield, then mace it.", "wind", "Wind charge", "firework", "Firework"),
        e("stunweb", "Stun Web", "cobweb", "Axe the shield, then web the bot."),
        e("divebomb", "Dive Bomb", "elytra", "Swap to the chestplate, then mace it.", "sky", "Start in sky", "ground", "Firework takeoff"),
        e("lungemace", "Lunge Mace", "netherite_spear", "Hit it, then lunge after it and mace it."),
        e("lungerace", "Lunge Race", "feather", "Chase the bot as fast as you can.", "10", "10 hits", "5", "5 hits", "20", "20 hits"),
        e("cart", "Cart", "tnt_minecart", "Rail, TNT cart, light it up.", "bow", "Flame bow", "crossbow", "Crossbow"),
        e("crystal", "Crystal", "end_crystal", "Obsidian, crystal, hit it."),
        e("anchor", "Anchor", "respawn_anchor", "Anchor, glowstone, set it off."),
        e("bow", "Aim", "bow", "Land 10 shots. The bot moves each time.", "bow", "Bow", "crossbow", "Crossbow"),
        e("mlg", "MLG", "water_bucket", "Catch your fall.", "water", "Water", "cobweb", "Cobweb", "ladder", "Ladder",
            "vines", "Vines", "slime", "Slime", "hay", "Hay bale", "snow", "Powder snow", "boat", "Boat", "wind", "Wind charge", "random", "Random"),
    };

    public static Entry entry(String id) {
        for (Entry entry : MODES) if (entry.id().equals(id)) return entry;
        return null;
    }
}
