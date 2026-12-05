package vexbot.dialog;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.class_11407;
import net.minecraft.class_11416;
import net.minecraft.class_11417;
import net.minecraft.class_11419;
import net.minecraft.class_11424;
import net.minecraft.class_11426;
import net.minecraft.class_11432;
import net.minecraft.class_11435;
import net.minecraft.class_11437;
import net.minecraft.class_11438;
import net.minecraft.class_11442;
import net.minecraft.class_11444;
import net.minecraft.class_11519;
import net.minecraft.class_11520;
import net.minecraft.class_11521;
import net.minecraft.class_11524;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2487;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import net.minecraft.class_6880;
import net.minecraft.class_747;
import net.minecraft.class_11442.class_11443;
import vexbot.gui.SettingCategories;
import vexbot.gui.VexBotSettingsMenu;
import vexbot.settings.GameplaySettingsScope;
import vexbot.settings.SettingsCli;
import vexbot.tierlab.TierLab;

public final class SettingsDialog {
   public static final class_2960 CHANNEL = class_2960.method_60654("vexbot:settings_form");
   private static final String GO = "vxgo";
   private static final String CAT = "vxcat";
   private static final String PAGE = "vxpage";
   private static final int PER_PAGE = 7;
   private static final int TEXT_MAX = 64;
   private static final Set<String> HIDDEN = Set.of("spread-out");

   private SettingsDialog() {
   }

   private static String slot(int i) {
      return "s" + i;
   }

   public static void openCategories(class_3222 player) {
      show(player, buildCategories(visible(scopeOf(player))));
   }

   public static class_11419 buildCategories(List<SettingsCli.Entry> all) {
      List<class_11519> buttons = new ArrayList<>();

      for (String name : new LinkedHashSet<>(SettingCategories.ORDER)) {
         int n = 0;

         for (SettingsCli.Entry e : all) {
            if (SettingCategories.of(e.key()).equals(name)) {
               n++;
            }
         }

         if (n != 0) {
            buttons.add(button(name + "  §7" + n, SettingCategories.blurb(name), 200, "cat", name, 0));
         }
      }

      buttons.add(button("§7All settings, one per page", "Every setting in order", 200, "cat", "", 0));
      buttons.add(button("§7The old chest menu", "The 9x6 chest from 3.1.76", 200, "chest", "", 0));
      return new class_11426(
         common(class_2561.method_43470("§6VexBot Settings"), List.of(body("§7" + all.size() + " settings. Pick a category.")), List.of()),
         buttons,
         Optional.of(close()),
         1
      );
   }

   private static List<SettingsCli.Entry> rowsOf(GameplaySettingsScope scope, String category) {
      List<SettingsCli.Entry> rows = new ArrayList<>();

      for (SettingsCli.Entry e : visible(scope)) {
         if (category.isEmpty() || SettingCategories.of(e.key()).equals(category)) {
            rows.add(e);
         }
      }

      return rows;
   }

   private static List<SettingsCli.Entry> pageOf(GameplaySettingsScope scope, String category, int page) {
      List<SettingsCli.Entry> rows = rowsOf(scope, category);
      int pages = Math.max(1, (rows.size() + 7 - 1) / 7);
      int p = Math.max(0, Math.min(page, pages - 1));
      return rows.subList(p * 7, Math.min(rows.size(), (p + 1) * 7));
   }

   public static void openCategory(class_3222 player, String category, int page) {
      show(player, buildCategory(rowsOf(scopeOf(player), category), category, page));
   }

   public static class_11419 buildCategory(List<SettingsCli.Entry> rows, String category, int page) {
      int pages = Math.max(1, (rows.size() + 7 - 1) / 7);
      page = Math.max(0, Math.min(page, pages - 1));
      List<SettingsCli.Entry> shown = rows.subList(page * 7, Math.min(rows.size(), (page + 1) * 7));
      List<class_11424> inputs = new ArrayList<>(shown.size());

      for (int i = 0; i < shown.size(); i++) {
         inputs.add(new class_11424(slot(i), control(shown.get(i))));
      }

      List<class_11432> bodies = new ArrayList<>();
      String head = category.isEmpty() ? "All settings" : category;
      String blurb = category.isEmpty() ? "" : SettingCategories.blurb(category);
      bodies.add(body("§f" + head + "§7  -  page " + (page + 1) + " of " + pages + (blurb.isEmpty() ? "" : "\n§8" + blurb)));
      List<class_11519> buttons = new ArrayList<>();
      buttons.add(button("§aSave", "Apply the changes on this page", 98, "stay", category, page));
      if (page > 0) {
         buttons.add(button("§e< Back", "Save and go back a page", 98, "cat", category, page - 1));
      }

      if (page < pages - 1) {
         buttons.add(button("§eNext >", "Save and go on a page", 98, "cat", category, page + 1));
      }

      buttons.add(button("§7Categories", "Save and go back to the category list", 98, "home", category, page));
      return new class_11426(common(class_2561.method_43470("§6" + head), bodies, inputs), buttons, Optional.of(close()), 2);
   }

