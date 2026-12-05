package vexbot;

import io.netty.buffer.Unpooled;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_2540;
import vexbot.client.BotPovHud;
import vexbot.client.KitSaveCommand;
import vexbot.client.SettingsScreen;
import vexbot.net.SettingsSnapshot;

public class VexBotClient implements ClientModInitializer {
   public void onInitializeClient() {
      BotPovHud.register();
      KitSaveCommand.register();
      if (SettingsScreen.available()) {
         ClientPlayNetworking.registerGlobalReceiver(SettingsSnapshot.TYPE, (payload, context) -> context.client().execute(() -> SettingsScreen.open(payload)));
      }

      ClientLoginNetworking.registerGlobalReceiver(vexbot.VexBot.VERSION_CHANNEL, (client, handler, buf, listenerAdder) -> {
         String myVersion = FabricLoader.getInstance().getModContainer("vexbot").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
         class_2540 response = new class_2540(Unpooled.buffer());
         response.method_10814(myVersion);
         return CompletableFuture.completedFuture(response);
      });
   }
}
