package vexbot.nullsys;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.class_1701;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_2741;
import net.minecraft.class_3218;
import net.minecraft.class_5819;
import net.minecraft.class_2350.class_2351;
import net.minecraft.class_2350.class_2353;
import vexbot.compat.McCompat;

public final class NullPortals {
   public static final int FRAME_W = 4;
   public static final int FRAME_H = 5;
   private static final double CLUSTER_HEIGHT_SCALE = 0.52;
   private static final int CLUSTER_TRIES = 120;
   private static final int RING_STRIDE = 5;
   private static final double RING_PORTALS_PER_TICK = 1.3;
   private static final int TNT_RING_HEIGHT = 24;
   private static final int TNT_BACK = 14;
   private static final int TNT_PER_ROW = 8;
   private static final int TNT_LANE = 7;
   private static final int CART_GAP_MIN = 12;
   private static final int CART_GAP_MAX = 20;
   private static final double CART_SPEED_MIN = 0.15;
   private static final double CART_SPEED_MAX = 0.4;
   private static final double CART_LIFT_MIN = 0.1;
   private static final double CART_LIFT_MAX = 0.25;
   private static final double CART_FAN_DEGREES = 12.0;
   private static final int GROUND_SEARCH = 6;

   private NullPortals() {
   }

   public static void buildPortal(class_3218 level, class_2338 base, class_2351 axis) {
      class_2680 obsidian = class_2246.field_10540.method_9564();
      class_2680 portal = (class_2680)class_2246.field_10316.method_9564().method_11657(class_2741.field_12529, axis);

      for (int dy = 0; dy < 5; dy++) {
         for (int dw = 0; dw < 4; dw++) {
            if (dw == 0 || dw == 3 || dy == 0 || dy == 4) {
               level.method_8501(along(base, axis, dw, dy), obsidian);
            }
         }
      }

      lightInterior(level, base, axis);
   }

   public static void lightInterior(class_3218 level, class_2338 base, class_2351 axis) {
      class_2680 portal = (class_2680)class_2246.field_10316.method_9564().method_11657(class_2741.field_12529, axis);
      int flags = 18;

      for (int dy = 1; dy <= 3; dy++) {
         for (int dw = 1; dw <= 2; dw++) {
            level.method_8652(along(base, axis, dw, dy), portal, 18);
         }
      }
   }

   public static void breakPortal(class_3218 level, class_2338 base, class_2351 axis) {
      class_2680 air = class_2246.field_10124.method_9564();

      for (int dy = 0; dy < 5; dy++) {
         for (int dw = 0; dw < 4; dw++) {
            level.method_8501(along(base, axis, dw, dy), air);
         }
      }
   }

   private static class_2338 along(class_2338 base, class_2351 axis, int dw, int dy) {
      return axis == class_2351.field_11048 ? base.method_10069(dw, dy, 0) : base.method_10069(0, dy, dw);
   }

   public static class_243 mouth(NullPortals.Slot slot) {
      class_2338 b = slot.base();
      double cx = slot.axis() == class_2351.field_11048 ? b.method_10263() + 2.0 : b.method_10263() + 0.5 + slot.side();
      double cz = slot.axis() == class_2351.field_11048 ? b.method_10260() + 0.5 + slot.side() : b.method_10260() + 2.0;
      return new class_243(cx, b.method_10264() + 1, cz);
   }

   public static List<NullPortals.Slot> cluster(class_3218 level, class_243 centre, int portals, Random rng) {
      List<NullPortals.Slot> out = new ArrayList<>();
      double spread = portals == 1 ? 0.0 : 7.5 + 2.9 * Math.sqrt(portals);
      double rise = portals == 1 ? 0.0 : (8.0 + 3.0 * Math.sqrt(portals)) * 0.52;

      for (int i = 0; i < portals; i++) {
         NullPortals.Slot chosen = null;

         for (int t = 0; t < 120; t++) {
            double r = spread * Math.sqrt(rng.nextDouble());
            double a = rng.nextDouble() * Math.PI * 2.0;
            class_2351 axis = rng.nextBoolean() ? class_2351.field_11048 : class_2351.field_11051;
            double px = centre.field_1352 + Math.cos(a) * r;
            double pz = centre.field_1350 + Math.sin(a) * r;
            double roll = rng.nextDouble();
            double py = portals != 1 && !(roll < 0.4)
               ? centre.field_1351 + rise * (roll < 0.75 ? 0.4 + rng.nextDouble() * 0.2 : 0.85 + rng.nextDouble() * 0.15)
               : groundUnder(level, px, centre.field_1351, pz, axis);
            chosen = new NullPortals.Slot(corner(px, py, pz, axis), axis, rng.nextBoolean() ? 1 : -1);
            if (clearOf(chosen, out)) {
               break;
            }
         }

         if (chosen != null) {
            out.add(chosen);
         }
      }

      return out;
   }

