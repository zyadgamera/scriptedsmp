package vexbot.gui;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_3914;
import net.minecraft.class_747;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexAnvilMenu;
import vexbot.i18n.VexText;

public final class SearchAnvilMenu extends VexAnvilMenu {
   private final MinecraftServer server;
   private final Consumer<String> onSearch;
   private final Runnable onCancel;
   private String text = "";
   private boolean finished = false;

   private SearchAnvilMenu(int id, class_1661 inv, MinecraftServer server, Consumer<String> onSearch, Runnable onCancel) {
      super(id, inv, class_3914.field_17304);
      BukkitCompat.setMenuPlayer(this, inv);
      this.server = server;
      this.onSearch = onSearch;
      this.onCancel = onCancel;
      this.field_22480.method_5447(0, marker());
   }

   public static void open(class_3222 viewer, MinecraftServer server, String title, Consumer<String> onSearch, Runnable onCancel) {
      viewer.method_17355(new class_747((id, inv, p) -> new SearchAnvilMenu(id, inv, server, onSearch, onCancel), VexText.literal(title)));
   }

   public boolean method_7625(String name) {
      this.text = name == null ? "" : name.trim();
      this.method_24928();
      return true;
   }

   public void method_24928() {
      if (this.text.isEmpty()) {
         this.field_22479.method_5447(0, class_1799.field_8037);
      } else {
         class_1799 s = new class_1799(class_1802.field_8251);
         s.method_57379(class_9334.field_49631, VexText.literal("§aSearch: §f" + this.text).method_10862(class_2583.field_24360.method_10978(false)));
         s.method_57379(
            class_9334.field_49632,
            new class_9290(List.of(VexText.literal("§7Click to search, or press Esc.").method_10862(class_2583.field_24360.method_10978(false))))
         );
         this.field_22479.method_5447(0, s);
      }
   }

   @Override
   protected boolean interceptClick(int slotId, boolean plainClick, class_1657 player) {
      if (slotId == 0 || slotId == 1) {
         return true;
      } else if (slotId != 2) {
         return false;
      } else {
         if (plainClick && !this.field_22479.method_5438(0).method_7960()) {
            this.finish(this.text);
         }

         return true;
      }
   }

   protected boolean method_24927(class_1657 player, boolean hasStack) {
      return hasStack;
   }

   protected void method_24923(class_1657 player, class_1799 stack) {
      this.method_34254(class_1799.field_8037);
      this.finish(this.text);
   }

   public class_1799 method_7601(class_1657 player, int index) {
      return class_1799.field_8037;
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public void method_7595(class_1657 player) {
      if (isMarker(this.method_34255())) {
         this.method_34254(class_1799.field_8037);
      }

      for (int i = 0; i < this.field_22480.method_5439(); i++) {
         class_1799 s = this.field_22480.method_5441(i);
         if (!s.method_7960() && !isMarker(s)) {
            if (player instanceof class_3222 sp && sp.method_14239()) {
               McCompat.drop(player, s, false);
            } else {
               McCompat.placeBack(player.method_31548(), s);
            }
         }
      }

      this.field_22480.method_5448();
      this.field_22479.method_5448();
      super.method_7595(player);
      class_1661 inv = player.method_31548();

      for (int ix = 0; ix < inv.method_5439(); ix++) {
         if (isMarker(inv.method_5438(ix))) {
            inv.method_5447(ix, class_1799.field_8037);
         }
      }

      if (!this.finished) {
         this.finish(this.text);
      }
   }

   private void finish(String query) {
      if (!this.finished) {
         this.finished = true;
         this.server.execute(() -> {
            if (query.isEmpty()) {
               this.onCancel.run();
            } else {
               this.onSearch.accept(query);
            }
         });
      }
   }

   private static class_1799 marker() {
      class_1799 paper = new class_1799(class_1802.field_8407);
      paper.method_57379(class_9334.field_49631, VexText.literal(""));
      return paper;
   }

   private static boolean isMarker(class_1799 s) {
      if (s != null && !s.method_7960()) {
         class_2561 name = (class_2561)s.method_58694(class_9334.field_49631);
         if (name == null) {
            return false;
         } else {
            return s.method_31574(class_1802.field_8407)
               ? name.getString().isEmpty()
               : s.method_31574(class_1802.field_8251) && name.getString().startsWith("§aSearch: ");
         }
      } else {
         return false;
      }
   }
}
