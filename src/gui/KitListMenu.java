package vexbot.gui;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
import vexbot.compat.McCompat;
import vexbot.compat.VexMenu;
import vexbot.i18n.VexText;
import vexbot.kit.KitCli;
import vexbot.kit.KitManager;
import vexbot.kit.KitPotion;
import vexbot.kit.KitShareCodec;
import vexbot.team.TeamManager;

public class KitListMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int GRID_SLOTS = 45;
   private static final int SLOT_PREV = 45;
   private static final int SLOT_INFO = 49;
   private static final int SLOT_NEXT = 53;
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final KitListMenu.Mode mode;
   private final List<String> kits;
   private final String teamName;
   private int page = 0;

   public KitListMenu(int containerId, class_1661 playerInventory, MinecraftServer server, KitListMenu.Mode mode) {
      this(containerId, playerInventory, server, mode, 0, null);
   }

   public KitListMenu(int containerId, class_1661 playerInventory, MinecraftServer server, KitListMenu.Mode mode, int startPage) {
      this(containerId, playerInventory, server, mode, startPage, null);
   }

   public KitListMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String teamName) {
      this(containerId, playerInventory, server, KitListMenu.Mode.GIVE_TEAM, 0, teamName);
   }

   public KitListMenu(int containerId, class_1661 playerInventory, MinecraftServer server, KitListMenu.Mode mode, int startPage, String teamName) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      this.mode = mode;
      this.kits = KitManager.list(server);
      this.page = startPage;
      this.teamName = teamName;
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
      class_1799 filler = makeItem(McCompat.pane(class_1767.field_7944), " ");

      for (int i = 45; i < 54; i++) {
         this.container.method_5447(i, filler.method_7972());
      }

      int totalPages = Math.max(1, (int)Math.ceil(this.kits.size() / 45.0));
      this.container
         .method_5447(49, makeItem(class_1802.field_8407, "§fPage §e" + (this.page + 1) + " §f/ §e" + totalPages, "§7" + this.kits.size() + " kit(s) saved"));
      this.container.method_5447(45, this.page > 0 ? makeItem(class_1802.field_8107, "§f« Previous page") : filler.method_7972());
      this.container.method_5447(53, this.page + 1 < totalPages ? makeItem(class_1802.field_8107, "§fNext page »") : filler.method_7972());
      int start = this.page * 45;

      for (int i = 0; i < 45; i++) {
         int idx = start + i;
         if (idx < this.kits.size()) {
            String name = this.kits.get(idx);
            int count = KitManager.countItems(this.server, name);
            class_1799 iconStack = KitManager.loadIcon(this.server, name);
            if (this.mode == KitListMenu.Mode.DELETE) {
               this.container.method_5447(i, applyLabel(iconStack, "§e§l" + name, "§7" + count + " item(s)", "§c§lClick to delete"));
            } else if (this.mode == KitListMenu.Mode.GIVE_TEAM) {
               TeamManager.BotTeam team = TeamManager.get(this.teamName);
               int botCount = team != null ? team.getBotNames().size() : 0;
               int humCount = team != null ? team.getPlayerNames().size() : 0;
               this.container
                  .method_5447(
                     i,
                     applyLabel(
                        iconStack,
                        "§e§l" + name,
                        "§7" + count + " item(s)",
                        "§a§lClick to give to team §e§l" + this.teamName,
                        "§7" + botCount + " bot(s), §f" + humCount + " §7player(s) on roster"
                     )
                  );
            } else if (this.mode == KitListMenu.Mode.GIVE_ALL) {
               int online = this.countOnlineRecipients();
               this.container
                  .method_5447(
                     i,
                     applyLabel(
                        iconStack,
                        "§e§l" + name,
                        "§7" + count + " item(s)",
                        "§a§lClick to give to everyone online",
                        "§7" + online + " §7player(s) + bot(s) in world"
                     )
                  );
            } else if (this.mode == KitListMenu.Mode.ICON) {
               String iconHint = iconStack.method_7960() ? "§7No icon set" : "§7Icon: §f" + iconStack.method_7964().getString();
               this.container.method_5447(i, applyLabel(iconStack, "§e§l" + name, "§7" + count + " item(s)", iconHint, "§e§lClick to set icon"));
            } else if (this.mode == KitListMenu.Mode.GET_ID) {
               this.container
                  .method_5447(
                     i, applyLabel(iconStack, "§e§l" + name, "§7" + count + " item(s)", "§b§lClick to get kit ID", "§7Posts a shareable kit ID to chat")
                  );
            } else {
               this.container
                  .method_5447(i, applyLabel(iconStack, "§e§l" + name, "§7" + count + " item(s)", "§a§lClick to give", "§7Shift-click for §5Kit Potion"));
            }
         } else {
            this.container.method_5447(i, class_1799.field_8037);
         }
      }
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (player instanceof class_3222 sp) {
         if (slotId < 0 || slotId >= 54 || this.isPlainClick()) {
            if (slotId == 45 && this.page > 0) {
               this.page--;
               this.refresh();
               this.method_34252();
            } else {
               if (slotId == 53) {
                  int totalPages = (int)Math.ceil(this.kits.size() / 45.0);
                  if (this.page + 1 < totalPages) {
                     this.page++;
                     this.refresh();
                     this.method_34252();
                     return;
                  }
               }

               if (slotId >= 0 && slotId < 45) {
                  int idx = this.page * 45 + slotId;
                  if (idx >= this.kits.size()) {
                     return;
                  }

                  String kitName = this.kits.get(idx);
                  if ((this.mode == KitListMenu.Mode.GIVE || this.mode == KitListMenu.Mode.GIVE_ALL) && quickMove) {
                     class_1799 potion = KitPotion.create(kitName);
                     if (!sp.method_31548().method_7394(potion)) {
                        McCompat.drop(sp, potion, false);
                     }

                     return;
                  }

                  if (this.mode == KitListMenu.Mode.DELETE) {
                     sp.method_17355(
                        new class_747((id, inv, p) -> new KitDeleteConfirmMenu(id, inv, this.server, kitName), VexText.literal("§cDelete Kit: §e" + kitName))
                     );
                  } else if (this.mode == KitListMenu.Mode.GIVE_TEAM) {
                     this.giveKitToTeam(sp, kitName);
                  } else if (this.mode == KitListMenu.Mode.GIVE_ALL) {
                     this.giveKitToEveryone(sp, kitName);
                  } else if (this.mode == KitListMenu.Mode.ICON) {
                     sp.method_17355(
                        new class_747(
                           (id, inv, p) -> new KitIconPickMenu(id, inv, this.server, kitName, this.page), VexText.literal("§6Set Icon: §e" + kitName)
                        )
                     );
                  } else if (this.mode == KitListMenu.Mode.GET_ID) {
                     sp.method_7346();
                     String id = KitShareCodec.encode(this.server, kitName);
                     if (id == null) {
                        sp.method_64398(VexText.literal(sp, "[VexBot] Could not encode kit '§e" + kitName + "§r'."));
                        return;
                     }

                     KitCli.sendKitIdMessage(sp.method_64396(), kitName, id);
                  } else {
                     int currentPage = this.page;
                     sp.method_17355(
                        new class_747(
                           (id, inv, p) -> new PlayerSelectMenu(id, inv, this.server, kitName, currentPage), VexText.literal("§aGive Kit: §e" + kitName)
                        )
                     );
                  }
               }

               this.vanillaClick(slotId, button, player);
            }
         }
      }
   }

   private void giveKitToTeam(class_3222 requester, String kitName) {
      KitCli.giveToTeam(requester.method_64396(), this.server, this.teamName, kitName);
   }

   private void giveKitToEveryone(class_3222 requester, String kitName) {
      KitCli.giveToAll(requester.method_64396(), this.server, kitName);
   }

   private int countOnlineRecipients() {
      int n = 0;
      Set<UUID> seen = new HashSet<>();

      for (class_3222 p : this.server.method_3760().method_14571()) {
         if (p.method_5805() && !p.method_7325() && seen.add(p.method_5667())) {
            n++;
         }
      }

      return n;
   }

   public int getPage() {
      return this.page;
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int index) {
      return class_1799.field_8037;
   }

   static class_1799 applyLabel(class_1799 icon, String name, String... lore) {
      class_1799 stack = icon.method_7960() ? new class_1799(class_1802.field_8106) : icon.method_46651(1);
      stack.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      if (lore.length > 0) {
         List<class_2561> lines = Arrays.stream(lore).map(l -> VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false))).toList();
         stack.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return stack;
   }

   static class_1799 makeItem(class_1792 item, String name, String... lore) {
      class_1799 stack = new class_1799(item);
      stack.method_57379(class_9334.field_49631, VexText.literal(name).method_10862(class_2583.field_24360.method_10978(false)));
      if (lore.length > 0) {
         List<class_2561> lines = Arrays.stream(lore).map(l -> VexText.literal(l).method_10862(class_2583.field_24360.method_10978(false))).toList();
         stack.method_57379(class_9334.field_49632, new class_9290(lines));
      }

      return stack;
   }

   static final class LockedSlot extends class_1735 {
      LockedSlot(class_1277 c, int idx, int x, int y) {
         super(c, idx, x, y);
      }

      public boolean method_7674(class_1657 p) {
         return false;
      }

      public boolean method_7680(class_1799 s) {
         return false;
      }
   }

   public static enum Mode {
      DELETE,
      GIVE,
      GIVE_TEAM,
      GIVE_ALL,
      ICON,
      GET_ID;
   }
}
