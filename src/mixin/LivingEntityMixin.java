package vexbot.mixin;

import net.minecraft.class_1282;
import net.minecraft.class_1657;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.bot.BotManager;
import vexbot.combat.CombatRecorder;
import vexbot.compat.McCompat;

@Mixin({class_1657.class})
public abstract class LivingEntityMixin {
   @Inject(
      method = {"method_6074"},
      at = {@At("HEAD")}
   )
   private void vexbotOnHurt(class_3218 level, class_1282 source, float amount, CallbackInfo ci) {
      if (this instanceof class_3222 victim) {
         if (source.method_5529() instanceof class_3222 attacker && attacker.method_5805() && !attacker.method_7325() && !attacker.equals(victim)) {
            String victimName = victim.method_5477().getString();
            String attackerName = attacker.method_5477().getString();
            CombatRecorder.logHit(attacker, victim, amount);
            if (McCompat.tags(victim).contains("vexbot")) {
               BotManager.notifyBotHurtBy(victimName, attackerName);
            }

            BotManager.notifyPlayerHurtBy(victimName, attackerName);
         }
      }
   }
}
