package vexbot;

import io.netty.buffer.Unpooled;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents.QueryStart;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.class_2540;
import vexbot.extensions.ExtensionNotice;
import vexbot.net.SettingsClick;
import vexbot.net.SettingsNet;
import vexbot.net.SettingsTypes;
import vexbot.perf.NearbyOthers;
import vexbot.platform.FabricInternals;
import vexbot.platform.FabricPlatform;
import vexbot.platform.Internals;
import vexbot.platform.Platform;
import vexbot.stats.VipWatch;
import vexbot.update.UpdateNotice;

public class VexBotFabric implements ModInitializer {
   public void onInitialize() {
      Platform.install(new FabricPlatform());
      Internals.install(new FabricInternals());
      ServerEntityEvents.ENTITY_LOAD.register(NearbyOthers::loaded);
      vexbot.VexBotCore.init();
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> VipWatch.join(handler.field_14140, server));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> ExtensionNotice.join(handler.field_14140, server));
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> UpdateNotice.join(handler.field_14140, server));
      SettingsTypes.register();
      ServerPlayNetworking.registerGlobalReceiver(
         SettingsClick.TYPE, (payload, context) -> context.player().method_51469().method_8503().execute(() -> SettingsNet.click(context.player(), payload))
      );
      String serverVersion = Platform.get().modVersion();
      ServerLoginConnectionEvents.QUERY_START
         .register((QueryStart)(handler, server, sender, synchronizer) -> sender.sendPacket(vexbot.VexBot.VERSION_CHANNEL, new class_2540(Unpooled.buffer())));
      ServerLoginNetworking.registerGlobalReceiver(
         vexbot.VexBot.VERSION_CHANNEL,
         (server, handler, understood, buf, synchronizer, responseSender) -> {
            if (understood) {
               String clientVersion = buf.method_19772();
               if (!clientVersion.equals(serverVersion)) {
                  vexbot.VexBot.LOGGER
                     .info("[VexBot] A client joined with VexBot {} (server is {}). Allowed — the client mod is optional.", clientVersion, serverVersion);
               }
            }
         }
      );
   }
}
