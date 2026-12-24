package com.scriptedsmp.client;

import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Step Block setup: who plays, letters or colours, and the break between rounds. */
public final class StepScreen extends GradientScreen {
    private final List<String> names = new ArrayList<>();
    private final List<Boolean> in = new ArrayList<>();
    private boolean color;
    private int cooldown = 60;
    private int page;

    /** data: name:1,name:0 */
    public StepScreen(String data) {
        super("Step Block");
        for (String part : data.split(",")) {
            String[] a = part.split(":");
            if (a.length != 2) continue;
            names.add(a[0]);
            in.add(a[1].equals("1"));
        }
    }

    @Override
    protected void draw(DrawContext g) {
        long picked = in.stream().filter(b -> b).count();
        title(g, "STEP BLOCK", picked + " playing - click names to add or remove");
        int per = 12;
        for (int i = page * per; i < Math.min(names.size(), (page + 1) * per); i++) {
            int k = i, at = i - page * per;
            button(g, "p" + i, names.get(i), 40 + (at % 3) * 114, 38 + (at / 3) * 22, 110, 18, in.get(i), () -> in.set(k, !in.get(k)));
        }
        boolean all = picked == names.size();
        button(g, "all", all ? "Clear all" : "Add all", 154, 128, 110, 18, false, () -> in.replaceAll(b -> !all));
        if (names.size() > per) button(g, "more", "More >", 268, 128, 72, 18, false, () -> page = (page + 1) % ((names.size() + per - 1) / per));

        button(g, "letter", "Letter mode", 94, 154, 114, 22, !color, () -> color = false);
        button(g, "color", "Color mode", 212, 154, 114, 22, color, () -> color = true);

        g.drawCenteredTextWithShadow(textRenderer, "Time to prepare", W / 2, 182, 0xFFB9BCD6);
        int[] times = {30, 45, 60, 90, 120};
        for (int i = 0; i < times.length; i++) {
            int time = times[i];
            button(g, "t" + time, time + "s", 82 + i * 52, 193, 48, 18, cooldown == time, () -> cooldown = time);
        }

        button(g, "start", "START", 130, 220, 160, 28, true, () -> {
            StringBuilder who = new StringBuilder();
            for (int i = 0; i < names.size(); i++) if (in.get(i)) who.append(names.get(i)).append(',');
            if (who.length() > 0) send("step|" + (color ? "color" : "letter") + "|" + cooldown + "|" + who);
        });
    }
}
