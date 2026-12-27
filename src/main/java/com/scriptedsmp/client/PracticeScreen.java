package com.scriptedsmp.client;

import com.scriptedsmp.Catalog;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Home (four tall cards), then a section, then a mode's options. */
public final class PracticeScreen extends GradientScreen {
    private enum Page { HOME, MODES, PVP, OPTIONS, FRIEND, SETTINGS }

    /** texture, name, small line */
    private static final String[][] SECTIONS = {
        {"gamemodes", "Gamemodes", "12 drills"},
        {"pvp", "PvP", "Bot 1v1s"},
        {"friends", "Friends", "Duel someone"},
        {"stepblock", "Step Block", "Party game"},
        {"settings", "Settings", "Your rules"},
    };
    private static final int[] ACCENT = {0xFF9FD65C, 0xFFE8735A, 0xFF5CD6C0, 0xFFF2B455, 0xFF8FB8FF};
    private static final int ART_W = 270, ART_H = 480;
    private final float[] hover = new float[SECTIONS.length];
    private int[][] jag = new int[0][0];
    private int jagW, jagH;
    private static final String[][] SETTINGS = {
        {"nofall", "No fall damage"}, {"god", "Take no damage"}, {"fkey", "F resets"},
        {"maps", "Random maps"}, {"layout", "10s layout timer"}, {"botcrit", "Bot crits"},
        {"botweb", "Bot webs and lava"}, {"botbuild", "Bot builds up"}, {"botpearl", "Bot pearls"}, {"botheal", "Bot heals"}, {"free", "Free practice"}, {"botkit", "Bot uses kit tricks"}
    };

    private static int difficulty = 1;
    private final boolean[] on = new boolean[SETTINGS.length];
    private final List<String> friends = new ArrayList<>();
    private Page page;
    private Catalog.Entry chosen;
    private String variant = "", map = "random", friend = "";

    public PracticeScreen(String bits, String names) {
        super("Practice");
        for (int i = 0; i < on.length; i++) on[i] = i < bits.length() && bits.charAt(i) == '1';
        for (String name : names.split(",")) if (!name.isEmpty()) friends.add(name);
        page = Page.HOME;
    }

    private static ItemStack icon(String id) {
        return new ItemStack(Registries.ITEM.get(Identifier.ofVanilla(id)));
    }

    private void go(Page next) {
        page = next;
        newPage();
    }

    private void open(Catalog.Entry e) {
        chosen = e;
        variant = e.variants().length == 0 ? "" : e.variants()[0];
        map = "random";
        go(Page.OPTIONS);
    }

    @Override
    protected void draw(DrawContext g) {
        switch (page) {
            case HOME -> {} // drawn full screen
            case MODES -> modes(g, false);
            case PVP -> modes(g, true);
            case OPTIONS -> options(g);
            case FRIEND -> friend(g);
            case SETTINGS -> settings(g);
        }
    }

    @Override protected boolean fullScreen() { return page == Page.HOME; }

    /** the torn edges between panels; worked out once per window size */
    private void tear(int row) {
        if (jagW == width && jagH == height) return;
        jagW = width;
        jagH = height;
        int rows = height / row + 2, step = Math.max(1, width / 320);
        java.util.Random random = new java.util.Random(4);
        jag = new int[SECTIONS.length + 1][rows];
        for (int edge = 1; edge < SECTIONS.length; edge++) {
            int at = 0;
            for (int r = 0; r < rows; r++) {
                if (random.nextInt(3) > 0) at = Math.max(-2, Math.min(2, at + random.nextInt(3) - 1));
                jag[edge][r] = at * step;
            }
        }
    }