   public static List<NullPortals.Slot> ring(class_3218 level, class_243 centre, int portals, Random rng) {
      int perSide = (portals + 3) / 4;
      int span = perSide * 5 - 1;
      int x0 = (int)Math.floor(centre.field_1352 - span / 2.0);
      int z0 = (int)Math.floor(centre.field_1350 - span / 2.0);
      int y = (int)Math.floor(centre.field_1351);
      int zNear = z0 - 2;
      int zFar = z0 + span + 1;
      int xNear = x0 - 2;
      int xFar = x0 + span + 1;
      List<List<NullPortals.Slot>> sides = new ArrayList<>();
      List<NullPortals.Slot> north = new ArrayList<>();

      for (int i = 0; i < perSide; i++) {
         north.add(groundSlot(level, x0 + i * 5, y, zNear, class_2351.field_11048, 1));
      }

      sides.add(north);
      List<NullPortals.Slot> east = new ArrayList<>();

      for (int i = 0; i < perSide; i++) {
         east.add(groundSlot(level, xFar, y, z0 + i * 5, class_2351.field_11051, -1));
      }

      sides.add(east);
      List<NullPortals.Slot> south = new ArrayList<>();

      for (int i = perSide - 1; i >= 0; i--) {
         south.add(groundSlot(level, x0 + i * 5, y, zFar, class_2351.field_11048, -1));
      }

      sides.add(south);
      List<NullPortals.Slot> west = new ArrayList<>();

      for (int i = perSide - 1; i >= 0; i--) {
         west.add(groundSlot(level, xNear, y, z0 + i * 5, class_2351.field_11051, 1));
      }

      sides.add(west);
      Collections.rotate(sides, rng.nextInt(4));
      List<NullPortals.Slot> all = new ArrayList<>();

      for (List<NullPortals.Slot> s : sides) {
         all.addAll(s);
      }

      return new ArrayList<>(all.subList(0, Math.min(portals, all.size())));
   }

   public static List<NullPortals.Slot> tntBattery(class_243 centre, int portals, Random rng) {
      class_2350 facing = class_2353.field_11062.method_10183(class_5819.method_43049(rng.nextLong()));
      class_2350 lane = facing.method_10170();
      boolean alongZ = facing.method_10166() == class_2351.field_11051;
      int side = alongZ ? facing.method_10165() : facing.method_10148();
      double bx = centre.field_1352 - facing.method_10148() * 14;
      double bz = centre.field_1350 - facing.method_10165() * 14;
      List<NullPortals.Slot> out = new ArrayList<>();

      for (int i = 0; i < portals; i++) {
         int row = i / 8;
         int col = i % 8;
         int inRow = Math.min(8, portals - row * 8);
         double off = (col - (inRow - 1) / 2.0) * 7.0;
         double px = bx + lane.method_10148() * off;
         double pz = bz + lane.method_10165() * off;
         int py = (int)Math.floor(centre.field_1351) + 24 + row * 6 + rng.nextInt(3);
         class_2338 base = alongZ
            ? new class_2338((int)Math.floor(px) - 2, py, (int)Math.floor(pz))
            : new class_2338((int)Math.floor(px), py, (int)Math.floor(pz) - 2);
         out.add(new NullPortals.Slot(base, alongZ ? class_2351.field_11048 : class_2351.field_11051, side));
      }

      return out;
   }

   public static void launchCart(class_3218 level, NullPortals.Slot slot, class_243 target, double speed, Random rng) {
      class_243 from = mouth(slot);
      class_1701 cart = McCompat.newTntMinecart(level);
      cart.method_5814(from.field_1352, from.field_1351, from.field_1350);
      double dx = target.field_1352 - from.field_1352;
      double dz = target.field_1350 - from.field_1350;
      double flat = Math.sqrt(dx * dx + dz * dz);
      if (flat < 1.0E-4) {
         dx = slot.side();
         dz = 0.0;
         flat = 1.0;
      }

      double fan = Math.toRadians((rng.nextDouble() * 2.0 - 1.0) * 12.0);
      double ux = dx / flat * Math.cos(fan) - dz / flat * Math.sin(fan);
      double uz = dx / flat * Math.sin(fan) + dz / flat * Math.cos(fan);
      double lift = 0.1 + rng.nextDouble() * 0.15;
      cart.method_18800(ux * speed, lift, uz * speed);
      level.method_8649(cart);
   }

