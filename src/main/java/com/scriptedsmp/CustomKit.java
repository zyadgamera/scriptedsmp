package com.scriptedsmp;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtOps;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The kit builder: pick armour and items in a chest menu, then fight the bot or a friend with it. */
final class CustomKit {
    private static final String[] CATEGORIES = {"Weapons", "Potions", "Utility", "Blocks", "Food & totems"};
    private static final String[] ICONS = {"netherite_sword", "splash_potion", "wind_charge", "obsidian", "golden_apple"};

    // ------------------------------------------------------------------ the catalogue
    private static ItemStack it(ServerWorld w, String id, Object... enchants) {
        Item item = Registries.ITEM.get(Identifier.ofVanilla(id));
        return Practice.gear(w, id, item.getMaxCount(), enchants);
    }

    private static ItemStack pot(Item type, RegistryEntry<Potion> potion) {
        return PotionContentsComponent.createStack(type, potion);
    }

    private static List<ItemStack> catalogue(ServerWorld w, int category) {
        List<ItemStack> out = new ArrayList<>();
        switch (category) {
            case 0 -> {
                for (String tier : new String[]{"netherite_", "diamond_"}) {
                    out.add(it(w, tier + "sword", "sharpness", 5, "sweeping_edge", 3, "unbreaking", 3, "mending", 1));
                    out.add(it(w, tier + "sword", "sharpness", 5, "knockback", 1, "fire_aspect", 2, "unbreaking", 3, "mending", 1));
                    out.add(it(w, tier + "axe", "sharpness", 5, "efficiency", 5, "unbreaking", 3, "mending", 1));
                    out.add(it(w, tier + "spear", "lunge", 3, "sharpness", 5, "unbreaking", 3, "mending", 1));
                }
                out.add(it(w, "mace", "density", 5, "wind_burst", 1, "unbreaking", 3, "mending", 1));
                out.add(it(w, "mace", "breach", 4, "unbreaking", 3, "mending", 1));
                out.add(it(w, "bow", "power", 5, "flame", 1, "infinity", 1, "unbreaking", 3));
                out.add(it(w, "bow", "power", 5, "punch", 2, "unbreaking", 3, "mending", 1));
                out.add(it(w, "crossbow", "quick_charge", 3, "piercing", 4, "unbreaking", 3, "mending", 1));
                out.add(it(w, "crossbow", "quick_charge", 3, "multishot", 1, "unbreaking", 3, "mending", 1));
                out.add(it(w, "trident", "riptide", 3, "unbreaking", 3, "mending", 1));
                out.add(it(w, "trident", "loyalty", 3, "impaling", 5, "channeling", 1, "unbreaking", 3, "mending", 1));
                out.add(it(w, "shield", "unbreaking", 3, "mending", 1));
                out.add(it(w, "fishing_rod", "unbreaking", 3));
                out.add(it(w, "arrow"));
                out.add(it(w, "spectral_arrow"));
                for (RegistryEntry<Potion> p : List.of(Potions.SLOW_FALLING, Potions.STRONG_HARMING, Potions.STRONG_SLOWNESS, Potions.LONG_POISON)) {
                    ItemStack arrow = pot(Items.TIPPED_ARROW, p);
                    arrow.setCount(64);
                    out.add(arrow);
                }
            }
            case 1 -> {
                for (RegistryEntry<Potion> p : List.of(Potions.STRONG_HEALING, Potions.STRONG_STRENGTH, Potions.LONG_STRENGTH,
                    Potions.STRONG_SWIFTNESS, Potions.LONG_SWIFTNESS, Potions.LONG_FIRE_RESISTANCE, Potions.LONG_REGENERATION,
                    Potions.STRONG_REGENERATION, Potions.LONG_SLOW_FALLING, Potions.STRONG_LEAPING, Potions.LONG_INVISIBILITY,
                    Potions.STRONG_TURTLE_MASTER, Potions.STRONG_HARMING, Potions.STRONG_POISON, Potions.STRONG_SLOWNESS, Potions.LONG_WEAKNESS)) {
                    out.add(pot(Items.SPLASH_POTION, p));
                }
                out.add(pot(Items.LINGERING_POTION, Potions.STRONG_HARMING));
                out.add(pot(Items.LINGERING_POTION, Potions.STRONG_HEALING));
                out.add(pot(Items.POTION, Potions.LONG_FIRE_RESISTANCE));
                out.add(it(w, "experience_bottle"));
                out.add(it(w, "milk_bucket"));
                out.add(it(w, "ominous_bottle"));
            }
            case 2 -> {
                for (String id : new String[]{"ender_pearl", "wind_charge", "breeze_rod", "water_bucket", "lava_bucket", "powder_snow_bucket",
                    "bucket", "flint_and_steel", "fire_charge", "tnt_minecart", "rail", "powered_rail", "minecart", "end_crystal",
                    "respawn_anchor", "glowstone", "tnt", "snowball", "egg", "brown_egg", "creeper_spawn_egg", "elytra", "firework_rocket",
                    "saddle", "lead", "oak_boat", "spyglass", "goat_horn", "ender_chest", "shulker_box", "shears", "armor_stand"}) {
                    out.add(it(w, id));
                }
                out.add(it(w, "netherite_pickaxe", "efficiency", 5, "silk_touch", 1, "unbreaking", 3, "mending", 1));
                out.add(it(w, "netherite_shovel", "efficiency", 5, "unbreaking", 3, "mending", 1));
                out.add(it(w, "netherite_hoe", "efficiency", 5, "unbreaking", 3, "mending", 1));
                out.add(it(w, "wind_charge"));
            }
            case 3 -> {
                for (String id : new String[]{"cobweb", "obsidian", "oak_planks", "oak_log", "cobblestone", "end_stone", "white_wool", "sand",
                    "gravel", "slime_block", "honey_block", "hay_block", "scaffolding", "ladder", "twisting_vines", "weeping_vines",
                    "blue_ice", "soul_sand", "magma_block", "cactus", "anvil", "pointed_dripstone", "glass", "iron_bars", "oak_fence",
                    "oak_door", "oak_trapdoor", "oak_slab", "oak_stairs", "crafting_table", "red_bed", "piston", "redstone_block", "lever"}) {
                    out.add(it(w, id));
                }
            }
            default -> {
                for (String id : new String[]{"golden_apple", "enchanted_golden_apple", "golden_carrot", "cooked_beef", "bread",
                    "chorus_fruit", "totem_of_undying", "honey_bottle", "cake", "suspicious_stew"}) {
                    out.add(it(w, id));
                }
                ItemStack head = it(w, "golden_apple");
                Kits.load(w, "uhc", null).values().stream().filter(s -> s.contains(DataComponentTypes.CUSTOM_NAME)
                    && s.isOf(Items.GOLDEN_APPLE)).findFirst().ifPresent(out::add);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ saving
    private static NbtCompound read(UUID id) { return Practice.readData("customkit", id); }

    private static Map<Integer, ItemStack> stacks(ServerWorld w, NbtCompound data) {
        var ops = w.getRegistryManager().getOps(NbtOps.INSTANCE);
        Map<Integer, ItemStack> out = new LinkedHashMap<>();
        NbtList list = data.getListOrEmpty("items");
        for (int i = 0; i < list.size(); i++) {
            NbtCompound e = list.getCompoundOrEmpty(i);
            int slot = e.getInt("slot", -1);
            ItemStack.CODEC.parse(ops, e.getCompoundOrEmpty("item")).result().ifPresent(s -> out.put(slot, s));
        }
        return out;
    }

    private static void store(ServerWorld w, UUID id, NbtCompound data, Map<Integer, ItemStack> items) {
        var ops = w.getRegistryManager().getOps(NbtOps.INSTANCE);
        NbtList list = new NbtList();
        items.forEach((slot, stack) -> {
            NbtCompound e = new NbtCompound();
            e.putInt("slot", slot);
            e.put("item", ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
            list.add(e);
        });
        data.put("items", list);
        Practice.writeData("customkit", id, data);
    }

    /** items plus the chosen armour, all of it maxed */
    static Map<Integer, ItemStack> items(ServerWorld w, UUID owner) {
        NbtCompound data = owner == null ? new NbtCompound() : read(owner);
        Map<Integer, ItemStack> out = stacks(w, data);
        if (out.isEmpty()) out.put(0, it(w, "netherite_sword", "sharpness", 5, "unbreaking", 3, "mending", 1));
        String tier = data.getString("tier", "netherite") + "_";
        String[] pieces = {"boots", "leggings", "chestplate", "helmet"};
        for (int i = 0; i < 4; i++) {
            String prot = data.getBoolean("blast" + i, false) ? "blast_protection" : "protection";
            ItemStack stack = i == 2 && data.getBoolean("elytra", false)
                ? Practice.gear(w, "elytra", 1, "unbreaking", 3, "mending", 1)
                : i == 0 ? Practice.gear(w, tier + pieces[i], 1, prot, 4, "unbreaking", 3, "mending", 1, "feather_falling", 4, "depth_strider", 3)
                : Practice.gear(w, tier + pieces[i], 1, prot, 4, "unbreaking", 3, "mending", 1);
            out.put(36 + i, stack);
        }
        return out;
    }

    // ------------------------------------------------------------------ the menus
    static void open(ServerPlayerEntity p) {
        ServerWorld w = p.getEntityWorld().getServer().getOverworld();
        NbtCompound data = read(p.getUuid());
        Map<Integer, ItemStack> own = stacks(w, data);
        ChestMenu.Page page = new ChestMenu.Page();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = own.get(slot);
            if (stack == null) continue;
            int at = slot;
            page.put(slot, stack, () -> { own.remove(at); store(w, p.getUuid(), data, own); open(p); });
        }
        if (own.containsKey(40)) page.put(40, own.get(40), () -> { own.remove(40); store(w, p.getUuid(), data, own); open(p); });
        else page.add(40, "light_gray_stained_glass_pane", "Offhand (empty)", "Pick a shield or totem", false, null);
        Map<Integer, ItemStack> all = items(w, p.getUuid());
        for (int i = 0; i < 4; i++) page.put(36 + i, all.get(36 + i), () -> armour(p));
        page.add(44, "netherite_chestplate", "Armour", "Netherite or diamond, Prot or Blast Prot", true, () -> armour(p));
        for (int i = 0; i < CATEGORIES.length; i++) {
            int c = i;
            page.add(45 + i, ICONS[i], CATEGORIES[i], "Click to add items", false, () -> browse(p, c, 0));
        }
        page.add(50, "lava_bucket", "Clear all", "", false, () -> { own.clear(); store(w, p.getUuid(), data, own); open(p); });
        page.add(51, "lime_wool", "Fight bot: Normal", "", false, () -> fight(p, 1));
        page.add(52, "red_wool", "Fight bot: Hard", "", false, () -> fight(p, 2));
        page.add(53, "black_wool", "Fight bot: GOD", "Friends: /duel <name> custom", true, () -> fight(p, 3));
        page.show(p, "Your kit - click an item to remove it");
    }

    private static void fight(ServerPlayerEntity p, int diff) {
        p.closeHandledScreen();
        Practice.pick(p, "kit", "custom", "" + diff);
    }

    private static void browse(ServerPlayerEntity p, int category, int pageNo) {
        ServerWorld w = p.getEntityWorld().getServer().getOverworld();
        List<ItemStack> list = catalogue(w, category);
        ChestMenu.Page page = new ChestMenu.Page();
        for (int i = 0; i < 45 && i + pageNo * 45 < list.size(); i++) {
            ItemStack stack = list.get(i + pageNo * 45);
            page.put(i, stack, () -> {
                NbtCompound data = read(p.getUuid());
                Map<Integer, ItemStack> own = stacks(w, data);
                int slot = 0;
                boolean offhand = (stack.isOf(Items.SHIELD) || stack.isOf(Items.TOTEM_OF_UNDYING)) && !own.containsKey(40);
                while (slot < 36 && own.containsKey(slot)) slot++;
                if (!offhand && slot >= 36) {
                    Practice.bar(p, "Your inventory is full", Formatting.RED);
                    return;
                }
                own.put(offhand ? 40 : slot, stack.copy());
                store(w, p.getUuid(), data, own);
                Practice.bar(p, "Added " + stack.getName().getString() + "  (" + own.size() + " stacks)", Formatting.GREEN);
            });
        }
        page.add(45, "arrow", "Back to your kit", "", false, () -> open(p));
        if (pageNo > 0) page.add(48, "paper", "Previous page", "", false, () -> browse(p, category, pageNo - 1));
        if ((pageNo + 1) * 45 < list.size()) page.add(50, "paper", "Next page", "", false, () -> browse(p, category, pageNo + 1));
        page.show(p, CATEGORIES[category] + " - click to add");
    }

    private static void armour(ServerPlayerEntity p) {
        NbtCompound data = read(p.getUuid());
        ChestMenu.Page page = new ChestMenu.Page();
        Runnable save = () -> { Practice.writeData("customkit", p.getUuid(), data); armour(p); };
        String tier = data.getString("tier", "netherite");
        for (int i = 0; i < 2; i++) {
            String t = i == 0 ? "netherite" : "diamond";
            page.add(3 + i * 2, t + "_chestplate", "Material: " + t, "", t.equals(tier), () -> { data.putString("tier", t); save.run(); });
        }
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < 4; i++) {
            int armourSlot = 3 - i; // saved feet-first
            boolean blast = data.getBoolean("blast" + armourSlot, false);
            page.add(19 + i * 2, tier + "_" + pieces[i], pieces[i] + ": " + (blast ? "Blast Protection 4" : "Protection 4"),
                "Click to switch", blast, () -> { data.putBoolean("blast" + armourSlot, !blast); save.run(); });
        }
        boolean wings = data.getBoolean("elytra", false);
        page.add(31, "elytra", wings ? "Elytra: ON" : "Elytra: OFF", "Wear it instead of the chestplate", wings,
            () -> { data.putBoolean("elytra", !wings); save.run(); });
        page.add(45, "arrow", "Back to your kit", "", false, () -> open(p));
        page.show(p, "Armour - Unb 3, Mending, Feather Falling 4");
    }
}
