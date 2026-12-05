package vexbot.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1735;
import net.minecraft.class_1767;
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
import vexbot.kit.KitManager;

public final class KitIconPickMenu extends VexMenu {
   private static final int ROWS = 6;
   private static final int SLOT_BACK = 45;
   private static final int SLOT_CLEAR = 53;
   private static final int GUI_LABEL = 36;
   private static final int GUI_HELMET = 37;
   private static final int GUI_CHEST = 38;
   private static final int GUI_LEGS = 39;
   private static final int GUI_BOOTS = 40;
   private static final int GUI_SEP = 41;
   private static final int GUI_OFFHAND = 42;
   private static final int[] KIT_SLOT_FOR_GUI = new int[54];
   private final class_1277 container = new class_1277(54);
   private final MinecraftServer server;
   private final String kitName;
   private final int returnPage;
   private final class_1799[] kitContents;

   public KitIconPickMenu(int containerId, class_1661 playerInventory, MinecraftServer server, String kitName, int returnPage) {
      super(class_3917.field_17327, containerId, playerInventory);
      BukkitCompat.setMenuPlayer(this, playerInventory);
      this.server = server;
      this.kitName = kitName;
      this.returnPage = returnPage;
      this.kitContents = KitManager.load(server, kitName);
      this.buildContents();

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

   private void buildContents() {
      class_1799 fill = KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), " ");
      if (this.kitContents == null) {
         for (int i = 0; i < 54; i++) {
            this.container.method_5447(i, fill.method_7972());
         }

         this.container.method_5447(45, makeBack());
      } else {
         for (int i = 0; i < 27; i++) {
            class_1799 s = this.kitContents[9 + i];
            this.container.method_5447(i, s.method_7960() ? fill.method_7972() : withClickHint(s.method_7972()));
         }

         for (int i = 0; i < 9; i++) {
            class_1799 s = this.kitContents[i];
            this.container.method_5447(27 + i, s.method_7960() ? fill.method_7972() : withClickHint(s.method_7972()));
         }

         this.container.method_5447(36, KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), "§7Armor & Offhand"));
         this.container.method_5447(37, this.armorSlot(this.kitContents[39], "§8(no helmet)"));
         this.container.method_5447(38, this.armorSlot(this.kitContents[38], "§8(no chestplate)"));
         this.container.method_5447(39, this.armorSlot(this.kitContents[37], "§8(no leggings)"));
         this.container.method_5447(40, this.armorSlot(this.kitContents[36], "§8(no boots)"));
         this.container.method_5447(41, fill.method_7972());
         this.container.method_5447(42, this.armorSlot(this.kitContents[40], "§8(no offhand)"));
         this.container.method_5447(43, fill.method_7972());
         this.container.method_5447(44, fill.method_7972());

         for (int i = 45; i < 54; i++) {
            this.container.method_5447(i, fill.method_7972());
         }

         this.container.method_5447(45, makeBack());
         this.container.method_5447(53, KitListMenu.makeItem(class_1802.field_8077, "§cClear Icon", "§7Remove the custom icon", "§7and revert to §7chest."));
         class_1799 existing = KitManager.loadIcon(this.server, this.kitName);
         if (!existing.method_7960()) {
            this.container
               .method_5447(
                  53, KitListMenu.makeItem(class_1802.field_8077, "§cClear Icon", "§7Current: §f" + existing.method_7964().getString(), "§7Click to remove.")
               );
         }
      }
   }

   private class_1799 armorSlot(class_1799 s, String emptyLabel) {
      return s.method_7960() ? KitListMenu.makeItem(McCompat.pane(class_1767.field_7944), emptyLabel) : withClickHint(s.method_7972());
   }

   private static class_1799 withClickHint(class_1799 stack) {
      class_9290 existing = (class_9290)stack.method_58694(class_9334.field_49632);
      List<class_2561> lines = new ArrayList<>();
      if (existing != null) {
         lines.addAll(existing.comp_2400());
      }

      lines.add(VexText.literal("§e§lClick to set as icon").method_10862(class_2583.field_24360.method_10978(false)));
      stack.method_57379(class_9334.field_49632, new class_9290(lines));
      return stack;
   }

   @Override
   protected void vexClicked(int slotId, int button, boolean quickMove, class_1657 player) {
      if (player instanceof class_3222 sp) {
         if (slotId == 45) {
            this.openIconList(sp);
         } else if (slotId == 53) {
            KitManager.deleteIcon(this.server, this.kitName);
            sp.method_64398(VexText.literal(sp, "§a[VexBot] Cleared icon for kit §e" + this.kitName + "§a."));
            this.openIconList(sp);
         } else {
            if (this.kitContents != null && slotId >= 0 && slotId < 54) {
               int kitSlot = KIT_SLOT_FOR_GUI[slotId];
               if (kitSlot >= 0 && !this.kitContents[kitSlot].method_7960()) {
                  class_1799 icon = this.kitContents[kitSlot].method_46651(1);
                  KitManager.saveIcon(this.server, this.kitName, icon);
                  sp.method_64398(VexText.literal(sp, "§a[VexBot] Set icon for kit §e" + this.kitName + "§a to §f" + icon.method_7964().getString() + "§a."));
                  this.openIconList(sp);
               }
            }

            this.vanillaClick(slotId, button, player);
         }
      }
   }

   private void openIconList(class_3222 sp) {
      sp.method_17355(
         new class_747((id, inv, p) -> new KitListMenu(id, inv, this.server, KitListMenu.Mode.ICON, this.returnPage, null), VexText.literal("§6Kit Icons"))
      );
   }

   private static class_1799 makeBack() {
      return KitListMenu.makeItem(class_1802.field_8107, "§f« Back to Kits", "§7Return to the kit list.");
   }

   public boolean method_7597(class_1657 player) {
      return true;
   }

   public class_1799 method_7601(class_1657 player, int i) {
      return class_1799.field_8037;
   }

   static {
      Arrays.fill(KIT_SLOT_FOR_GUI, -1);

      for (int i = 0; i < 27; i++) {
         KIT_SLOT_FOR_GUI[i] = 9 + i;
      }

      int i = 0;

      while (i < 9) {
         KIT_SLOT_FOR_GUI[27 + i] = i++;
      }

      KIT_SLOT_FOR_GUI[37] = 39;
      KIT_SLOT_FOR_GUI[38] = 38;
      KIT_SLOT_FOR_GUI[39] = 37;
      KIT_SLOT_FOR_GUI[40] = 36;
      KIT_SLOT_FOR_GUI[42] = 40;
   }
}
