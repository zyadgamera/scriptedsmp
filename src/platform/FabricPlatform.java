package vexbot.platform;

import com.mojang.brigadier.CommandDispatcher;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_1269;
import net.minecraft.class_2168;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.client.BotPovOffscreen;

public final class FabricPlatform implements Platform {
   private static final String MOD_ID = "vexbot";
   public static final List<Platform.InputInterceptor> INTERCEPTORS = new CopyOnWriteArrayList<>();
   private boolean inputHooked;

   @Override
   public String loaderName() {
      return "Fabric";
   }

   @Override
   public String modVersion() {
      return FabricLoader.getInstance().getModContainer("vexbot").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
   }

   @Override
   public boolean isClient() {
      return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
   }

   @Override
   public boolean isModLoaded(String modId) {
      return FabricLoader.getInstance().isModLoaded(modId);
   }

   @Override
   public Path configDir() {
      return FabricLoader.getInstance().getConfigDir();
   }

   @Override
   public Path extensionsDir() {
      return FabricLoader.getInstance().getGameDir().resolve("mods");
   }

   @Override
   public void onEndServerTick(Consumer<MinecraftServer> handler) {
      ServerTickEvents.END_SERVER_TICK.register(handler::accept);
   }

   @Override
   public void onServerStarting(Consumer<MinecraftServer> handler) {
      ServerLifecycleEvents.SERVER_STARTING.register(handler::accept);
   }

   @Override
   public void onServerStarted(Consumer<MinecraftServer> handler) {
      ServerLifecycleEvents.SERVER_STARTED.register(handler::accept);
   }

   @Override
   public void onServerStopping(Consumer<MinecraftServer> handler) {
      ServerLifecycleEvents.SERVER_STOPPING.register(handler::accept);
   }

   @Override
   public void registerCommands(Consumer<CommandDispatcher<class_2168>> registrar) {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, registryAccess, environment) -> registrar.accept(dispatcher));
   }

   @Override
   public void onPlayerAttackEntity(Platform.AttackEntityHandler handler) {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hitResult) -> {
         if (player instanceof class_3222 sp) {
            handler.onAttack(sp, entity);
         }

         return class_1269.field_5811;
      });
   }

   @Override
   public void onPlayerUseBlock(Platform.UseBlockHandler handler) {
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
         if (!world.method_8608() && player instanceof class_3222 sp) {
            handler.onUseBlock(sp, hit.method_17777());
         }

         return class_1269.field_5811;
      });
   }

   @Override
   public void onPlayerUseItem(Platform.UseItemHandler handler) {
      UseItemCallback.EVENT.register((UseItemCallback)(player, world, hand) -> {
         if (!world.method_8608() && player instanceof class_3222 sp) {
            return (class_1269)(handler.onUseItem(sp, hand, player.method_5998(hand)) ? class_1269.field_5812 : class_1269.field_5811);
         } else {
            return class_1269.field_5811;
         }
      });
   }

   @Override
   public void addInputInterceptor(Platform.InputInterceptor interceptor) {
      INTERCEPTORS.add(interceptor);
      if (!this.inputHooked) {
         this.inputHooked = true;
         AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hit) -> {
            if (player instanceof class_3222 sp) {
               for (Platform.InputInterceptor i : INTERCEPTORS) {
                  if (i.onEntityClick(sp, entity, true)) {
                     return class_1269.field_5814;
                  }
               }

               return class_1269.field_5811;
            } else {
               return class_1269.field_5811;
            }
         });
         UseEntityCallback.EVENT.register((UseEntityCallback)(player, world, hand, entity, hit) -> {
            if (player instanceof class_3222 sp) {
               for (Platform.InputInterceptor i : INTERCEPTORS) {
                  if (i.onEntityClick(sp, entity, false)) {
                     return class_1269.field_5814;
                  }
               }

               return class_1269.field_5811;
            } else {
               return class_1269.field_5811;
            }
         });
         AttackBlockCallback.EVENT.register((AttackBlockCallback)(player, world, hand, pos, dir) -> {
            if (player instanceof class_3222 sp) {
               for (Platform.InputInterceptor i : INTERCEPTORS) {
                  if (i.onBlockClick(sp, pos, true)) {
                     return class_1269.field_5814;
                  }
               }

               return class_1269.field_5811;
            } else {
               return class_1269.field_5811;
            }
         });
         UseBlockCallback.EVENT.register((UseBlockCallback)(player, world, hand, hit) -> {
            if (!world.method_8608() && player instanceof class_3222 sp) {
               for (Platform.InputInterceptor i : INTERCEPTORS) {
                  if (i.onBlockClick(sp, hit.method_17777(), false)) {
                     return class_1269.field_5814;
                  }
               }

               return class_1269.field_5811;
            } else {
               return class_1269.field_5811;
            }
         });
      }
   }

   public static void fireSwing(class_3222 player) {
      for (Platform.InputInterceptor i : INTERCEPTORS) {
         i.onSwing(player);
      }
   }

   public static boolean fireHotbar(class_3222 player, int from, int to) {
      boolean cancel = false;

      for (Platform.InputInterceptor i : INTERCEPTORS) {
         cancel |= i.onHotbarChange(player, from, to);
      }

      return cancel;
   }

   @Override
   public Optional<Platform.PovRecorder> povRecorder() {
      if (!this.isClient()) {
         return Optional.empty();
      } else {
         return !"1.21.11".startsWith("1.21") ? Optional.empty() : Optional.of(new Platform.PovRecorder() {
            @Override
            public void start(String botName) {
               BotPovOffscreen.startRecording(botName);
            }

            @Override
            public void stopAll() {
               BotPovOffscreen.stopAll();
            }
         });
      }
   }
}
