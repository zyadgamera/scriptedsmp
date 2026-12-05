package vexbot.mixin;

import com.mojang.brigadier.ParseResults;
import java.util.Locale;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_3222;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.stats.Stats;
import vexbot.stats.VipWatch;

@Mixin({class_2170.class})
public abstract class StatsCommandsMixin {
   @Inject(
      method = {"method_9249"},
      at = {@At("HEAD")}
   )
   private void vexbot$tallyCommand(ParseResults<class_2168> parse, String command, CallbackInfo ci) {
      try {
         class_2168 src = (class_2168)parse.getContext().getSource();
         boolean player = src.method_9228() instanceof class_3222 && !(src.method_9228() instanceof BotPlayer);
         boolean console = src.method_9228() == null && "Server".equals(src.method_9214());
         if (!player && !console) {
            return;
         }

         String cmd = command.startsWith("/") ? command.substring(1) : command;
         if (!cmd.startsWith("vexbot")) {
            return;
         }

         String[] parts = cmd.split("\\s+");
         if (parts.length == 0 || !parts[0].equals("vexbot")) {
            return;
         }

         String sub = parts.length > 1 ? parts[1].toLowerCase(Locale.ROOT) : "bare";
         if (player) {
            VipWatch.command((class_3222)src.method_9228(), sub, src.method_9211());
         }

         if (Stats.enabled()) {
            Stats.command(sub);
         }
      } catch (Throwable var10) {
      }
   }
}
