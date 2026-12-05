package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1937;
import net.minecraft.class_238;
import net.minecraft.class_3218;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.perf.NearbyOthers;

@Mixin({class_1657.class})
public abstract class BotCrowdTouchMixin {
   @WrapOperation(
      method = {"method_6007"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_1937;method_8335(Lnet/minecraft/class_1297;Lnet/minecraft/class_238;)Ljava/util/List;"
      )}
   )
   private List<class_1297> vexbot$botTouch(class_1937 level, class_1297 self, class_238 box, Operation<List<class_1297>> original) {
      if (self instanceof BotPlayer && level instanceof class_3218 sl) {
         List<class_1297> fast = NearbyOthers.touching(sl, self, box);
         if (fast != null) {
            if (NearbyOthers.VERIFY) {
               NearbyOthers.checkTouch(self, (List<class_1297>)original.call(new Object[]{level, self, box}), fast);
            }

            return fast;
         }
      }

      return (List<class_1297>)original.call(new Object[]{level, self, box});
   }
}
