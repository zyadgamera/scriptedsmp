package com.scriptedsmp.client;

import com.scriptedsmp.Catalog;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Page 1: pick a mode. Page 2: pick its options and difficulty. */
public final class PracticeScreen extends GradientScreen {
    private Catalog.Entry chosen;
    private String variant = "";
    private static int difficulty = 1;

    public PracticeScreen() { super("Practice"); }

    private static ItemStack icon(Catalog.Entry e) {
        return new ItemStack(Registries.ITEM.get(Identifier.ofVanilla(e.icon())));
    }

    private void open(Catalog.Entry e) {
        chosen = e;
        variant = e == null || e.variants().length == 0 ? "" : e.variants()[0];
        newPage();
    }

    @Override
    protected void draw(DrawContext g) {
        if (chosen == null) modes(g);
        else options(g);
    }

    private void modes(DrawContext g) {
        title(g, "PRACTICE", "pick a mode");
        for (int i = 0; i < Catalog.MODES.length; i++) {
            Catalog.Entry e = Catalog.MODES[i];
            int row = i / 5, inRow = Math.min(5, Catalog.MODES.length - row * 5);
            int x = (W - (inRow * 80 - 4)) / 2 + (i % 5) * 80, y = 38 + row * 68;
            int lift = Math.round(tile(g, e.id(), x, y, 76, 62, false, () -> open(e)) * 2);
            g.getMatrices().pushMatrix();
            g.getMatrices().translate(x + 22, y + 6 - lift);
            g.getMatrices().scale(2, 2);
            g.drawItem(icon(e), 0, 0);
            g.getMatrices().popMatrix();
            g.drawCenteredTextWithShadow(textRenderer, e.title(), x + 38, y + 47 - lift, 0xFFFFFFFF);
        }
    }

    private void options(DrawContext g) {
        title(g, chosen.title().toUpperCase(), chosen.help());
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(W / 2f - 20, 38);
        g.getMatrices().scale(2.5f, 2.5f);
        g.drawItem(icon(chosen), 0, 0);
        g.getMatrices().popMatrix();

        int n = chosen.variants().length;
        for (int i = 0; i < n; i++) {
            int row = i / 5, inRow = Math.min(5, n - row * 5);
            int w = 80, x = (W - (inRow * (w + 4) - 4)) / 2 + (i % 5) * (w + 4), y = 92 + row * 24;
            String v = chosen.variants()[i];
            button(g, chosen.id() + v, chosen.labels()[i], x, y, w, 20, v.equals(variant), () -> variant = v);
        }

        g.drawCenteredTextWithShadow(textRenderer, "Difficulty", W / 2, 150, 0xFFB9BCD6);
        for (int i = 0; i < 3; i++) {
            int level = i;
            button(g, "diff" + i, Catalog.DIFFICULTIES[i], 86 + i * 84, 163, 80, 22, difficulty == i, () -> difficulty = level);
        }

        button(g, "start", "START", 130, 200, 160, 28, true,
            () -> send("practice|" + chosen.id() + "|" + variant + "|" + difficulty));
        button(g, "back", "Back", 130, 234, 78, 18, false, () -> open(null));
        button(g, "stop", "Stop practice", 212, 234, 78, 18, false, () -> send("practice|stop||0"));
    }
}
