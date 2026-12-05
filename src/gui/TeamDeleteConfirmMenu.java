package vexbot.gui;

import java.util.Arrays;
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
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3917;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;

public final class TeamDeleteConfirmMenu extends VexMenu {
   private static final int SIZE = 27;
   private static final int SLOT_CONFIRM = 11;
   private static final int SLOT_CANCEL = 15;
   private final class_1277 container = new class_1277(27);
   private final String teamName;

   public TeamDeleteConfirmMenu(int containerId, class_1661 playerInventory, String teamName) {
      super(class_3917.field_17326, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.teamName = teamName;
      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 0; i < 27; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      this.container
         .method_5447(
            11,
            makeItem(
               McCompat.pane(class_1767.field_7961),
               "§a✔ Confirm Delete",
               "§7This will permanently delete",
               "§7team §e" + teamName + "§7.",
               "§cThis cannot be undone!"
            )
         );
      this.container.method_5447(13, makeItem(class_1802.field_8077, "§c⚠ Delete Team: §e" + teamName, "§7Are you sure you want to", "§7delete this team?"));
      this.container.method_5447(15, makeItem(McCompat.pane(class_1767.field_7964), "§c✖ Cancel", "§7Keep the team."));

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new TeamDeleteConfirmMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 142));
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (slotId == 11) {
         TeamManager.delete(this.teamName);
         if (player instanceof class_3222 sp) {
            class_3218 srv = sp.method_51469();
            if (srv instanceof class_3218) {
               MinecraftServer srvx = srv.method_8503();
               if (srvx != null) {
                  vexbot.SettingsPersistence.save(srvx);
               }

               sp.method_64398(VexText.literal("[VexBot] §aDeleted team §e" + this.teamName + "§a. (Its bots are still in the world.)"));
            }
         }

         player.method_7346();
      } else if (slotId == 15) {
         player.method_7346();
      } else {
         this.vanillaClick(slotId, button, player);
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   private static class_1799 makeItem(class_1792 item, String name, String... lore) {
      class_1799 stack = new class_1799(item);
      stack.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      if (lore.length > 0) {
         List<class_2561> lines = Arrays.stream(lore).map(l -> VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false))).toList();
         stack.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return stack;
   }

   private static final class LockedSlot extends class_1735 {
      LockedSlot(class_1277 c, int i, int x, int y) {
         super(c, i, x, y);
      }

      public boolean method_7674(class_1657 p) {
         return false;
      }

      public boolean method_7680(class_1799 s) {
         return false;
      }
   }
}
