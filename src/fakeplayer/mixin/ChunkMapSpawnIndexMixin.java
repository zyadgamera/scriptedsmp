package vexbot.fakeplayer.mixin;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.minecraft.class_1923;
import net.minecraft.class_2818;
import net.minecraft.class_3210;
import net.minecraft.class_3222;
import net.minecraft.class_3898;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({class_3898.class})
public abstract class ChunkMapSpawnIndexMixin {
   @Shadow
   @Final
   private class_3210 field_18241;
   @Unique
   private static final double RANGE_SQR = 16384.0;
   @Unique
   private boolean vexbot$live;
   @Unique
   private int vexbot$n;
   @Unique
   private int vexbot$last;
   @Unique
   private class_3222[] vexbot$ps = new class_3222[0];
   @Unique
   private double[] vexbot$x = new double[0];
   @Unique
   private double[] vexbot$z = new double[0];

   @Shadow
   private boolean method_38782(class_3222 player, class_1923 pos) {
      throw new AssertionError();
   }

   @Inject(
      method = {"method_67497"},
      at = {@At("HEAD")},
      require = 0
   )
   private void vexbot$snapshot(List<class_2818> out, CallbackInfo ci) {
      Set<class_3222> all = this.field_18241.method_14083();
      int n = all.size();
      if (this.vexbot$ps.length < n) {
         this.vexbot$ps = new class_3222[n];
         this.vexbot$x = new double[n];
         this.vexbot$z = new double[n];
      }

      int i = 0;

      for (class_3222 p : all) {
         this.vexbot$ps[i] = p;
         this.vexbot$x[i] = p.method_23317();
         this.vexbot$z[i] = p.method_23321();
         i++;
      }

      this.vexbot$n = i;
      this.vexbot$last = 0;
      this.vexbot$live = true;
   }

   @Inject(
      method = {"method_67497"},
      at = {@At("RETURN")},
      require = 0
   )
   private void vexbot$release(List<class_2818> out, CallbackInfo ci) {
      this.vexbot$live = false;
      Arrays.fill(this.vexbot$ps, 0, this.vexbot$n, null);
   }

   @Inject(
      method = {"method_61261"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void vexbot$scanArrays(class_1923 pos, CallbackInfoReturnable<Boolean> cir) {
      if (this.vexbot$live) {
         double bx = pos.method_33940();
         double bz = pos.method_33942();
         int n = this.vexbot$n;
         double[] xs = this.vexbot$x;
         double[] zs = this.vexbot$z;
         int last = this.vexbot$last;
         if (last < n) {
            double dx = bx - xs[last];
            double dz = bz - zs[last];
            if (dx * dx + dz * dz < 16384.0 && this.method_38782(this.vexbot$ps[last], pos)) {
               cir.setReturnValue(true);
               return;
            }
         }

         for (int i = 0; i < n; i++) {
            double dx = bx - xs[i];
            double dz = bz - zs[i];
            if (!(dx * dx + dz * dz >= 16384.0) && this.method_38782(this.vexbot$ps[i], pos)) {
               this.vexbot$last = i;
               cir.setReturnValue(true);
               return;
            }
         }

         cir.setReturnValue(false);
      }
   }
}
