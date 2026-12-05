package vexbot.bot.ai;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2960;
import net.minecraft.class_7923;

public final class RestockPlan {
   private static final Map<class_1792, Integer> GLOBAL = new ConcurrentHashMap<>();
   private static final Map<String, Map<class_1792, Integer>> TEAMS = new ConcurrentHashMap<>();

   private RestockPlan() {
   }

   public static int carryTarget(String teamName, class_1799 stack) {
      class_1792 item = stack.method_7909();
      if (teamName != null && !teamName.isBlank()) {
         Map<class_1792, Integer> t = TEAMS.get(teamName.toLowerCase(Locale.ROOT));
         if (t != null) {
            Integer v = t.get(item);
            if (v != null) {
               return v;
            }
         }
      }

      Integer g = GLOBAL.get(item);
      return g == null ? -1 : g;
   }

   public static void set(String teamName, class_1792 item, int count) {
      Map<class_1792, Integer> target = teamName != null && !teamName.isBlank()
         ? TEAMS.computeIfAbsent(teamName.toLowerCase(Locale.ROOT), k -> new ConcurrentHashMap<>())
         : GLOBAL;
      if (count <= 0) {
         target.remove(item);
      } else {
         target.put(item, count);
      }
   }

   public static void clear(String teamName) {
      if (teamName != null && !teamName.isBlank()) {
         TEAMS.remove(teamName.toLowerCase(Locale.ROOT));
      } else {
         GLOBAL.clear();
      }
   }

   public static Map<String, Integer> view(String teamName) {
      Map<class_1792, Integer> src = teamName != null && !teamName.isBlank() ? TEAMS.getOrDefault(teamName.toLowerCase(Locale.ROOT), Map.of()) : GLOBAL;
      Map<String, Integer> out = new LinkedHashMap<>();
      src.forEach((item, n) -> out.put(class_7923.field_41178.method_10221(item).toString(), n));
      return out;
   }

   public static void load(String teamName, Map<String, Integer> saved) {
      clear(teamName);
      saved.forEach((id, n) -> {
         class_1792 item = resolve(id);
         if (item != null) {
            set(teamName, item, n);
         }
      });
   }

   public static class_1792 resolve(String id) {
      class_2960 key = class_2960.method_12829(id.contains(":") ? id : "minecraft:" + id);
      return key == null ? null : (class_1792)class_7923.field_41178.method_17966(key).orElse(null);
   }
}
