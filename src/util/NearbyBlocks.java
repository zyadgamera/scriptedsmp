package vexbot.util;

import net.minecraft.class_1937;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_3610;
import net.minecraft.class_3612;
import net.minecraft.class_4076;

public final class NearbyBlocks {
   private final class_1937 level;
   private class_2818 chunkA;
   private class_2818 chunkB;
   private int ax;
   private int az;
   private int bx;
   private int bz;

   public NearbyBlocks(class_1937 level) {
      this.level = level;
   }

   public class_1937 level() {
      return this.level;
   }

   public class_2680 state(class_2338 pos) {
      return !this.level.method_76805(pos) ? class_2246.field_10243.method_9564() : this.chunk(pos).method_8320(pos);
   }

   public class_3610 fluid(class_2338 pos) {
      return !this.level.method_76805(pos) ? class_3612.field_15906.method_15785() : this.chunk(pos).method_8316(pos);
   }

   public boolean solid(class_2338 pos) {
      return !this.state(pos).method_26220(this.level, pos).method_1110();
   }

   private class_2818 chunk(class_2338 pos) {
      int cx = class_4076.method_18675(pos.method_10263());
      int cz = class_4076.method_18675(pos.method_10260());
      if (this.chunkA != null && cx == this.ax && cz == this.az) {
         return this.chunkA;
      } else if (this.chunkB != null && cx == this.bx && cz == this.bz) {
         class_2818 c = this.chunkB;
         this.chunkB = this.chunkA;
         this.bx = this.ax;
         this.bz = this.az;
         this.chunkA = c;
         this.ax = cx;
         this.az = cz;
         return c;
      } else {
         class_2818 c = this.level.method_8497(cx, cz);
         this.chunkB = this.chunkA;
         this.bx = this.ax;
         this.bz = this.az;
         this.chunkA = c;
         this.ax = cx;
         this.az = cz;
         return c;
      }
   }
}