    @Override
    protected void drawFull(DrawContext g) {
        int n = SECTIONS.length, row = Math.max(5, height / 48);
        tear(row);

        // the panel under the mouse grows and the rest make room
        float total = 0;
        for (int i = 0; i < n; i++) total += 1 + 0.75f * hover[i];
        float[] edge = new float[n + 1];
        for (int i = 0; i < n; i++) edge[i + 1] = edge[i] + width * (1 + 0.75f * hover[i]) / total;
        int over = -1;
        for (int i = 0; i < n; i++) if (mx >= edge[i] && mx < edge[i + 1] && my >= 0 && my < height) over = i;
        for (int i = 0; i < n; i++) hover[i] += ((i == over ? 1 : 0) - hover[i]) * frame();

        g.fill(0, 0, width, height, 0xFF07070F);
        int widest = (int) (width * 1.75f / (n + 0.75f)) + 12;
        int artW = Math.max(widest, height * ART_W / ART_H + 1);
        int artH = artW * ART_H / ART_W;
        for (int i = 0; i < n; i++) {
            String[] section = SECTIONS[i];
            Identifier art = Identifier.of("scriptedsmp", "textures/gui/" + section[0] + ".png");
            int x0 = Math.round(edge[i]), x1 = Math.round(edge[i + 1]);
            // panels rise into place one after another when the menu opens
            int rise = Math.round((1 - ease((sincePage() - i * 45) / 320f)) * height * 0.25f);
            int artX = (x0 + x1 - artW) / 2, artY = (height - artH) / 2;
            for (int r = 0, y = rise; y < height; r++, y += row) {
                int a = x0 + jag[i][r % jag[i].length], b = x1 + jag[i + 1][r % jag[i + 1].length];
                int h = Math.min(row, height - y);
                g.drawTexture(RenderPipelines.GUI_TEXTURED, art, a, y, a - artX, y - rise - artY, b - a, h, artW, artH);
                float dim = 0.34f * (1 - hover[i]);
                float low = Math.max(0, (y - height * 0.55f) / (height * 0.45f));
                int shade = (int) ((1 - (1 - dim) * (1 - 0.9f * Math.min(1, low))) * 255);
                if (shade > 0) g.fill(a, y, b, y + h, shade << 24);
                if (i > 0) g.fill(a, y, a + 1, y + h, 0xFF000000);
            }
            float v = hover[i];

            int left = x0 + 7, room = x1 - x0 - 12;
            String name = section[1];
            float size = Math.min(1 + 0.45f * v, room / (float) textRenderer.getWidth(name));
            int baseY = height - 34 + rise;
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(left, baseY - 9 * size);
            g.getMatrices().scale(size, size);
            g.drawTextWithShadow(textRenderer, name, 0, 0, 0xFFFFFFFF);
            g.getMatrices().popMatrix();
            int line = Math.round(Math.min(18, room) + (room - Math.min(18, room)) * v);
            g.fill(left, baseY + 2, left + line, baseY + 4, ACCENT[i]);
            String small = section[2];
            float fit = Math.min(1, room / (float) textRenderer.getWidth(small));
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(left, baseY + 9);
            g.getMatrices().scale(fit, fit);
            g.drawTextWithShadow(textRenderer, small, 0, 0, mix(0xFF9A9CB0, 0xFFFFFFFF, v));
            g.getMatrices().popMatrix();

            int index = i;
            zone(x0, 0, x1 - x0, height, () -> pickSection(index));
        }
        g.drawTextWithShadow(textRenderer, "ScriptedSMP Practice", 9, 10, 0xFFFFFFFF);
    }

    private void pickSection(int index) {
        switch (index) {
            case 0 -> go(Page.MODES);
            case 1 -> go(Page.PVP);
            case 2 -> go(Page.FRIEND);
            case 3 -> send("util|step|-|-");
            default -> go(Page.SETTINGS);
        }
    }

    private void back(DrawContext g, Page to) {
        button(g, "back", "< Back", 6, 6, 56, 16, false, () -> go(to));
    }

    private void modes(DrawContext g, boolean pvp) {
        title(g, pvp ? "PVP" : "GAMEMODES", pvp ? "fight the bot or a friend" : "pick a drill");
        back(g, Page.HOME);
        List<Catalog.Entry> list = new ArrayList<>();
        for (Catalog.Entry e : Catalog.MODES) if (e.pvp() == pvp) list.add(e);
        int count = list.size() + (pvp ? 1 : 0);
        for (int i = 0; i < count; i++) {
            Catalog.Entry e = i < list.size() ? list.get(i) : null;
            int row = i / 6, inRow = Math.min(6, count - row * 6);
            int x = (W - (inRow * 69 - 3)) / 2 + (i % 6) * 69, y = 36 + row * 70;
            String key = e == null ? "friend" : e.id();
            int lift = Math.round(tile(g, key, x, y, 66, 66, false, () -> {
                if (e == null) go(Page.FRIEND); else open(e);
            }) * 2);
            if (!picture(g, key, x + 2, y + 2 - lift, 62, 46)) {
                g.getMatrices().pushMatrix();
                g.getMatrices().translate(x + 17, y + 8 - lift);
                g.getMatrices().scale(2, 2);
                g.drawItem(icon(e == null ? "player_head" : e.icon()), 0, 0);
                g.getMatrices().popMatrix();
            }
            String name = e == null ? "Friend Duel" : e.title();
            int wide = textRenderer.getWidth(name);
            float fit = Math.min(1f, 64f / wide);
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(x + 33, y + 53 - lift);
            g.getMatrices().scale(fit, fit);
            g.drawCenteredTextWithShadow(textRenderer, name, 0, 0, 0xFFFFFFFF);
            g.getMatrices().popMatrix();
        }
    }

    private static final java.util.Map<String, Boolean> PICTURES = new java.util.HashMap<>();

