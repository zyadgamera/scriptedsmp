package vexbot.fakeplayer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.class_1297;
import net.minecraft.class_1322;
import net.minecraft.class_1324;
import net.minecraft.class_2945;
import net.minecraft.class_3231;
import net.minecraft.class_5131;
import net.minecraft.class_2945.class_7834;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.util.SentAttribute;

@Mixin({class_3231.class})
public abstract class ServerEntityResendMixin {
   @Shadow
   @Final
   private class_1297 field_14049;
   @Unique
   private Object[] vexbot$sentData;
   @Unique
   private Map<class_1324, SentAttribute> vexbot$sentAttributes;

   @WrapOperation(
      method = {"method_14306"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_2945;method_12781()Ljava/util/List;"
      )}
   )
   private List<class_7834<?>> vexbot$dropRepeatedData(class_2945 data, Operation<List<class_7834<?>>> original) {
      List<class_7834<?>> dirty = (List<class_7834<?>>)original.call(new Object[]{data});
      if (dirty != null && this.field_14049 instanceof BotPlayer) {
         List<class_7834<?>> kept = null;

         for (int i = 0; i < dirty.size(); i++) {
            class_7834<?> v = dirty.get(i);
            Object value = v.comp_1117();
            int id = v.comp_1115();
            boolean repeat = false;
            if (value instanceof Byte || value instanceof Integer || value instanceof Float || value instanceof Boolean) {
               if (this.vexbot$sentData == null || id >= this.vexbot$sentData.length) {
                  Object[] grown = new Object[Math.max(32, id + 8)];
                  if (this.vexbot$sentData != null) {
                     System.arraycopy(this.vexbot$sentData, 0, grown, 0, this.vexbot$sentData.length);
                  }

                  this.vexbot$sentData = grown;
               }

               repeat = value.equals(this.vexbot$sentData[id]);
               this.vexbot$sentData[id] = value;
            }

            if (repeat) {
               if (kept == null) {
                  kept = new ArrayList<>(dirty.subList(0, i));
               }
            } else if (kept != null) {
               kept.add(v);
            }
         }

         if (kept == null) {
            return dirty;
         } else {
            return kept.isEmpty() ? null : kept;
         }
      } else {
         return dirty;
      }
   }

   @WrapOperation(
      method = {"method_14306"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/class_5131;method_60497()Ljava/util/Set;"
      )}
   )
   private Set<class_1324> vexbot$dropRepeatedAttributes(class_5131 map, Operation<Set<class_1324>> original) {
      Set<class_1324> dirty = (Set<class_1324>)original.call(new Object[]{map});
      if (!dirty.isEmpty() && this.field_14049 instanceof BotPlayer) {
         if (this.vexbot$sentAttributes == null) {
            this.vexbot$sentAttributes = new IdentityHashMap<>();
         }

         dirty.removeIf(a -> {
            SentAttribute sent = this.vexbot$sentAttributes.get(a);
            Set<class_1322> now = a.method_6195();
            if (sent != null && sent.base == a.method_6201() && sent.modifiers.equals(now)) {
               return true;
            } else {
               if (sent == null) {
                  this.vexbot$sentAttributes.put(a, sent = new SentAttribute());
               }

               sent.base = a.method_6201();
               sent.modifiers = Set.copyOf(now);
               return false;
            }
         });
         return dirty;
      } else {
         return dirty;
      }
   }
}
