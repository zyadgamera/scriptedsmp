package vexbot.fakeplayer.bot;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.class_1297;
import net.minecraft.class_1922;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_238;
import net.minecraft.class_247;
import net.minecraft.class_259;
import net.minecraft.class_265;
import net.minecraft.class_2680;
import net.minecraft.class_2818;
import net.minecraft.class_2826;
import net.minecraft.class_3218;
import net.minecraft.class_3532;
import net.minecraft.class_3726;
import net.minecraft.class_2338.class_2339;
import vexbot.platform.Internals;
import vexbot.platform.Platform;

final class BotCollisionSweep {
   static final int CLEAR = 0;
   static final int HIT = 1;
   static final int UNKNOWN = 2;
   static final boolean ENABLED = Platform.isInstalled() && "Fabric".equals(Platform.get().loaderName()) && !Platform.get().isModLoaded("moonrise");
   private static final Predicate<class_2680> RING_STATE = state -> state.method_26209() || state.method_27852(class_2246.field_10008);
   private final class_3218 level;
   private final class_1297 entity;
   private final class_238 box;
   private final boolean suffocatingOnly;
   private final boolean support;
   private class_2338 supportPos;
   private double supportDistance = Double.MAX_VALUE;
   private final class_2339 pos = new class_2339();
   private int minX;
   private int maxX;
   private int minY;
   private int maxY;
   private int minZ;
   private int maxZ;
   private int cx0;
   private int cz0;
   private int sy0;
   private class_2818 c0;
   private class_2818 c1;
   private class_2818 c2;
   private class_2818 c3;
   private int ring;
   private class_3726 context;
   private class_265 boxShape;

   private BotCollisionSweep(class_3218 level, class_1297 entity, class_238 box, boolean suffocatingOnly, boolean support) {
      this.level = level;
      this.entity = entity;
      this.box = box;
      this.suffocatingOnly = suffocatingOnly;
      this.support = support;
   }

   static int sweep(class_3218 level, class_1297 entity, class_238 box, boolean suffocatingOnly) {
      BotCollisionSweep sweep = new BotCollisionSweep(level, entity, box, suffocatingOnly, false);
      if (!sweep.open()) {
         return 2;
      } else {
         return sweep.walk() ? 1 : 0;
      }
   }

   static Optional<class_2338> supportingBlock(class_3218 level, class_1297 entity, class_238 box) {
      BotCollisionSweep sweep = new BotCollisionSweep(level, entity, box, false, true);
      if (!sweep.open()) {
         return null;
      } else {
         sweep.walk();
         return Optional.ofNullable(sweep.supportPos);
      }
   }

