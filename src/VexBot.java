package vexbot;

import net.minecraft.class_2960;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VexBot {
   public static final String MOD_ID = "vexbot";
   public static final Logger LOGGER = LoggerFactory.getLogger("vexbot");
   public static final class_2960 VERSION_CHANNEL = class_2960.method_60654("vexbot:version_check");
   public static MinecraftServer SERVER;

   private VexBot() {
   }
}
