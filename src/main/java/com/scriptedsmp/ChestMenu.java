package com.scriptedsmp;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The menus for people without the mod on their computer: a chest you click in. Nothing can be taken out. */
final class ChestMenu {

    static final class Page {
        final SimpleInventory items = new SimpleInventory(54);
        final Map<Integer, Runnable> actions = new HashMap<>(), alts = new HashMap<>();

        /** what a right click does, when it differs */
        void alt(int slot, Runnable action) { alts.put(slot, action); }

        void add(int slot, String item, String name, String help, boolean glow, Runnable action) {
            ItemStack stack = new ItemStack(Registries.ITEM.get(Identifier.ofVanilla(item)));
            stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name).styled(s -> s.withItalic(false).withColor(glow ? Formatting.GREEN : Formatting.WHITE)));
            if (!help.isEmpty()) stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal(help).styled(s -> s.withItalic(false).withColor(Formatting.GRAY)))));
            if (glow) stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            items.setStack(slot, stack);
            if (action != null) actions.put(slot, action);
        }

        void put(int slot, ItemStack stack, Runnable action) {
            items.setStack(slot, stack.copy());
            if (action != null) actions.put(slot, action);
        }

        void show(ServerPlayerEntity p, String title) {
            p.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, player) ->
                new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X6, syncId, inventory, items, 6) {
                    @Override
                    public void onSlotClick(int slot, int button, SlotActionType type, PlayerEntity who) {
                        Runnable action = button == 1 && alts.containsKey(slot) ? alts.get(slot) : actions.get(slot);
                        if (action != null && type == SlotActionType.PICKUP) {
                            p.getEntityWorld().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.6f, 1);
                            // opening the next menu from inside this click confuses the game, so it waits for the end of the tick
                            CLICKS.add(action);
                        }
                        syncState(); // puts the "picked up" item back
                    }

                    @Override public ItemStack quickMove(PlayerEntity who, int slot) { return ItemStack.EMPTY; }
                }, Text.literal(title)));
        }
    }

    private static final java.util.ArrayDeque<Runnable> CLICKS = new java.util.ArrayDeque<>();

    static void runClicks() {
        while (!CLICKS.isEmpty()) {
            try { CLICKS.poll().run(); } catch (Throwable t) { t.printStackTrace(); }
        }
    }

    static void practice(ServerPlayerEntity p) {
        Page page = new Page();
        int pvp = 0, drill = 18;
        page.add(52, "anvil", "Custom kit", "Build your own", true, () -> CustomKit.open(p));
        page.add(53, "ender_eye", "Twists", "Crazy rules", true, () -> Twists.menu(p));
        for (Catalog.Entry e : Catalog.MODES) {
            page.add(e.pvp() ? pvp++ : drill++, e.icon(), e.title(), e.help(), false,
                () -> mode(p, e, e.variants().length == 0 ? "" : e.variants()[0], "random", 1));
        }
        page.add(45, "barrier", "Stop practice", "", false, () -> { p.closeHandledScreen(); Practice.pick(p, "stop", "", ""); });
        page.add(46, "book", "My records", "", false, () -> { p.closeHandledScreen(); Practice.stats(p); });
        page.add(47, "grass_block", "Step Block", "Party game", false, () -> StepBlock.menu(p));
        page.add(48, "comparator", "Settings", "Free practice, bot abilities...", false, () -> settings(p));
        page.show(p, "Practice  (top: PvP, below: drills)");
    }

    private static void settings(ServerPlayerEntity p) {
        Page page = new Page();
        String[][] settings = {{"nofall", "No fall damage"}, {"god", "Take no damage"}, {"fkey", "F resets"}, {"maps", "Random maps"}, {"layout", "10s layout timer"},
            {"botcrit", "Bot crits"}, {"botweb", "Bot webs and lava"}, {"botbuild", "Bot builds up"}, {"botpearl", "Bot pearls"}, {"botheal", "Bot heals"},
            {"free", "Free practice (endless)"}, {"botkit", "Bot uses kit tricks"}};
        for (int i = 0; i < settings.length; i++) {
            String key = settings[i][0];
            boolean on = Practice.setting(p.getUuid(), key);
            page.add(10 + i + i / 7 * 2, on ? "lime_dye" : "gray_dye", settings[i][1] + (on ? ": ON" : ": OFF"), "Click to change", on, () -> {
                Practice.set(p.getUuid(), key, !on);
                settings(p);
            });
        }
        page.add(45, "arrow", "Back", "", false, () -> practice(p));
        page.show(p, "Settings");
    }

    private static void mode(ServerPlayerEntity p, Catalog.Entry e, String variant, String map, int diff) {
        Page page = new Page();
        String[] variants = e.variants();
        for (int i = 0; i < variants.length; i++) {
            String v = variants[i];
            page.add(i, e.icon(), e.labels()[i], "", v.equals(variant), () -> {
                if (v.equals("custom")) CustomKit.open(p);
                else mode(p, e, v, map, diff);
            });
        }
        String[] maps = Catalog.maps(e.id());
        if (maps.length > 1) {
            for (int i = 0; i <= maps.length; i++) {
                String m = i == 0 ? "random" : maps[i - 1];
                page.add(18 + i, "filled_map", "Map: " + m, "", m.equals(map), () -> mode(p, e, variant, m, diff));
            }
        }
        if (Catalog.levels(e.id())) {
            String[] wool = {"lime_wool", "yellow_wool", "red_wool", "black_wool", "white_wool"};
            for (int i = 0; i < (e.pvp() ? 5 : 3); i++) {
                int level = i;
                page.add((e.pvp() ? 29 : 30) + i, wool[i], Catalog.DIFFICULTIES[i], e.pvp() ? Catalog.LEVEL_HELP[i] : "", diff == i, () -> mode(p, e, variant, map, level));
            }
        }
        page.add(45, "arrow", "Back", "", false, () -> practice(p));
        page.add(49, "emerald_block", "START", e.title(), true, () -> {
            p.closeHandledScreen();
            Practice.pick(p, e.id(), variant + ":" + map, "" + diff);
        });
        page.show(p, e.title());
    }

    static void step(ServerPlayerEntity p, boolean color, int seconds) {
        Page page = new Page();
        int slot = 0;
        StringBuilder chosen = new StringBuilder();
        List<ServerPlayerEntity> online = p.getEntityWorld().getServer().getPlayerManager().getPlayerList();
        for (ServerPlayerEntity other : online) {
            if (slot >= 27) break;
            boolean in = StepBlock.inLobby(other.getUuid());
            String name = other.getGameProfile().name();
            if (in) chosen.append(name).append(',');
            page.add(slot++, in ? "player_head" : "skeleton_skull", name, in ? "Playing - click to remove" : "Click to add", in, () -> {
                StepBlock.toggle(other.getUuid());
                step(p, color, seconds);
            });
        }
        page.add(30, "name_tag", "Letter mode", "", !color, () -> step(p, false, seconds));
        page.add(32, "red_wool", "Color mode", "", color, () -> step(p, true, seconds));
        int[] times = {30, 45, 60, 90, 120};
        for (int i = 0; i < times.length; i++) {
            int time = times[i];
            page.add(38 + i, "clock", time + "s to prepare", "", seconds == time, () -> step(p, color, time));
        }
        page.add(49, "emerald_block", "START", chosen.length() == 0 ? "Add a player first" : "", true, () -> {
            if (chosen.length() == 0) return;
            p.closeHandledScreen();
            StepBlock.pick(p, color ? "color" : "letter", "" + seconds, chosen.toString());
        });
        page.show(p, "Step Block");
    }
}
