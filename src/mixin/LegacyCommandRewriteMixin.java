package vexbot.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.class_2168;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vexbot.access.PlayerBlocklist;
import vexbot.command.LegacyCommands;

@Mixin(
   value = {CommandDispatcher.class},
   remap = false
)
public abstract class LegacyCommandRewriteMixin {
   @ModifyVariable(
      method = {"parse(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/brigadier/ParseResults;"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false
   )
   private String vexbot$rewriteLegacy(String command) {
      try {
         String rewritten = LegacyCommands.rewrite(command);
         return rewritten != null ? rewritten : command;
      } catch (Throwable var3) {
         return command;
      }
   }

   @ModifyVariable(
      method = {"parse(Ljava/lang/String;Ljava/lang/Object;)Lcom/mojang/brigadier/ParseResults;"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0,
      remap = false
   )
   private String vexbot$blockedPlayer(String command, @Local(argsOnly = true) Object source) {
      try {
         if (source instanceof class_2168 src && PlayerBlocklist.isVexBotCommand(command) && PlayerBlocklist.isBlocked(src)) {
            return "vexbot blockednotice";
         }
      } catch (Throwable var4) {
      }

      return command;
   }
}
