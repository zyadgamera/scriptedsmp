package vexbot.platform;

import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;
import net.minecraft.class_10707;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1322;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1799;
import net.minecraft.class_2371;
import net.minecraft.class_2535;
import net.minecraft.class_2818;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3898;
import net.minecraft.class_3898.class_3208;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.net.SettingsSnapshot;

public interface Internals {
   static Internals get() {
      Internals i = Internals.Holder.INSTANCE;
      if (i == null) {
         throw new IllegalStateException("[VexBot] Internals not installed");
      } else {
         return i;
      }
   }

   static void install(Internals internals) {
      if (internals == null) {
         throw new IllegalArgumentException("internals");
      } else {
         Internals.Holder.INSTANCE = internals;
      }
   }

   void setConnectionChannel(class_2535 var1, Channel var2);

   void setGameProfile(class_1657 var1, GameProfile var2);

   class_3208 trackedEntity(class_3898 var1, int var2);

   void detectEquipmentUpdates(class_1309 var1);

   boolean checkTotemDeathProtection(class_1309 var1, class_1282 var2);

   void playSecondaryHurtSound(class_1309 var1, class_1282 var2);

   void setLastDamage(class_1309 var1, class_1282 var2, long var3);

   void disableBlocking(class_10707 var1, class_3218 var2, class_1309 var3, float var4, class_1799 var5, class_1309 var6);

   BotPlayerActionPack actionPack(class_3222 var1);

   void setLatency(class_3222 var1, int var2);

   default void setAffectsSpawning(class_3222 player, boolean affects) {
   }

   default void setBotSimulationDistance(class_3222 bot, int chunks, boolean changed) {
   }

   default boolean replaceInventoryItems(class_1661 inv, class_2371<class_1799> list) {
      try {
         Field only = null;

         for (Field f : class_1661.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == class_2371.class) {
               if (only != null) {
                  return false;
               }

               only = f;
            }
         }

         if (only == null) {
            return false;
         } else {
            only.setAccessible(true);
            if (only.get(inv) != inv.method_67533()) {
               return false;
            } else {
               only.set(inv, list);
               return inv.method_67533() == list;
            }
         }
      } catch (RuntimeException | ReflectiveOperationException var8) {
         return false;
      }
   }

   default boolean endTickCountedInTickTimes() {
      return true;
   }

   default class_1322 sprintSpeedModifier() {
      return null;
   }

   default class_2818 fullChunkNow(class_3218 level, int cx, int cz) {
      return level.method_14178().method_21730(cx, cz);
   }

   default boolean onGroundNoBlocks(class_1297 entity) {
      throw new UnsupportedOperationException("onGroundNoBlocks is Fabric-only");
   }

   default void setOnGroundNoBlocks(class_1297 entity, boolean value) {
      throw new UnsupportedOperationException("onGroundNoBlocks is Fabric-only");
   }

   default boolean hasSettingsClient(class_3222 player) {
      return false;
   }

   default void sendSettings(class_3222 player, SettingsSnapshot snapshot) {
   }

   default List<ChannelFuture> serverChannels(MinecraftServer server) {
      return List.of();
   }

   default String joinAddress(class_3222 player) {
      return null;
   }

   default void clearRespawnWait(class_3222 bot) {
   }

   public static final class Holder {
      static volatile Internals INSTANCE;

      private Holder() {
      }
   }
}
