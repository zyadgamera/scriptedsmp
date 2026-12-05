package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import net.minecraft.class_1282;
import net.minecraft.class_1703;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_8791;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.api.VexBotEvents;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.fakeplayer.bot.connection.ServerPlayerInterface;
import vexbot.stats.Stats;

@Mixin({class_3222.class})
public abstract class ServerPlayerMixin implements ServerPlayerInterface {
   @Unique
   public BotPlayerActionPack actionPack;

   @Override
   public BotPlayerActionPack getActionPack() {
      return this.actionPack;
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void onServerPlayerEntityContructor(
      MinecraftServer minecraftServer, class_3218 serverLevel, GameProfile gameProfile, class_8791 cli, CallbackInfo ci
   ) {
      this.actionPack = new BotPlayerActionPack((class_3222)this);
   }

   @Inject(
      method = {"method_5773"},
      at = {@At("HEAD")}
   )
   private void onTick(CallbackInfo ci) {
      this.actionPack.onUpdate();
   }

   @WrapOperation(
      method = {"method_5773"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1703;method_7623()V"
      )}
   )
   private void vexbot$skipBotMenuSync(class_1703 menu, Operation<Void> original) {
      if (vexbot.BotSettings.botAdvancements || !(this instanceof BotPlayer)) {
         original.call(new Object[]{menu});
      }
   }

   @Inject(
      method = {"method_6078"},
      at = {@At("HEAD")}
   )
   private void vexbot$onPlayerDeath(class_1282 cause, CallbackInfo ci) {
      class_3222 victim = (class_3222)this;
      class_3222 killer = cause.method_5529() instanceof class_3222 sp && sp != this ? sp : null;
      VexBotEvents.fireDeath(victim, killer);
      if (Stats.enabled()) {
         if (victim instanceof BotPlayer) {
            Stats.inc("bot_deaths");
         }

         if (cause.method_5529() instanceof BotPlayer && cause.method_5529() != this) {
            Stats.kill(victim instanceof BotPlayer, true);
         }
      }
   }
}
