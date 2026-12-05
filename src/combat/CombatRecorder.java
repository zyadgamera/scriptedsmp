package vexbot.combat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.class_1802;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.tierlab.TierLab;

public final class CombatRecorder {
   private static final double FOCUS_RANGE = 48.0;
   private static final int MAX_ROWS = 400000;
   private static final String HEADER = "tick,kind,name,isBot,x,y,z,yaw,pitch,health,blocking,sprinting,onGround,attackCharge,target,damage,crit,targetBlocking";
   private static volatile boolean recording = false;
   private static boolean capped = false;
   private static String focusName = null;
   private static int tick = 0;
   private static long startMillis = 0L;
   private static final List<String> rows = new ArrayList<>();
   private static final Map<String, Boolean> prevShieldHeld = new HashMap<>();

   private CombatRecorder() {
   }

   public static synchronized boolean isRecording() {
      return recording;
   }

   public static synchronized void start(String focus, long nowMillis) {
      recording = true;
      capped = false;
      focusName = focus;
      tick = 0;
      startMillis = nowMillis;
      rows.clear();
      prevShieldHeld.clear();
      rows.add("tick,kind,name,isBot,x,y,z,yaw,pitch,health,blocking,sprinting,onGround,attackCharge,target,damage,crit,targetBlocking");
   }

   public static synchronized String stop(MinecraftServer server) {
      if (!recording) {
         return null;
      } else {
         recording = false;
         capped = false;
         if (rows.size() <= 1) {
            rows.clear();
            return null;
         } else {
            try {
               Path dir = server.method_3831().resolve("vexbot-recordings");
               Files.createDirectories(dir);
               Path file = dir.resolve("combat-" + startMillis + ".csv");
               Files.write(file, rows);
               rows.clear();
               return file.toString();
            } catch (IOException var3) {
               rows.clear();
               return "ERROR: " + var3.getMessage();
            }
         }
      }
   }

   public static synchronized void onServerTick(MinecraftServer server) {
      if (recording && !capped) {
         tick++;
         class_3222 focus = focusName != null ? server.method_3760().method_14566(focusName) : null;
         class_243 center = focus != null ? focus.method_73189() : null;

         for (class_3222 p : server.method_3760().method_14571()) {
            if (p.method_5805()) {
               boolean isFocus = p.method_5477().getString().equals(focusName);
               if (center == null || isFocus || !(p.method_73189().method_1025(center) > 2304.0)) {
                  recordState(p);
               }
            }
         }

         if (rows.size() >= 400000) {
            capped = true;
         }
      }
   }

   public static synchronized void logHit(class_3222 attacker, class_3222 victim, float damage) {
      TierLab.onHit(attacker, victim, damage);
      if (recording && !capped) {
         boolean crit = !attacker.method_24828() && attacker.method_18798().field_1351 < 0.0 && attacker.field_6017 > 0.0 && !attacker.method_5799();
         rows.add(row("HIT", attacker, victim.method_5477().getString(), damage, crit, victim.method_6039()));
      }
   }

   private static void recordState(class_3222 p) {
      String name = p.method_5477().getString();
      boolean shieldHeld = p.method_6115() && p.method_6030().method_31574(class_1802.field_8255);
      Boolean prev = prevShieldHeld.get(name);
      if (prev == null || prev != shieldHeld) {
         prevShieldHeld.put(name, shieldHeld);
         if (prev != null) {
            rows.add(row(shieldHeld ? "SHIELD_UP" : "SHIELD_DOWN", p, "", 0.0F, false, false));
         }
      }

      rows.add(row("STATE", p, "", 0.0F, false, false));
   }

   private static String row(String kind, class_3222 p, String target, float damage, boolean crit, boolean targetBlocking) {
      boolean isBot = McCompat.tags(p).contains("vexbot");
      boolean isEvent = !kind.equals("STATE");
      boolean isHit = kind.equals("HIT");
      return String.join(
         ",",
         Integer.toString(tick),
         kind,
         csv(p.method_5477().getString()),
         Boolean.toString(isBot),
         f(p.method_23317()),
         f(p.method_23318()),
         f(p.method_23321()),
         f(p.method_36454()),
         f(p.method_36455()),
         f(p.method_6032()),
         Boolean.toString(p.method_6039()),
         Boolean.toString(p.method_5624()),
         Boolean.toString(p.method_24828()),
         f(p.method_7261(0.0F)),
         csv(target),
         isHit ? f(damage) : "",
         isHit ? Boolean.toString(crit) : "",
         isEvent && isHit ? Boolean.toString(targetBlocking) : ""
      );
   }

   private static String f(double v) {
      return String.format(Locale.ROOT, "%.3f", v);
   }

   private static String csv(String s) {
      return s == null ? "" : s.replace(",", "_");
   }
}
