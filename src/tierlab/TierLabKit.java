package vexbot.tierlab;

import net.minecraft.class_1304;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.api.VexBotApi;

final class TierLabKit {
   private TierLabKit() {
   }

   static void give(MinecraftServer server, class_3222 who, String kitId) {
      who.method_31548().method_5448();
      if (kitId == null || kitId.isBlank() || !VexBotApi.applyKitId(server, who, kitId)) {
         who.method_31548().method_5447(0, new class_1799(class_1802.field_8802));
         who.method_5673(class_1304.field_6169, new class_1799(class_1802.field_8805));
         who.method_5673(class_1304.field_6174, new class_1799(class_1802.field_8058));
         who.method_5673(class_1304.field_6172, new class_1799(class_1802.field_8348));
         who.method_5673(class_1304.field_6166, new class_1799(class_1802.field_8285));
         who.method_31548().method_61496(0);
      }
   }
}
