package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_265;
import net.minecraft.class_3218;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.perf.NearbyOthers;

@Mixin({class_1297.class})
public abstract class BotCrowdLookupMixin {
   @WrapOperation(
      method = {"method_17835"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1937;method_20743(Lnet/minecraft/class_1297;Lnet/minecraft/class_238;)Ljava/util/List;"
      )}
   )
   private List<class_265> vexbot$botEntityCollisions(class_1937 level, class_1297 self, class_238 box, Operation<List<class_265>> original) {
      if (self instanceof BotPlayer && level instanceof class_3218 sl) {
         List<class_265> fast = NearbyOthers.collisions(sl, self, box);
         if (fast != null) {
            if (NearbyOthers.VERIFY) {
               NearbyOthers.checkCollisions(self, (List<class_265>)original.call(new Object[]{level, self, box}), fast);
            }

            return fast;
         }
      }

      return (List<class_265>)original.call(new Object[]{level, self, box});
   }
}