   private boolean open() {
      if (this.level.method_27982()) {
         return false;
      } else {
         this.minX = class_3532.method_15357(this.box.field_1323 - 1.0E-7) - 1;
         this.maxX = class_3532.method_15357(this.box.field_1320 + 1.0E-7) + 1;
         this.minY = class_3532.method_15357(this.box.field_1322 - 1.0E-7) - 1;
         this.maxY = class_3532.method_15357(this.box.field_1325 + 1.0E-7) + 1;
         this.minZ = class_3532.method_15357(this.box.field_1321 - 1.0E-7) - 1;
         this.maxZ = class_3532.method_15357(this.box.field_1324 + 1.0E-7) + 1;
         this.cx0 = this.minX >> 4;
         this.cz0 = this.minZ >> 4;
         this.sy0 = this.minY >> 4;
         int cx1 = this.maxX >> 4;
         int cz1 = this.maxZ >> 4;
         int sy1 = this.maxY >> 4;
         if (cx1 - this.cx0 <= 1 && cz1 - this.cz0 <= 1 && sy1 - this.sy0 <= 7) {
            Internals internals = Internals.get();
            if ((this.c0 = internals.fullChunkNow(this.level, this.cx0, this.cz0)) == null) {
               return false;
            } else {
               this.c1 = this.c2 = this.c3 = this.c0;
               if (cx1 != this.cx0 && (this.c1 = internals.fullChunkNow(this.level, cx1, this.cz0)) == null) {
                  return false;
               } else if (cz1 != this.cz0 && (this.c2 = internals.fullChunkNow(this.level, this.cx0, cz1)) == null) {
                  return false;
               } else if (cx1 != this.cx0 && cz1 != this.cz0 && (this.c3 = internals.fullChunkNow(this.level, cx1, cz1)) == null) {
                  return false;
               } else {
                  this.ring = this.ringSections(this.c0, sy1);
                  if (cx1 != this.cx0) {
                     this.ring = this.ring | this.ringSections(this.c1, sy1) << 8;
                  }

                  if (cz1 != this.cz0) {
                     this.ring = this.ring | this.ringSections(this.c2, sy1) << 16;
                  }

                  if (cx1 != this.cx0 && cz1 != this.cz0) {
                     this.ring = this.ring | this.ringSections(this.c3, sy1) << 24;
                  }

                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   private int ringSections(class_2818 chunk, int sy1) {
      class_2826[] sections = chunk.method_12006();
      int bits = 0;

      for (int sy = this.sy0; sy <= sy1; sy++) {
         int index = chunk.method_31602(sy << 4);
         if (index >= 0 && index < sections.length) {
            class_2826 section = sections[index];
            if (!section.method_38292() && section.method_19523(RING_STATE)) {
               bits |= 1 << sy - this.sy0;
            }
         }
      }

      return bits;
   }

   private boolean walk() {
      class_1922 getter = null;
      int getterColumn = -1;

      for (int z = this.minZ; z <= this.maxZ; z++) {
         int zEdge = z != this.minZ && z != this.maxZ ? 0 : 1;
         int zColumn = z >> 4 != this.cz0 ? 2 : 0;

         for (int y = this.minY; y <= this.maxY; y++) {
            int yzEdge = zEdge + (y != this.minY && y != this.maxY ? 0 : 1);
            int section = (y >> 4) - this.sy0;

            for (int x = this.minX; x <= this.maxX; x++) {
               int type = yzEdge + (x != this.minX && x != this.maxX ? 0 : 1);
               if (type != 3) {
                  int column = zColumn + (x >> 4 != this.cx0 ? 1 : 0);
                  if (getter == null || column != getterColumn) {
                     getter = this.level.method_22338(x >> 4, z >> 4);
                     getterColumn = column;
                     if (getter == null) {
                        continue;
                     }
                  }

                  class_2818 chunk = column == 0 ? this.c0 : (column == 1 ? this.c1 : (column == 2 ? this.c2 : this.c3));
                  if (type == 0 || getter != chunk || (this.ring & 1 << column * 8 + section) != 0) {
                     this.pos.method_10103(x, y, z);
                     class_2680 state = getter.method_8320(this.pos);
                     if ((!this.suffocatingOnly || state.method_26228(getter, this.pos))
                        && (type != 1 || state.method_26209())
                        && (type != 2 || state.method_27852(class_2246.field_10008))
                        && this.yields(state, x, y, z)) {
                        if (!this.support) {
                           return true;
                        }

                        double distance = this.pos.method_19770(this.entity.method_73189());
                        if (distance < this.supportDistance
                           || distance == this.supportDistance && (this.supportPos == null || this.supportPos.method_10265(this.pos) < 0)) {
                           this.supportPos = this.pos.method_10062();
                           this.supportDistance = distance;
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private boolean yields(class_2680 state, int x, int y, int z) {
      if (this.context == null) {
         this.context = class_3726.method_16195(this.entity);
      }

      class_265 shape = this.context.method_62878(state, this.level, this.pos);
      if (shape == class_259.method_1077()) {
         return this.box.method_1003(x, y, z, x + 1.0, y + 1.0, z + 1.0);
      } else {
         class_265 moved = shape.method_66507(this.pos);
         if (moved.method_1110()) {
            return false;
         } else {
            if (this.boxShape == null) {
               this.boxShape = class_259.method_1078(this.box);
            }

            return class_259.method_1074(moved, this.boxShape, class_247.field_16896);
         }
      }
   }
}
