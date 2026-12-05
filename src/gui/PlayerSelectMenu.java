package vexbot.gui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2583;
import net.minecraft.class_3222;
import net.minecraft.class_3917;
import net.minecraft.class_747;
import net.minecraft.class_9290;
import net.minecraft.class_9296;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.kit.KitManager;

public class PlayerSelectMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int PLAYER_SLOTS = 45;
   private static final int SLOT_PREV = 45;
   private static final int SLOT_BACK = 49;
   private static final int SLOT_NEXT = 53;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final String kitName;
   private final int returnPage;
   private final class_3222 opener;
   private final UUID[] slotToPlayer = new UUID[54];
   private int page = 0;
   private int totalPages = 1;

   public PlayerSelectMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String kitName) {
      this(containerId, playerInventory, server, kitName, 0);
   }

   public PlayerSelectMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String kitName, int returnPage) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      this.kitName = kitName;
      this.returnPage = returnPage;
      this.opener = (class_3222)playerInventory.field_7546;
      this.refresh();

      for (int row = 0; row < 6; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new KitListMenu.LockedSlot(this.container, col + row * 9, 8 + col * 18, 18 + row * 18));
         }
      }

      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            this.method_7621(new class_1735(playerInventory, col + row * 9 + 9, 8 + col * 18, 103 + row * 18));
         }
      }

      for (int col = 0; col < 9; col++) {
         this.method_7621(new class_1735(playerInventory, col, 8 + col * 18, 161));
      }
   }

   private void refresh() {
      List<class_3222> sorted = new ArrayList<>();
      sorted.add(this.opener);
      this.server
         .method_3760()
         .method_14571()
         .stream()
         .filter(px -> !px.method_5667().equals(this.opener.method_5667()))
         .sorted(Comparator.comparing(px -> px.method_5477().getString()))
         .forEach(sorted::add);
      class_1799 filler = KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");
      this.totalPages = Math.max(1, (sorted.size() + 45 - 1) / 45);
      if (this.page >= this.totalPages) {
         this.page = this.totalPages - 1;
      }

      int start = this.page * 45;

      for (int i = 0; i < 45; i++) {
         int idx = start + i;
         if (idx < sorted.size()) {
            class_3222 p = sorted.get(idx);
            this.slotToPlayer[i] = p.method_5667();
            this.container.method_5447(i, this.makeHead(p));
         } else {
            this.slotToPlayer[i] = null;
            this.container.method_5447(i, filler.method_7972());
         }
      }

      for (int ix = 45; ix < 54; ix++) {
         this.container.method_5447(ix, filler.method_7972());
      }

      this.container.method_5447(49, KitListMenu.makeItem(class_1802.field_8107, "§f« Back to Kits", "§7Return to the kit list."));
      this.container.method_5447(45, this.page > 0 ? KitListMenu.makeItem(class_1802.field_8107, "§f« Previous page") : filler.method_7972());
      this.container.method_5447(53, this.page + 1 < this.totalPages ? KitListMenu.makeItem(class_1802.field_8107, "§fNext page »") : filler.method_7972());
   }

   private class_1799 makeHead(class_3222 player) {
      class_1799 head = new class_1799(class_1802.field_8575);
      head.method_57379(class_9334.field_49617, class_9296.method_73307(player.method_7334()));
      head.method_57379(
         class_9334.field_49631, VexText.literal("§a§l" + player.method_5477().getString()).method_10862(class_2583.field_24360.method_10978(false))
      );
      head.method_57379(
         class_9334.field_49632,
         new class_9290(List.of(VexText.literal("§7Click to give §e" + this.kitName).method_10862(class_2583.field_24360.method_10978(false))))
      );
      return head;
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (player instanceof class_3222 sp) {
         if (slotId == 49) {
            sp.method_17355(
               new class_747((id, inv, p) -> new KitListMenu(id, inv, this.server, KitListMenu.Mode.GIVE, this.returnPage), VexText.literal("Give a Kit"))
            );
         } else if (slotId == 45 && this.page > 0) {
            this.page--;
            this.refresh();
            this.method_34252();
         } else if (slotId == 53 && this.page + 1 < this.totalPages) {
            this.page++;
            this.refresh();
            this.method_34252();
         } else if (slotId >= 0 && slotId < 45) {
            UUID targetId = this.slotToPlayer[slotId];
            if (targetId != null) {
               class_3222 target = this.server.method_3760().method_14602(targetId);
               if (target != null && !target.method_31481()) {
                  boolean ok = KitManager.give(this.server, target, this.kitName);
                  player.method_7346();
                  sp.method_64398(
                     ok
                        ? VexText.literal("§a[VexBot] Gave kit §e" + this.kitName + " §ato §f" + target.method_5477().getString() + "§a.")
                        : VexText.literal("§c[VexBot] Kit §e" + this.kitName + " §cnot found.")
                  );
                  if (ok) {
                     target.method_64398(VexText.literal(target, "§6[VexBot] §fYou have been given kit §e" + this.kitName + "§f."));
                  }

                  this.vanillaClick(slotId, button, player);
               } else {
                  sp.method_64398(VexText.literal(sp, "§c[VexBot] That player is no longer online."));
                  this.refresh();
                  this.method_34252();
               }
            }
         }
      }
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int index) {
      return class_1799.field_8037;
   }
}
