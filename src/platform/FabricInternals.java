package vexbot.platform;

import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
import net.minecraft.class_2806;
import net.minecraft.class_2818;
import net.minecraft.class_3193;
import net.minecraft.class_3204;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3242;
import net.minecraft.class_3898;
import net.minecraft.class_4076;
import net.minecraft.class_8563;
import net.minecraft.class_3898.class_3208;
import net.minecraft.server.MinecraftServer;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.fakeplayer.bot.connection.ClientConnectionInterface;
import vexbot.fakeplayer.bot.connection.ServerPlayerInterface;
import vexbot.fakeplayer.mixin.ChunkMapAccessor;
import vexbot.fakeplayer.mixin.EntityAccessor;
import vexbot.fakeplayer.mixin.LivingEntityAccessor;
import vexbot.fakeplayer.mixin.PlayerAccessor;
import vexbot.fakeplayer.mixin.ServerCommonPacketListenerImplAccessor;
import vexbot.fakeplayer.mixin.ServerConnectionListenerAccessor;
import vexbot.net.SettingsSnapshot;
import vexbot.voice.JoinAddresses;

public final class FabricInternals implements Internals {
   @Override
   public boolean replaceInventoryItems(class_1661 inv, class_2371<class_1799> list) {
      inv.field_7547 = list;
      return true;
   }

   @Override
   public boolean endTickCountedInTickTimes() {
      return false;
   }

   @Override
   public void setConnectionChannel(class_2535 connection, Channel channel) {
      ((ClientConnectionInterface)connection).setChannel(channel);
   }

   @Override
   public void setGameProfile(class_1657 player, GameProfile profile) {
      ((PlayerAccessor)player).setGameProfile(profile);
   }

   @Override
   public class_3208 trackedEntity(class_3898 chunkMap, int entityId) {
      return (class_3208)((ChunkMapAccessor)chunkMap).getEntityMap().get(entityId);
   }

   @Override
   public void detectEquipmentUpdates(class_1309 entity) {
      ((LivingEntityAccessor)entity).invokeDetectEquipmentUpdates();
   }

   @Override
   public boolean checkTotemDeathProtection(class_1309 entity, class_1282 source) {
      return ((LivingEntityAccessor)entity).invokeCheckTotemDeathProtection(source);
   }

   @Override
   public void playSecondaryHurtSound(class_1309 entity, class_1282 source) {
      ((LivingEntityAccessor)entity).invokePlaySecondaryHurtSound(source);
   }

   @Override
   public void setLastDamage(class_1309 entity, class_1282 source, long gameTime) {
      ((LivingEntityAccessor)entity).setLastDamageSource(source);
      ((LivingEntityAccessor)entity).setLastDamageStamp(gameTime);
   }

   @Override
   public void disableBlocking(class_10707 blocksAttacks, class_3218 level, class_1309 blocker, float seconds, class_1799 stack, class_1309 attacker) {
      blocksAttacks.method_67200(level, blocker, seconds, stack);
   }

   @Override
   public BotPlayerActionPack actionPack(class_3222 player) {
      return ((ServerPlayerInterface)player).getActionPack();
   }

   @Override
   public void setLatency(class_3222 player, int ms) {
      ((ServerCommonPacketListenerImplAccessor)player.field_13987).setLatency(ms);
   }

   @Override
   public class_1322 sprintSpeedModifier() {
      return LivingEntityAccessor.vexbot$sprintModifier();
   }

   @Override
   public void setBotSimulationDistance(class_3222 bot, int chunks, boolean changed) {
      if (changed) {
         class_3218 dm = bot.method_51469();
         if (dm instanceof class_3218) {
            class_3204 var7 = dm.method_14178().field_17254.method_17263();
            class_4076 section = bot.method_14232();
            var7.method_14051(section, bot);
            var7.method_14048(section, bot);
            return;
         }
      }
   }

   @Override
   public class_2818 fullChunkNow(class_3218 level, int cx, int cz) {
      long key = cx & 4294967295L | (cz & 4294967295L) << 32;
      class_3193 holder = ((ChunkMapAccessor)level.method_14178().field_17254).invokeGetVisibleChunkIfPresent(key);
      if (holder != null && holder.method_14005() <= class_8563.method_51829(class_2806.field_12803)) {
         return holder.method_60463(class_2806.field_12803) instanceof class_2818 chunk ? chunk : null;
      } else {
         return null;
      }
   }

   @Override
   public boolean onGroundNoBlocks(class_1297 entity) {
      return ((EntityAccessor)entity).getOnGroundNoBlocks();
   }

   @Override
   public void setOnGroundNoBlocks(class_1297 entity, boolean value) {
      ((EntityAccessor)entity).setOnGroundNoBlocks(value);
   }

   @Override
   public List<ChannelFuture> serverChannels(MinecraftServer server) {
      class_3242 listener = server.method_3787();
      return listener == null ? List.of() : ((ServerConnectionListenerAccessor)listener).vexbot$channels();
   }

   @Override
   public String joinAddress(class_3222 player) {
      return JoinAddresses.of(player.field_13987.method_48107());
   }

   @Override
   public boolean hasSettingsClient(class_3222 player) {
      return ServerPlayNetworking.canSend(player, SettingsSnapshot.TYPE);
   }

   @Override
   public void sendSettings(class_3222 player, SettingsSnapshot snapshot) {
      ServerPlayNetworking.send(player, snapshot);
   }
}
