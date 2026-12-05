package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import net.minecraft.class_3222;
import net.minecraft.class_3898;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.bot.BotPlayer;

@Mixin({class_3898.class})
public abstract class ChunkMapBotMoveMixin {
   @WrapOperation(
      method = {"method_18713(Lnet/minecraft/class_3222;)V"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;values()Lit/unimi/dsi/fastutil/objects/ObjectCollection;"
      )}
   )
   private ObjectCollection vexbot$botOwnEntryOnly(Int2ObjectMap map, Operation<ObjectCollection> original, @Local(argsOnly = true) class_3222 player) {
      if (!(player instanceof BotPlayer)) {
         return (ObjectCollection)original.call(new Object[]{map});
      } else {
         Object own = map.get(player.method_5628());
         return own == null ? ObjectLists.emptyList() : ObjectLists.singleton(own);
      }
   }
}
