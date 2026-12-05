package vexbot.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class SettingsTypes {
   private SettingsTypes() {
   }

   public static void register() {
      PayloadTypeRegistry.playS2C().register(SettingsSnapshot.TYPE, SettingsSnapshot.CODEC);
      PayloadTypeRegistry.playC2S().register(SettingsClick.TYPE, SettingsClick.CODEC);
   }
}