   public static double[] cartSpeeds(int carts, Random rng) {
      double[] s = new double[carts];

      for (int i = 0; i < carts; i++) {
         s[i] = 0.15 + rng.nextDouble() * 0.25;
      }

      Arrays.sort(s);
      return s;
   }

   public static int cartGap(Random rng) {
      return 12 + rng.nextInt(9);
   }

   public static int openTick(int i, int n, Random rng) {
      if (i == 0) {
         return 0;
      } else {
         double step = Math.max(0.7692307692307693, 12.0 / n);
         return Math.max(1, (int)Math.round(i * step) + rng.nextInt(3) - 1);
      }
   }

   public static int ringArrivalDelay(int i, int n, Random rng) {
      int last = (int)((n - 1) / 1.3);
      int mine = (int)(i / 1.3);
      return last - mine + 6 + rng.nextInt(9);
   }

   public static int ringOpenTick(int i) {
      return (int)(i / 1.3);
   }

   public static int[] split(int total, int parts) {
      int[] out = new int[Math.max(1, parts)];
      if (parts <= 0) {
         return out;
      } else {
         int each = total / parts;
         int extra = total % parts;

         for (int i = 0; i < parts; i++) {
            out[i] = each + (i < extra ? 1 : 0);
         }

         return out;
      }
   }

   public static int ground(class_3218 level, int x, int y, int z) {
      for (int d = 0; d <= 6; d++) {
         for (int cy : new int[]{y - d, y + d}) {
            class_2338 at = new class_2338(x, cy, z);
            boolean floorBelow = !level.method_8320(at.method_10074()).method_26220(level, at.method_10074()).method_1110();
            boolean roomHere = level.method_8320(at).method_26220(level, at).method_1110();
            if (floorBelow && roomHere) {
               return cy;
            }
         }
      }

      return y;
   }

   private static NullPortals.Slot groundSlot(class_3218 level, int x, int y, int z, class_2351 axis, int side) {
      int probeX = axis == class_2351.field_11048 ? x + 1 : x;
      int probeZ = axis == class_2351.field_11051 ? z + 1 : z;
      return new NullPortals.Slot(new class_2338(x, ground(level, probeX, y, probeZ), z), axis, side);
   }

   private static double groundUnder(class_3218 level, double x, double y, double z, class_2351 axis) {
      class_2338 c = corner(x, y, z, axis);
      int probeX = axis == class_2351.field_11048 ? c.method_10263() + 1 : c.method_10263();
      int probeZ = axis == class_2351.field_11051 ? c.method_10260() + 1 : c.method_10260();
      return ground(level, probeX, (int)Math.floor(y), probeZ);
   }

   private static class_2338 corner(double x, double y, double z, class_2351 axis) {
      return axis == class_2351.field_11048 ? class_2338.method_49637(x - 2.0, y, z) : class_2338.method_49637(x, y, z - 2.0);
   }

   private static boolean clearOf(NullPortals.Slot slot, List<NullPortals.Slot> placed) {
      class_238 mine = footprint(slot).method_1009(3.0, 0.0, 3.0);

      for (NullPortals.Slot other : placed) {
         class_238 theirs = footprint(other);
         boolean overlaps = mine.field_1323 < theirs.field_1320
            && theirs.field_1323 < mine.field_1320
            && mine.field_1321 < theirs.field_1324
            && theirs.field_1321 < mine.field_1324;
         if (overlaps) {
            return false;
         }
      }

      return true;
   }

   private static class_238 footprint(NullPortals.Slot slot) {
      class_2338 a = slot.base();
      class_2338 b = slot.axis() == class_2351.field_11048 ? a.method_10069(3, 4, 0) : a.method_10069(0, 4, 3);
      return new class_238(a.method_10263(), a.method_10264(), a.method_10260(), b.method_10263() + 1, b.method_10264() + 1, b.method_10260() + 1);
   }

   public static enum Shape {
      CLUSTER,
      SQUARE,
      TNTMINECART;

      public static List<String> names() {
         List<String> out = new ArrayList<>();

         for (NullPortals.Shape s : values()) {
            out.add(s.name().toLowerCase(Locale.ROOT));
         }

         return out;
      }

      public static NullPortals.Shape parse(String raw) {
         if (raw == null) {
            return null;
         } else {
            for (NullPortals.Shape s : values()) {
               if (s.name().equalsIgnoreCase(raw.strip())) {
                  return s;
               }
            }

            return null;
         }
      }
   }

   public record Slot(class_2338 base, class_2351 axis, int side) {
   }
}
