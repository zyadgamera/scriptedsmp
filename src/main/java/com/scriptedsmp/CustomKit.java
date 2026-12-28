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

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Unit;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The kit builder: nine saved kits, presets, VexBot kits and an item editor, all in chest menus. */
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
    private static NbtCompound root(UUID id) {
        NbtCompound data = Practice.readData("customkit", id);
        // kits saved before there were nine of them
        if (data.contains("items") && !data.contains("kits")) {
            NbtCompound kits = new NbtCompound();
            NbtCompound first = data.copy();
            kits.put("k0", first);
            NbtCompound out = new NbtCompound();
            out.put("kits", kits);
            return out;
        }
        return data;
    }

    private static int active(UUID id) { return Math.max(0, Math.min(8, root(id).getInt("active", 0))); }

    private static NbtCompound slotData(UUID id, int n) { return root(id).getCompoundOrEmpty("kits").getCompoundOrEmpty("k" + n); }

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

    private static void save(ServerWorld w, UUID id, int n, String name, Map<Integer, ItemStack> items) {
        var ops = w.getRegistryManager().getOps(NbtOps.INSTANCE);
        NbtList list = new NbtList();
        items.forEach((slot, stack) -> {
            if (stack.isEmpty()) return;
            NbtCompound e = new NbtCompound();
            e.putInt("slot", slot);
            ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(item -> { e.put("item", item); list.add(e); });
        });
        NbtCompound kit = new NbtCompound();
        kit.putString("name", name);
        kit.put("items", list);
        kit.putBoolean("v2", true);
        NbtCompound data = root(id);
        NbtCompound kits = data.getCompoundOrEmpty("kits");
        kits.put("k" + n, kit);
        data.put("kits", kits);
        data.putInt("active", n);
        Practice.writeData("customkit", id, data);
    }

    private static String nameOf(UUID id, int n) { return slotData(id, n).getString("name", "Kit " + (n + 1)); }

    private static Map<Integer, ItemStack> maxedArmour(ServerWorld w, String tier, String prot) {
        Map<Integer, ItemStack> out = new LinkedHashMap<>();
        String[] pieces = {"boots", "leggings", "chestplate", "helmet"};
        for (int i = 0; i < 4; i++) {
            out.put(36 + i, i == 0
                ? Practice.gear(w, tier + "_" + pieces[i], 1, prot, 4, "unbreaking", 3, "mending", 1, "feather_falling", 4, "depth_strider", 3)
                : Practice.gear(w, tier + "_" + pieces[i], 1, prot, 4, "unbreaking", 3, "mending", 1));
        }
        return out;
    }

    /** the chosen kit: exactly what you put in it */
    static Map<Integer, ItemStack> items(ServerWorld w, UUID owner) {
        if (owner == null) return starter(w);
        NbtCompound data = slotData(owner, active(owner));
        Map<Integer, ItemStack> out = stacks(w, data);
        if (data.contains("items") && !data.getBoolean("v2", false)) maxedArmour(w, data.getString("tier", "netherite"), "protection").forEach(out::put);
        return out.isEmpty() ? starter(w) : out;
    }

    private static Map<Integer, ItemStack> starter(ServerWorld w) {
        Map<Integer, ItemStack> out = maxedArmour(w, "netherite", "protection");
        out.put(0, it(w, "netherite_sword", "sharpness", 5, "unbreaking", 3, "mending", 1));
        out.put(1, it(w, "golden_apple"));
        return out;
    }

    private static ServerWorld world(ServerPlayerEntity p) { return p.getEntityWorld().getServer().getOverworld(); }

    private static void put(ServerPlayerEntity p, Map<Integer, ItemStack> items) {
        int n = active(p.getUuid());
        save(world(p), p.getUuid(), n, nameOf(p.getUuid(), n), items);
    }

    // ------------------------------------------------------------------ the main page
    static void open(ServerPlayerEntity p) { main(p, -1); }

    private static void main(ServerPlayerEntity p, int moving) {
        ServerWorld w = world(p);
        Map<Integer, ItemStack> own = items(w, p.getUuid());
        ChestMenu.Page page = new ChestMenu.Page();
        for (int slot = 0; slot <= 40; slot++) {
            int at = slot;
            ItemStack stack = own.get(slot);
            Runnable swap = () -> {
                ItemStack a = own.remove(moving), b = own.remove(at);
                if (a != null) own.put(at, a);
                if (b != null) own.put(moving, b);
                put(p, own);
                main(p, -1);
            };
            if (stack != null) page.put(slot, stack, moving >= 0 ? swap : () -> edit(p, at));
            else {
                String label = slot == 40 ? "Offhand" : slot >= 36 ? new String[]{"Boots", "Leggings", "Chestplate", "Helmet"}[slot - 36] : "Empty";
                page.add(slot, moving >= 0 ? "lime_stained_glass_pane" : "light_gray_stained_glass_pane", label, moving >= 0 ? "Move it here" : "Click to add an item",
                    false, moving >= 0 ? swap : () -> categories(p, at));
            }
            if (stack != null) page.alt(slot, () -> main(p, at));
        }
        page.add(41, "book", "Left click: edit", "Right click: move it", false, null);
        page.add(43, "writable_book", "My kits", "Now: " + nameOf(p.getUuid(), active(p.getUuid())), false, () -> kits(p));
        page.add(45, "arrow", "Back", "", false, () -> ChestMenu.practice(p));
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(46, "chest", "Add items", "Everything usable in PvP", false, () -> categories(p, -1));
        page.add(47, "bookshelf", "Presets", "Start from an existing kit", true, () -> presets(p, 0));
        page.add(48, "enchanted_book", "VexBot kits", "Every kit in your vexbot_kits folder", true, () -> vexbot(p, 0));
        page.add(49, "netherite_chestplate", "Maxed armour", "Netherite or diamond, Prot or Blast Prot", false, () -> armour(p));
        page.add(50, "lava_bucket", "Clear all", "", false, () -> { put(p, new LinkedHashMap<>(maxedArmour(w, "netherite", "protection"))); main(p, -1); });
        page.add(51, "lime_wool", "Fight bot: Normal", "", false, () -> fight(p, 1));
        page.add(52, "red_wool", "Fight bot: Hard", "", false, () -> fight(p, 2));
        page.add(53, "black_wool", "Fight bot: GOD", "Friends: /duel <name> custom", true, () -> fight(p, 3));
        page.show(p, moving >= 0 ? "Click where to move it" : "Your kit: " + nameOf(p.getUuid(), active(p.getUuid())));
    }

    private static void fight(ServerPlayerEntity p, int diff) {
        p.closeHandledScreen();
        Practice.pick(p, "kit", "custom", "" + diff);
    }

    private static void friends(ServerPlayerEntity p) {
        ChestMenu.Page page = new ChestMenu.Page();
        int slot = 0;
        for (ServerPlayerEntity other : p.getEntityWorld().getServer().getPlayerManager().getPlayerList()) {
            String name = other.getGameProfile().name();
            if (other == p || name.startsWith("PracticeBot") || slot >= 45) continue;
            page.add(slot++, "player_head", name, "Send a duel with " + nameOf(p.getUuid(), active(p.getUuid())), false, () -> {
                p.closeHandledScreen();
                Duels.challenge(p, name, "custom");
            });
        }
        if (slot == 0) page.add(22, "barrier", "Nobody else is online", "", false, null);
        page.add(49, "arrow", "Back", "", false, () -> main(p, -1));
        page.show(p, "Duel with your kit");
    }

    private static void kits(ServerPlayerEntity p) {
        ChestMenu.Page page = new ChestMenu.Page();
        int now = active(p.getUuid());
        for (int i = 0; i < 9; i++) {
            int n = i;
            page.add(18 + i, i == now ? "ender_chest" : "chest", nameOf(p.getUuid(), i), i == now ? "In use" : "Click to use it", i == now, () -> {
                NbtCompound data = root(p.getUuid());
                data.putInt("active", n);
                Practice.writeData("customkit", p.getUuid(), data);
                main(p, -1);
            });
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        page.show(p, "My kits (new ones start empty)");
    }

    private static void categories(ServerPlayerEntity p, int into) {
        ChestMenu.Page page = new ChestMenu.Page();
        for (int i = 0; i < CATEGORIES.length; i++) {
            int c = i;
            page.add(20 + i, ICONS[i], CATEGORIES[i], "", false, () -> browse(p, c, 0, into));
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        page.show(p, "Add an item");
    }

    private static void browse(ServerPlayerEntity p, int category, int pageNo, int into) {
        ServerWorld w = world(p);
        List<ItemStack> list = catalogue(w, category);
        ChestMenu.Page page = new ChestMenu.Page();
        for (int i = 0; i < 45 && i + pageNo * 45 < list.size(); i++) {
            ItemStack stack = list.get(i + pageNo * 45);
            page.put(i, stack, () -> {
                Map<Integer, ItemStack> own = items(w, p.getUuid());
                int slot = into;
                for (int s = 0; slot < 0 && s < 36; s++) if (!own.containsKey(s)) slot = s;
                if (slot < 0) return;
                own.put(slot, stack.copy());
                put(p, own);
                if (into >= 0) main(p, -1);
                else Practice.sound(p, net.minecraft.sound.SoundEvents.ENTITY_ITEM_PICKUP, 1.2f);
            });
        }
        page.add(45, "arrow", "Back to your kit", "", false, () -> main(p, -1));
        if (pageNo > 0) page.add(48, "paper", "Previous page", "", false, () -> browse(p, category, pageNo - 1, into));
        if ((pageNo + 1) * 45 < list.size()) page.add(50, "paper", "Next page", "", false, () -> browse(p, category, pageNo + 1, into));
        page.show(p, CATEGORIES[category] + " - click to add");
    }

    // ------------------------------------------------------------------ one item
    private static void edit(ServerPlayerEntity p, int slot) {
        ServerWorld w = world(p);
        Map<Integer, ItemStack> own = items(w, p.getUuid());
        ItemStack stack = own.get(slot);
        if (stack == null) { main(p, -1); return; }
        ChestMenu.Page page = new ChestMenu.Page();
        page.put(4, stack, null);
        Runnable saved = () -> { put(p, own); edit(p, slot); };
        ItemEnchantmentsComponent now = EnchantmentHelper.getEnchantments(stack);
        int at = 9;
        for (var entry : w.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).streamEntries().toList()) {
            if (at >= 27) break;
            int level = now.getLevel(entry);
            if (level == 0 && !entry.value().isAcceptableItem(stack)) continue;
            Runnable up = () -> { level(stack, entry, level + 1); saved.run(); };
            page.add(at, level > 0 ? "enchanted_book" : "book", Enchantment.getName(entry, Math.max(1, level)).getString() + (level == 0 ? "  (off)" : ""),
                "Left +1, right -1", level > 0, up);
            page.alt(at, () -> { level(stack, entry, level - 1); saved.run(); });
            at++;
        }
        int[] steps = {-16, -1, 1, 16};
        for (int i = 0; i < 4; i++) {
            int step = steps[i];
            page.add(36 + i, step < 0 ? "red_dye" : "lime_dye", "Amount " + (step > 0 ? "+" : "") + step, "Now " + stack.getCount() + " (up to 99)", false, () -> {
                int count = Math.max(1, Math.min(99, stack.getCount() + step));
                if (!stack.isDamageable()) {
                    if (count > stack.getMaxCount()) stack.set(DataComponentTypes.MAX_STACK_SIZE, count);
                    stack.setCount(count);
                }
                saved.run();
            });
        }
        if (stack.isDamageable() || stack.contains(DataComponentTypes.UNBREAKABLE)) {
            int[] percent = {100, 75, 50, 25, 10};
            for (int i = 0; i < percent.length; i++) {
                int left = percent[i];
                page.add(27 + i, "anvil", "Durability " + left + "%", "", false, () -> {
                    stack.remove(DataComponentTypes.UNBREAKABLE);
                    stack.setDamage(stack.getMaxDamage() * (100 - left) / 100);
                    saved.run();
                });
            }
            page.add(32, "bedrock", "Unbreakable", "", stack.contains(DataComponentTypes.UNBREAKABLE), () -> {
                stack.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
                saved.run();
            });
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        page.add(49, "chest", "Swap for another item", "", false, () -> categories(p, slot));
        page.add(53, "barrier", "Remove", "", false, () -> { own.remove(slot); put(p, own); main(p, -1); });
        page.show(p, "Edit item");
    }

    private static void level(ItemStack stack, RegistryEntry<Enchantment> enchantment, int level) {
        EnchantmentHelper.apply(stack, builder -> builder.set(enchantment, Math.max(0, Math.min(10, level))));
    }

    // ------------------------------------------------------------------ armour, presets, VexBot
    private static void armour(ServerPlayerEntity p) {
        ServerWorld w = world(p);
        ChestMenu.Page page = new ChestMenu.Page();
        int i = 0;
        for (String tier : new String[]{"netherite", "diamond"}) {
            for (String prot : new String[]{"protection", "blast_protection"}) {
                page.add(19 + i++ * 2, tier + "_chestplate", tier + " " + prot.replace('_', ' ') + " IV", "Unbreaking 3, Mending", false, () -> {
                    Map<Integer, ItemStack> own = items(w, p.getUuid());
                    maxedArmour(w, tier, prot).forEach(own::put);
                    put(p, own);
                    main(p, -1);
                });
            }
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        page.show(p, "Maxed armour");
    }

    private static final String[][] PRESETS = {
        {"swordpvp", "Sword", "diamond_sword"}, {"smp", "Netherite SMP", "netherite_sword"}, {"smp_diamond", "Diamond SMP", "diamond_sword"},
        {"smp_nopearl", "Diamond SMP (no pearls)", "diamond_axe"}, {"smp_strength", "Strength SMP", "splash_potion"}, {"smp_money", "Money SMP", "gold_ingot"},
        {"axe", "Axe", "netherite_axe"}, {"nethpot", "Neth Pot", "splash_potion"}, {"potpvp", "Pot", "splash_potion"}, {"uhc", "UHC", "lava_bucket"},
        {"spearpvp", "Spear Mace", "netherite_spear"}, {"macepvp", "Mace", "mace"}, {"elytra", "Elytra Mace", "elytra"}, {"cartpvp", "Cart", "tnt_minecart"},
        {"crystal", "Crystal", "end_crystal"}, {"creeper", "Creeper", "creeper_spawn_egg"}, {"trident", "Trident", "trident"}, {"mole", "Mole", "diamond_pickaxe"},
        {"kit_mace", "Mace Kit", "mace"}, {"kit_netherite", "Netherite Kit", "netherite_ingot"}, {"kit_diamond", "Diamond Kit", "diamond"},
        {"kit_lifesteal", "Lifesteal", "nether_star"}, {"kit_macelifesteal", "Mace Lifesteal", "mace"}, {"kit_cartmace", "Cart Mace", "tnt_minecart"},
        {"kit_mafia", "Mafia", "crossbow"}, {"kit_archer", "Archer", "bow"}, {"kit_donut", "DrDonut", "cake"}, {"kit_proelix", "Proelix", "totem_of_undying"},
        {"kit_smpclassic", "SMP Classic", "iron_sword"}, {"kit_instacart", "Insta Cart", "rail"},
    };

    private static void presets(ServerPlayerEntity p, int pageNo) {
        ChestMenu.Page page = new ChestMenu.Page();
        for (int i = 0; i < PRESETS.length; i++) {
            String[] preset = PRESETS[i];
            page.add(i, preset[2], preset[1], "Copies it into this kit, then edit away", false, () -> {
                int n = active(p.getUuid());
                save(world(p), p.getUuid(), n, preset[1], Kits.load(world(p), preset[0], p.getUuid()));
                main(p, -1);
            });
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        page.show(p, "Presets");
    }

    /** where VexBot keeps kits: a folder next to mods, or in config */
    static Path vexbotFolder() {
        for (Path dir : new Path[]{FabricLoader.getInstance().getGameDir().resolve("vexbot_kits"),
            FabricLoader.getInstance().getConfigDir().resolve("vexbot_kits")}) {
            if (Files.isDirectory(dir)) return dir;
        }
        return null;
    }

    private static Map<Integer, ItemStack> file(ServerWorld w, Path file) {
        Map<Integer, ItemStack> out = new LinkedHashMap<>();
        try (Reader in = Files.newBufferedReader(file)) {
            var ops = w.getRegistryManager().getOps(JsonOps.INSTANCE);
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                if (!e.getKey().matches("\\d+")) continue;
                ItemStack.CODEC.parse(ops, e.getValue()).result().ifPresent(stack -> out.put(Integer.parseInt(e.getKey()), stack));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    private static ItemStack icon(ServerWorld w, Path kit) {
        Path file = kit.resolveSibling(kit.getFileName().toString().replace(".json", ".icon.json"));
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                var stack = ItemStack.CODEC.parse(w.getRegistryManager().getOps(JsonOps.INSTANCE), JsonParser.parseReader(in)).result();
                if (stack.isPresent()) return stack.get();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return new ItemStack(Items.CHEST);
    }

    private static void vexbot(ServerPlayerEntity p, int pageNo) {
        ServerWorld w = world(p);
        ChestMenu.Page page = new ChestMenu.Page();
        Path dir = vexbotFolder();
        List<Path> files = new ArrayList<>();
        if (dir != null) {
            try (var list = Files.list(dir)) {
                list.filter(f -> f.toString().endsWith(".json") && !f.toString().endsWith(".icon.json")).sorted().forEach(files::add);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (files.isEmpty()) {
            page.add(22, "barrier", "No VexBot kits found",
                (FabricLoader.getInstance().isModLoaded("vexbot") ? "VexBot is installed, but " : "") + "put .json kits in the vexbot_kits folder", false, null);
        }
        for (int i = 0; i < 45 && i + pageNo * 45 < files.size(); i++) {
            Path f = files.get(i + pageNo * 45);
            String name = f.getFileName().toString().replace(".json", "");
            ItemStack shown = icon(w, f).copyWithCount(1);
            shown.set(DataComponentTypes.CUSTOM_NAME, net.minecraft.text.Text.literal(name).styled(s -> s.withItalic(false)));
            page.put(i, shown, () -> {
                Map<Integer, ItemStack> kit = file(w, f);
                if (kit.isEmpty()) return;
                save(w, p.getUuid(), active(p.getUuid()), name, kit);
                main(p, -1);
            });
        }
        page.add(42, "hopper", "Copy my inventory", "Makes this kit match what you're carrying", false, () -> {
            Map<Integer, ItemStack> copy = new LinkedHashMap<>();
            for (int i = 0; i <= 40; i++) if (!p.getInventory().getStack(i).isEmpty()) copy.put(i, p.getInventory().getStack(i).copy());
            if (!copy.isEmpty()) put(p, copy);
            main(p, -1);
        });
        page.add(44, "diamond_sword", "Duel a friend", "You both get this exact kit", true, () -> friends(p));
        page.add(45, "arrow", "Back", "", false, () -> main(p, -1));
        if (pageNo > 0) page.add(48, "paper", "Previous page", "", false, () -> vexbot(p, pageNo - 1));
        if ((pageNo + 1) * 45 < files.size()) page.add(50, "paper", "Next page", "", false, () -> vexbot(p, pageNo + 1));
        page.show(p, "VexBot kits (" + files.size() + ")");
    }
}
