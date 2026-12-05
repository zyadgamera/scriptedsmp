package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Definitions;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.class_1297;
import net.minecraft.class_2669;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_2669.class})
public class PistonMovingBlockEntityMixin {
   @ModifyExpressionValue(
      method = {"method_11503"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 0
   )
   @Definitions({@Definition(
         id = "entity",
         local = {@Local(
            type = class_1297.class
         )}
      ), @Definition(
         id = "ServerPlayer",
         type = {class_3222.class}
      )})
   @Expression({"entity instanceof ServerPlayer"})
   private static boolean isBotPlayerNotServerPlayer(boolean original, @Local class_1297 entity) {
      return entity instanceof BotPlayer ? false : original;
   }
}
