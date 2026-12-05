package vexbot.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.class_2316;
import net.minecraft.class_2314.class_7217;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vexbot.command.BotTargetArgument;

@Mixin({class_2316.class})
public abstract class ArgumentTypeInfosMixin {
   @Inject(
      method = {"method_41985"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static <A extends ArgumentType<?>> void vexbot$maskBotTargetForClients(A argumentType, CallbackInfoReturnable<class_7217<A>> cir) {
      if (argumentType instanceof BotTargetArgument) {
         cir.setReturnValue(class_2316.method_41985(StringArgumentType.string()));
      }
   }
}
