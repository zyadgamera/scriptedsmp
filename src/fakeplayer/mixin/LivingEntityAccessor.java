package vexbot.fakeplayer.mixin;

import net.minecraft.class_1282;
import net.minecraft.class_1309;
import net.minecraft.class_1322;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({class_1309.class})
public interface LivingEntityAccessor {
   @Invoker("method_6095")
   boolean invokeCheckTotemDeathProtection(class_1282 var1);

   @Invoker("method_30128")
   void invokeDetectEquipmentUpdates();

   @Invoker("method_66283")
   void invokePlaySecondaryHurtSound(class_1282 var1);

   @Accessor("field_6276")
   void setLastDamageSource(class_1282 var1);

   @Accessor("field_6226")
   void setLastDamageStamp(long var1);

   @Accessor("field_6231")
   static class_1322 vexbot$sprintModifier() {
      throw new AssertionError();
   }
}
