package vexbot.platform;

import com.mojang.brigadier.CommandDispatcher;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1799;
import net.minecraft.class_2168;
import net.minecraft.class_2338;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;

public interface Platform {
   static Platform get() {
      Platform p = Platform.Holder.INSTANCE;
      if (p == null) {
         throw new IllegalStateException("[VexBot] Platform not installed — the loader entrypoint must call Platform.install(...) first");
      } else {
         return p;
      }
   }

   static boolean isInstalled() {
      return Platform.Holder.INSTANCE != null;
   }

   static void install(Platform platform) {
      if (platform == null) {
         throw new IllegalArgumentException("platform");
      } else if (Platform.Holder.INSTANCE != null && Platform.Holder.INSTANCE != platform) {
         throw new IllegalStateException("[VexBot] Platform already installed: " + Platform.Holder.INSTANCE.loaderName());
      } else {
         Platform.Holder.INSTANCE = platform;
      }
   }

   String loaderName();

   String modVersion();

   boolean isClient();

   boolean isModLoaded(String var1);

   Path configDir();

   Path extensionsDir();

   void onEndServerTick(Consumer<MinecraftServer> var1);

   void onServerStarting(Consumer<MinecraftServer> var1);

   void onServerStarted(Consumer<MinecraftServer> var1);

   void onServerStopping(Consumer<MinecraftServer> var1);

   void registerCommands(Consumer<CommandDispatcher<class_2168>> var1);

   void onPlayerAttackEntity(Platform.AttackEntityHandler var1);

   void onPlayerUseItem(Platform.UseItemHandler var1);

   void onPlayerUseBlock(Platform.UseBlockHandler var1);

   void addInputInterceptor(Platform.InputInterceptor var1);

   default Optional<Platform.PovRecorder> povRecorder() {
      return Optional.empty();
   }

   @FunctionalInterface
   public interface AttackEntityHandler {
      void onAttack(class_3222 var1, class_1297 var2);
   }

   public static final class Holder {
      static volatile Platform INSTANCE;

      private Holder() {
      }
   }

   public interface InputInterceptor {
      default boolean onEntityClick(class_3222 player, class_1297 target, boolean attack) {
         return false;
      }

      default boolean onBlockClick(class_3222 player, class_2338 pos, boolean attack) {
         return false;
      }

      default void onSwing(class_3222 player) {
      }

      default boolean onHotbarChange(class_3222 player, int from, int to) {
         return false;
      }
   }

   public interface PovRecorder {
      void start(String var1);

      void stopAll();
   }

   @FunctionalInterface
   public interface UseBlockHandler {
      void onUseBlock(class_3222 var1, class_2338 var2);
   }

   @FunctionalInterface
   public interface UseItemHandler {
      boolean onUseItem(class_3222 var1, class_1268 var2, class_1799 var3);
   }
}
