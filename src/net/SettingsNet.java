package vexbot.net;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.class_2170;
import net.minecraft.class_2540;
import net.minecraft.class_3222;
import vexbot.gui.SettingCategories;
import vexbot.gui.VexBotSettingsMenu;
import vexbot.i18n.VexText;
import vexbot.platform.Internals;
import vexbot.settings.GameplaySettingsScope;
import vexbot.settings.SettingsCli;

public final class SettingsNet {
   private static final Set<String> HIDDEN = Set.of("spread-out");

   private SettingsNet() {
   }

   private static String trim(String text, int max) {
      if (text == null) {
         return "";
      } else {
         return text.length() <= max ? text : text.substring(0, Math.max(0, max - 3)) + "...";
      }
   }

   public static SettingsSnapshot snapshot(GameplaySettingsScope scope, String scopeLabel) {
      List<SettingsCli.Entry> entries = SettingsCli.entries(scope);
      List<SettingsSnapshot.Row> rows = new ArrayList<>(entries.size());

      for (SettingsCli.Entry e : entries) {
         if (!HIDDEN.contains(e.key())) {
            rows.add(
               new SettingsSnapshot.Row(
                  SettingCategories.of(e.key()), e.key(), VexBotSettingsMenu.displayName(e.key()), trim(e.description(), 160), e.kind(), trim(e.value(), 128)
               )
            );
         }
      }

      List<SettingsSnapshot.Category> cats = new ArrayList<>();

      for (String name : new LinkedHashSet<>(SettingCategories.ORDER)) {
         int n = 0;

         for (SettingsSnapshot.Row r : rows) {
            if (r.category().equals(name)) {
               n++;
            }
         }

         cats.add(new SettingsSnapshot.Category(SettingCategories.section(name), name, SettingCategories.blurb(name), n));
      }

      return new SettingsSnapshot(scopeLabel, cats, rows);
   }

   public static boolean send(class_3222 player, String teamName) {
      if (player != null && Internals.get().hasSettingsClient(player)) {
         GameplaySettingsScope scope = teamName != null ? GameplaySettingsScope.forTeam(teamName) : GameplaySettingsScope.global();
         SettingsSnapshot snapshot = snapshot(scope, teamName == null ? "global" : teamName);
         if (!encodes(snapshot)) {
            return false;
         } else {
            Internals.get().sendSettings(player, snapshot);
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean encodes(SettingsSnapshot snapshot) {
      class_2540 probe = new class_2540(Unpooled.buffer());

      boolean var3;
      try {
         SettingsSnapshot.CODEC.encode(probe, snapshot);
         return true;
      } catch (Throwable var7) {
         vexbot.VexBot.LOGGER.warn("[VexBot] the settings snapshot would not encode; the player gets the server-drawn menu instead", var7);
         var3 = false;
      } finally {
         probe.release();
      }

      return var3;
   }

   public static void click(class_3222 player, SettingsClick click) {
      if (player != null && click != null) {
         if (!class_2170.method_71774(class_2170.field_31839).method_75032(player.method_64396())) {
            vexbot.VexBot.LOGGER.debug("[VexBot] ignoring a settings click from {} (not an operator)", player.method_5820());
         } else {
            GameplaySettingsScope scope = GameplaySettingsScope.global();
            String err = SettingsCli.click(scope, click.key(), click.forward(), click.big());
            if (err != null) {
               player.method_64398(VexText.literal(player, "§c[VexBot] " + err));
            }

            if (vexbot.VexBot.SERVER != null) {
               scope.persist(vexbot.VexBot.SERVER);
            }

            send(player, null);
         }
      }
   }
}
