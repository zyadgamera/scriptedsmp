package vexbot.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_310;
import net.minecraft.class_746;
import net.minecraft.class_2558.class_10606;
import net.minecraft.class_2568.class_10613;
import vexbot.kit.KitManager;
import vexbot.kit.KitShareCodec;

public final class KitSaveCommand {
   private static final String OWNER = "Vortexal2";
   private static final int KIT_SIZE = 41;

   private KitSaveCommand() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registryAccess) -> {
               if ("Vortexal2".equalsIgnoreCase(class_310.method_1551().method_1548().method_1676())) {
                  dispatcher.register(
                     (LiteralArgumentBuilder)((LiteralArgumentBuilder)LiteralArgumentBuilder.literal("vexbot-kitsave")
                           .executes(ctx -> run((FabricClientCommandSource)ctx.getSource(), "kit")))
                        .then(
                           RequiredArgumentBuilder.argument("name", StringArgumentType.greedyString())
                              .executes(ctx -> run((FabricClientCommandSource)ctx.getSource(), StringArgumentType.getString(ctx, "name")))
                        )
                  );
               }
            }
         );
   }

   private static int run(FabricClientCommandSource source, String name) {
      class_746 player = source.getPlayer();
      class_1661 inv = player.method_31548();
      class_1799[] stacks = new class_1799[41];
      int items = 0;

      for (int i = 0; i < 41; i++) {
         stacks[i] = inv.method_5438(i).method_7972();
         if (!stacks[i].method_7960()) {
            items++;
         }
      }

      if (items == 0) {
         source.sendError(class_2561.method_43470("[VexBot] Your inventory is empty: nothing to save."));
         return 0;
      } else {
         String kitName = KitManager.sanitize(name.strip());
         String id = KitShareCodec.encode(player.method_56673(), kitName, stacks, class_1799.field_8037, null);
         if (id == null) {
            source.sendError(class_2561.method_43470("[VexBot] Could not turn this inventory into a kit ID."));
            return 0;
         } else {
            class_310.method_1551().field_1774.method_1455(id);
            source.sendFeedback(
               class_2561.method_43470(
                  "[VexBot] Kit ID for §e" + kitName + "§r (§f" + items + "§r items, " + id.length() + " characters) §acopied to your clipboard§r."
               )
            );
            source.sendFeedback(
               class_2561.method_43470("§a§n[Click to copy it again]")
                  .method_27696(
                     class_2583.field_24360.method_10958(new class_10606(id)).method_10949(new class_10613(class_2561.method_43470("§7Copy the full kit ID")))
                  )
            );
            source.sendFeedback(class_2561.method_43470("§8Use it with §e/vexbot givekitid §8on a server with VexBot."));
            return 1;
         }
      }
   }
}
