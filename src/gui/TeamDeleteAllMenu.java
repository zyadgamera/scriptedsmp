package vexbot.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_3917;
import net.minecraft.class_747;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.command.VexBotCommand;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;

public final class TeamDeleteAllMenu extends VexMenu {
   private static final int SIZE = 27;
   private static final int SLOT_CONFIRM = 11;
   private static final int SLOT_INFO = 13;
   private static final int SLOT_CANCEL = 15;
   private final class_1277 container = new class_1277(27);
   private final MinecraftServer server;
   private final boolean finalStep;

   public static void open(class_3222 viewer, MinecraftServer server, boolean finalStep) {
      viewer.method_17355(
         new class_747(
            (id, inv, p) -> new TeamDeleteAllMenu(id, inv, server, finalStep), VexText.literal(finalStep ? "Just to confirm..." : "Delete ALL teams?")
         )
      );
   }

   private TeamDeleteAllMenu(int id, class_1661 inv, MinecraftServer server, boolean finalStep) {
      super(class_3917.field_17326, id, inv);
      BukkitCompat.setMenuPlayer(this, inv);
      this.server = server;
      this.finalStep = finalStep;
      List<String> names = new ArrayList<>(TeamManager.teamNames());
      names.sort(String.CASE_INSENSITIVE_ORDER);
      int bots = 0;

      for (String n : names) {
         TeamManager.BotTeam t = TeamManager.get(n);
         if (t != null) {
            bots += t.getBotNames().size();
         }
      }

      class_1799 filler = item(McCompat.pane(finalStep ? class_1767.field_7964 : class_1767.field_7944), " ");

      for (int i = 0; i < 27; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      List<String> info = new ArrayList<>();
      info.add("§7Teams: §f" + names.size() + "§7 · bots left teamless: §f" + bots);

      for (int i = 0; i < Math.min(names.size(), 12); i++) {
         info.add("§8• §e" + names.get(i));
      }

      if (names.size() > 12) {
         info.add("§8…and " + (names.size() - 12) + " more");
      }

      info.add("§cSettings, orders, targets, alliances and horns go too.");
      info.add("§cThis cannot be undone.");
      this.container
         .method_5447(
            13, item(class_1802.field_8626, finalStep ? "§4§lJust to confirm — delete every team?" : "§c§lDelete ALL teams?", info.toArray(String[]::new))
         );
      this.container
         .method_5447(
            11,
            item(
               McCompat.pane(class_1767.field_7961),
               finalStep ? "§a§l✔ Yes, delete them all" : "§a✔ I'm sure",
               finalStep ? "§7Deletes every team now." : "§7One more confirmation follows."
            )
         );
      this.container.method_5447(15, item(McCompat.pane(class_1767.field_7964), "§c✖ Cancel", "§7Keep every team."));

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new KitListMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(inv, col, 8 + col * 18, 142));
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId < 0 || slotId >= 27 || this.isPlainClick()) {
         if (player instanceof class_3222 sp) {
            if (slotId == 15) {
               sp.method_7346();
               sp.method_64398(VexText.literal(sp, "[VexBot] §7Cancelled — no teams were deleted."));
            } else if (slotId == 11) {
               if (!this.finalStep) {
                  open(sp, this.server, true);
               } else {
                  sp.method_7346();
                  int n = VexBotCommand.deleteAllTeams(this.server);
                  sp.method_64398(
                     VexText.literal(
                        sp,
                        n == 0
                           ? "[VexBot] §7There were no teams to delete."
                           : "[VexBot] §aDeleted all §e" + n + "§a team(s). (Bots themselves are not removed.)"
                     )
                  );
               }
            } else {
               if (slotId >= 27 || slotId < 0) {
                  this.vanillaClick(slotId, button, player);
               }
            }
         }
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private static class_1799 item(class_1792 icon, String name, String... lore) {
      class_1799 s = new class_1799(icon);
      s.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      if (lore.length > 0) {
         List<class_2561> lines = new ArrayList<>();

         for (String l : lore) {
            lines.add(VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false)));
         }

         s.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return s;
   }
}
