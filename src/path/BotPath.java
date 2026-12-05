package vexbot.path;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_243;

public final class BotPath {
   public final String name;
   public String dimension;
   public final List<class_243> points = new ArrayList<>();
   public BotPath.Mode mode = BotPath.Mode.LOOP;
   public BotPath.Walk walk = BotPath.Walk.WALK;

   public BotPath(String name, String dimension) {
      this.name = name;
      this.dimension = dimension;
   }

   public int size() {
      return this.points.size();
   }

   public double length() {
      double d = 0.0;

      for (int i = 1; i < this.points.size(); i++) {
         d += this.points.get(i - 1).method_1022(this.points.get(i));
      }

      if (this.mode == BotPath.Mode.LOOP && this.points.size() > 2) {
         d += this.points.get(this.points.size() - 1).method_1022(this.points.get(0));
      }

      return d;
   }

   public class_243 pointAt(int index) {
      return index >= 0 && index < this.points.size() ? this.points.get(index) : null;
   }

   public static enum Mode {
      ONCE,
      LOOP,
      PINGPONG;
   }

   public static enum Walk {
      WALK,
      SPRINT,
      BUNNYHOP;
   }
}