   public static void onSubmit(class_3222 player, SettingsDialog.Response response) {
      if (player != null && response != null) {
         if (!TierLab.onDialog(player, response)) {
            class_2168 source = player.method_64396();
            if (!class_2170.method_71774(class_2170.field_31839).method_75032(source)) {
               vexbot.VexBot.LOGGER.debug("[VexBot] ignoring a settings form from {} (not an operator)", player.method_5820());
            } else {
               String go = or(response.text("vxgo"), "home");
               String category = or(response.text("vxcat"), "");
               int page = parse(response.text("vxpage"));
               if (!"chest".equals(go)) {
                  GameplaySettingsScope scope = scopeOf(player);
                  int changed = 0;
                  List<SettingsCli.Entry> shown = pageOf(scope, category, page);

                  for (int i = 0; i < shown.size(); i++) {
                     SettingsCli.Entry e = shown.get(i);
                     String want;
                     if ("BOOL".equals(e.kind())) {
                        Boolean b = response.bool(slot(i));
                        if (b == null) {
                           continue;
                        }

                        want = b ? "on" : "off";
                     } else {
                        want = response.text(slot(i));
                     }

                     if (want != null && !want.isEmpty()) {
                        String have = SettingsCli.currentValue(scope, e.key());
                        if (have == null || !have.equalsIgnoreCase(want)) {
                           try {
                              SettingsCli.apply(source, scope, e.key(), want);
                              changed++;
                           } catch (Throwable var14) {
                              vexbot.VexBot.LOGGER.debug("[VexBot] settings form could not set {}={}: {}", new Object[]{e.key(), want, var14.toString()});
                           }
                        }
                     }
                  }

                  if (changed > 0 && vexbot.VexBot.SERVER != null) {
                     scope.persist(vexbot.VexBot.SERVER);
                  }
               }

               switch (go) {
                  case "chest":
                     openChest(player);
                     break;
                  case "home":
                     openCategories(player);
                     break;
                  default:
                     openCategory(player, category, page);
               }
            }
         }
      }
   }

   private static String or(String s, String fallback) {
      return s != null && !s.isEmpty() ? s : fallback;
   }

   private static int parse(String s) {
      try {
         return s == null ? 0 : Integer.parseInt(s.trim());
      } catch (Exception var2) {
         return 0;
      }
   }

   public static void openChest(class_3222 player) {
      player.method_17355(
         new class_747((containerId, inventory, p) -> new VexBotSettingsMenu(containerId, inventory), class_2561.method_43470("VexBot Settings"))
      );
   }

   private static class_11438 control(SettingsCli.Entry e) {
      String label = "§f" + VexBotSettingsMenu.displayName(e.key());
      String value = e.value() == null ? "" : e.value();
      if ("BOOL".equals(e.kind())) {
         return new class_11437(class_2561.method_43470(label), "on".equalsIgnoreCase(value), "on", "off");
      } else {
         List<String> options = e.values();
         if (options != null && !options.isEmpty() && options.size() <= 24) {
            List<class_11443> entries = new ArrayList<>(options.size());
            boolean matched = false;

            for (String o : options) {
               boolean initial = o.equalsIgnoreCase(value);
               matched |= initial;
               entries.add(new class_11443(o, Optional.of(class_2561.method_43470(o)), initial));
            }

            if (!matched && !entries.isEmpty()) {
               if (value.isEmpty()) {
                  class_11443 first = entries.get(0);
                  entries.set(0, new class_11443(first.comp_4348(), first.comp_4349(), true));
               } else {
                  String id = value.length() > 64 ? value.substring(0, 64) : value;
                  entries.add(0, new class_11443(id, Optional.of(class_2561.method_43470(id)), true));
               }
            }

            return new class_11442(160, entries, class_2561.method_43470(label), true);
         } else {
            return new class_11444(160, class_2561.method_43470(label), true, value.length() > 64 ? value.substring(0, 64) : value, 64, Optional.empty());
         }
      }
   }

   private static class_11519 button(String label, String tooltip, int width, String go, String category, int page) {
      class_2487 extra = new class_2487();
      extra.method_10582("vxgo", go);
      extra.method_10582("vxcat", category);
      extra.method_10582("vxpage", String.valueOf(page));
      class_11521 action = new class_11524(CHANNEL, Optional.of(extra));
      return new class_11519(
         new class_11416(
            class_2561.method_43470(label),
            tooltip != null && !tooltip.isEmpty() ? Optional.of(class_2561.method_43470("§7" + tooltip)) : Optional.empty(),
            width
         ),
         Optional.of(action)
      );
   }

   private static class_11519 close() {
      return new class_11519(new class_11416(class_2561.method_43470("§7Close"), 98), Optional.empty());
   }

   private static class_11432 body(String text) {
      return new class_11435(class_2561.method_43470(text), 300);
   }

   private static class_11417 common(class_2561 title, List<class_11432> bodies, List<class_11424> inputs) {
      return new class_11417(title, Optional.empty(), true, false, class_11520.field_60964, bodies, inputs);
   }

   private static void show(class_3222 player, class_11419 dialog) {
      class_11407 packet = new class_11407(class_6880.method_40223(dialog));
      ByteBuf probe = Unpooled.buffer();

      label40: {
         try {
            class_11407.field_60605.encode(probe, packet);
            break label40;
         } catch (Throwable var10) {
            vexbot.VexBot.LOGGER.warn("[VexBot] the settings dialog would not encode; falling back to the chest menu", var10);
            openChest(player);
         } finally {
            probe.release();
         }

         return;
      }

      try {
         player.field_13987.method_14364(packet);
      } catch (Throwable var9) {
         vexbot.VexBot.LOGGER.warn("[VexBot] could not show the settings dialog", var9);
         openChest(player);
      }
   }

   private static GameplaySettingsScope scopeOf(class_3222 player) {
      return GameplaySettingsScope.global();
   }

   private static List<SettingsCli.Entry> visible(GameplaySettingsScope scope) {
      List<SettingsCli.Entry> out = new ArrayList<>();

      for (SettingsCli.Entry e : SettingsCli.entries(scope)) {
         if (!HIDDEN.contains(e.key())) {
            out.add(e);
         }
      }

      return out;
   }

   public interface Response {
      Boolean bool(String var1);

      String text(String var1);
   }
}