    /** the card's in-game picture, if there is one */
    private boolean picture(DrawContext g, String key, int x, int y, int w, int h) {
        var id = net.minecraft.util.Identifier.of("scriptedsmp", "textures/gui/mode/" + key + ".png");
        boolean there = PICTURES.computeIfAbsent(key, k -> net.minecraft.client.MinecraftClient.getInstance().getResourceManager().getResource(id).isPresent());
        if (there) g.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, w, h);
        return there;
    }

    private void options(DrawContext g) {
        title(g, chosen.title().toUpperCase(), chosen.help());
        back(g, chosen.pvp() ? Page.PVP : Page.MODES);

        int n = chosen.variants().length;
        for (int i = 0; i < n; i++) {
            int row = i / 5, inRow = Math.min(5, n - row * 5);
            int x = (W - (inRow * 82 - 4)) / 2 + (i % 5) * 82, y = 38 + row * 22;
            String v = chosen.variants()[i];
            button(g, chosen.id() + v, chosen.labels()[i], x, y, 78, 18, v.equals(variant), () -> {
                variant = v;
                if (v.equals("custom")) send("util|kit|-|-");
            });
        }

        String[] maps = Catalog.maps(chosen.id());
        if (maps.length > 1) {
            g.drawCenteredTextWithShadow(textRenderer, "Map", W / 2, 88, 0xFFB9BCD6);
            for (int i = 0; i <= maps.length; i++) {
                String m = i == 0 ? "random" : maps[i - 1];
                int row = i / 5, inRow = Math.min(5, maps.length + 1 - row * 5);
                int x = (W - (inRow * 82 - 4)) / 2 + (i % 5) * 82, y = 99 + row * 21;
                button(g, "map" + m, m, x, y, 78, 17, m.equals(map), () -> map = m);
            }
        }

        int levels = chosen.pvp() ? 5 : 3;
        if (Catalog.levels(chosen.id())) {
            g.drawCenteredTextWithShadow(textRenderer, "Difficulty", W / 2, 148, 0xFFB9BCD6);
            for (int i = 0; i < levels; i++) {
                int level = i;
                button(g, "diff" + i, Catalog.DIFFICULTIES[i], (W - (levels * 68 - 4)) / 2 + i * 68, 160, 64, 22,
                    Math.min(difficulty, levels - 1) == i, () -> difficulty = level);
            }
        }

        if (chosen.pvp() && Catalog.levels(chosen.id())) {
            g.drawCenteredTextWithShadow(textRenderer, Catalog.LEVEL_HELP[Math.min(difficulty, levels - 1)], W / 2, 185, 0xFF8F93B8);
        }

        button(g, "start", "START", 130, 196, 160, 28, true, () -> send("practice|" + chosen.id() + "|" + variant + ":" + map
            + "|" + Math.min(difficulty, levels - 1)));
        button(g, "stop", "Stop practice", 154, 234, 112, 18, false, () -> send("practice|stop||0"));
    }

    private void friend(DrawContext g) {
        title(g, "FRIEND DUEL", friends.isEmpty() ? "nobody else is online" : "pick a player, then a kit");
        back(g, Page.HOME);
        for (int i = 0; i < Math.min(friends.size(), 12); i++) {
            String name = friends.get(i);
            button(g, "f" + i, name, 40 + (i % 3) * 114, 40 + (i / 3) * 22, 110, 18, name.equals(friend), () -> friend = name);
        }
        if (friend.isEmpty()) return;
        g.drawCenteredTextWithShadow(textRenderer, "Kit", W / 2, 134, 0xFFB9BCD6);
        for (int i = 0; i < Catalog.DUEL_KITS.length; i++) {
            String[] kit = Catalog.DUEL_KITS[i];
            button(g, "kit" + i, kit[1], 4 + (i % 7) * 59, 146 + (i / 7) * 24, 57, 20, false,
                () -> send("duel|" + friend + "|" + kit[0] + "|-"));
        }
    }

    private void settings(DrawContext g) {
        title(g, "SETTINGS", "saved for next time");
        back(g, Page.HOME);
        for (int i = 0; i < SETTINGS.length; i++) {
            int k = i;
            button(g, SETTINGS[i][0], SETTINGS[i][1] + (on[i] ? ": ON" : ": OFF"), 40 + (i % 2) * 172, 40 + (i / 2) * 30, 168, 24, on[i], () -> {
                on[k] = !on[k];
                net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                    new com.scriptedsmp.Net.Pick("set|" + SETTINGS[k][0] + "|" + (on[k] ? 1 : 0) + "|-"));
            });
        }
        button(g, "kit", "Custom kit", 340, 6, 74, 16, false, () -> send("util|kit|-|-"));
        button(g, "twist", "Twists", 276, 6, 60, 16, false, () -> send("util|twist|-|-"));
        button(g, "stats", "My records", 100, 230, 108, 22, false, () -> send("util|stats|-|-"));
        button(g, "layout", "Reset layouts", 212, 230, 108, 22, false, () -> send("util|layout|-|-"));
        g.drawCenteredTextWithShadow(textRenderer, "Rebind reset: Controls > Swap Item With Offhand", W / 2, 234, 0xFFB9BCD6);
    }
}
