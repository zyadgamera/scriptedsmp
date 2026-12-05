package vexbot.panel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.class_1297;
import net.minecraft.class_1533;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2487;
import net.minecraft.class_2583;
import net.minecraft.class_2683;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3959;
import net.minecraft.class_9209;
import net.minecraft.class_9279;
import net.minecraft.class_9290;
import net.minecraft.class_9334;
import net.minecraft.class_22.class_5637;
import net.minecraft.class_239.class_240;
import net.minecraft.class_3959.class_242;
import net.minecraft.class_3959.class_3960;
import net.minecraft.server.MinecraftServer;
import vexbot.compat.McCompat;
import vexbot.i18n.VexText;
import vexbot.platform.Platform;

public final class ControlPanel {
   public static final String TAG = "VexBotPanel";
   private static final double SCAN_RANGE = 48.0;
   private static final double VIEW_RANGE = 40.0;
   private static final double POINT_RANGE = 24.0;
   private static final int CLICK_GAP = 5;
   private static final int FULL_RESEND = 600;
   private static volatile List<PanelScreen> screens = List.of();
   private static final Map<UUID, ControlPanel.Hover> HOVER = new HashMap<>();
   private static final Map<UUID, ControlPanel.Viewer> VIEWERS = new HashMap<>();

   private ControlPanel() {
   }

   public static void init(Platform p) {
      p.addInputInterceptor(new Platform.InputInterceptor() {
         @Override
         public boolean onEntityClick(class_3222 player, class_1297 target, boolean attack) {
            return target instanceof class_1533 f && ControlPanel.holdsPanel(f) ? !attack || !player.method_5715() : false;
         }

         @Override
         public boolean onBlockClick(class_3222 player, class_2338 pos, boolean attack) {
            return ControlPanel.HOVER.containsKey(player.method_5667());
         }

         @Override
         public void onSwing(class_3222 player) {
            if (ControlPanel.HOVER.containsKey(player.method_5667()) && !player.method_5715()) {
               ControlPanel.Viewer v = ControlPanel.VIEWERS.get(player.method_5667());
               if (v != null) {
                  int now = player.method_51469().method_8503().method_3780();
                  if (now - v.lastClick >= 5) {
                     v.lastClick = now;
                     v.pendingClicks++;
                  }
               }
            }
         }

         @Override
         public boolean onHotbarChange(class_3222 player, int from, int to) {
            if (!ControlPanel.HOVER.containsKey(player.method_5667())) {
               return false;
            } else {
               ControlPanel.Viewer v = ControlPanel.VIEWERS.get(player.method_5667());
               if (v != null) {
                  v.pendingScroll += (to - from + 9) % 9 <= 4 ? 1 : -1;
               }

               return true;
            }
         }
      });
      p.onEndServerTick(ControlPanel::tick);
   }

   public static class_1799 create(class_3218 level, int count) {
      class_1799 stack = new class_1799(class_1802.field_8204, Math.max(1, Math.min(64, count)));
      stack.method_57379(class_9334.field_49646, level.method_17889());
      class_2487 tag = new class_2487();
      tag.method_10556("VexBotPanel", true);
      stack.method_57379(class_9334.field_49628, class_9279.method_57456(tag));
      stack.method_57379(class_9334.field_49631, VexText.literal("§6VexBot Control Panel").method_10862(class_2583.field_24360.method_10978(false)));
      stack.method_57379(
         class_9334.field_49632,
         new class_9290(
            List.of(
               VexText.literal("§7Put it in an item frame. Frames side by side").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal("§7on one wall join into a bigger screen.").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal("§7Aim to point, left-click to click,").method_10862(class_2583.field_24360.method_10978(false)),
               VexText.literal("§7mouse wheel to scroll. Sneak-punch to take down.").method_10862(class_2583.field_24360.method_10978(false))
            )
         )
      );
      return stack;
   }

   public static boolean isPanel(class_1799 stack) {
      if (!stack.method_7960() && stack.method_31574(class_1802.field_8204)) {
         class_9279 data = (class_9279)stack.method_58694(class_9334.field_49628);
         return data != null && data.method_57461().method_68566("VexBotPanel", false);
      } else {
         return false;
      }
   }

   static boolean holdsPanel(class_1533 f) {
      return isPanel(f.method_6940());
   }

   static boolean isBot(class_3222 p) {
      return McCompat.tags(p).contains("vexbot");
   }

   private static void tick(MinecraftServer server) {
      int now = server.method_3780();
      if (now % 20 == 0) {
         scan(server);
      }

      List<PanelScreen> all = screens;
      if (all.isEmpty()) {
         HOVER.clear();
         if (!VIEWERS.isEmpty()) {
            VIEWERS.clear();
         }
      } else {
         HOVER.clear();
         Set<UUID> online = new HashSet<>();

         for (class_3222 p : List.copyOf(server.method_3760().method_14571())) {
            if (!isBot(p)) {
               List<PanelScreen> near = new ArrayList<>();

               for (PanelScreen s : all) {
                  if (s.level == p.method_51469()) {
                     class_243 eye = p.method_33571();
                     if (!(eye.method_1022(s.center()) > 40.0) && !(eye.method_1020(s.origin).method_1026(s.normal) <= 0.0)) {
                        near.add(s);
                     }
                  }
               }

               if (!near.isEmpty()) {
                  online.add(p.method_5667());
                  ControlPanel.Viewer v = VIEWERS.computeIfAbsent(p.method_5667(), k -> new ControlPanel.Viewer());
                  if (v.player != p || v.level != p.method_51469() || now - v.fullAt >= 600) {
                     v.player = p;
                     v.level = p.method_51469();
                     v.fullAt = now;
                     v.sent.clear();
                  }

                  ControlPanel.Hover hover = null;
                  if (!p.method_7325()) {
                     class_243 eye = p.method_33571();
                     class_243 look = p.method_5720();
                     double best = Double.MAX_VALUE;

                     for (PanelScreen sx : near) {
                        double[] h = sx.hit(eye, look, 24.0);
                        if (h != null && !(h[2] >= best)) {
                           class_243 at = eye.method_1019(look.method_1021(h[2] - 0.05));
                           if (p.method_51469().method_17742(new class_3959(eye, at, class_3960.field_17558, class_242.field_1348, p)).method_17783()
                              == class_240.field_1333) {
                              best = h[2];
                              hover = new ControlPanel.Hover(sx, h[0], h[1]);
                           }
                        }
                     }
                  }

                  if (hover != null) {
                     HOVER.put(p.method_5667(), hover);
                  }

                  int clicks = v.pendingClicks;
                  int scroll = v.pendingScroll;
                  v.pendingClicks = 0;
                  v.pendingScroll = 0;

                  for (PanelScreen sxx : near) {
                     PanelUi.Session ses = v.sessions.computeIfAbsent(sxx.key, k -> new PanelUi.Session());
                     boolean on = hover != null && hover.screen() == sxx;
                     PanelCanvas canvas = ses.canvas(sxx.cols, sxx.rows);
                     int cx = on ? (int)(hover.sx() * 128.0 / canvas.scale) : -1;
                     int cy = on ? (int)(hover.sy() * 128.0 / canvas.scale) : -1;
                     boolean dirty = cx != ses.cx || cy != ses.cy;
                     ses.cx = cx;
                     ses.cy = cy;
                     if (on && scroll != 0) {
                        ses.scroll(scroll);
                        dirty = true;
                     }

                     if (on && clicks > 0) {
                        ses.click(server, p);
                        dirty = true;
                     }

                     if (dirty || ses.due(now) || v.sent.isEmpty()) {
                        try {
                           PanelUi.render(ses, canvas, server, p, now);
                        } catch (RuntimeException var20) {
                           vexbot.VexBot.LOGGER.warn("[VexBot] Control panel draw failed", var20);
                           ses.reset();
                           continue;
                        }

                        push(v, sxx, canvas);
                     }
                  }

                  v.sessions.keySet().removeIf(k -> near.stream().noneMatch(sxx -> sxx.key.equals(k)));
               }
            }
         }

         VIEWERS.keySet().retainAll(online);
      }
   }

   private static void scan(MinecraftServer server) {
      List<PanelScreen> out = new ArrayList<>();

      for (class_3218 level : server.method_3738()) {
         Map<Integer, class_1533> frames = new HashMap<>();

         for (class_3222 p : level.method_18456()) {
            if (!isBot(p)) {
               for (class_1533 f : level.method_8390(class_1533.class, p.method_5829().method_1014(48.0), ControlPanel::holdsPanel)) {
                  frames.put(f.method_5628(), f);
               }
            }
         }

         if (!frames.isEmpty()) {
            Map<Integer, class_1533> byMap = new HashMap<>();

            for (class_1533 f : frames.values()) {
               class_1799 st = f.method_6940();
               class_9209 id = (class_9209)st.method_58694(class_9334.field_49646);
               if (id == null || byMap.containsKey(id.comp_2315())) {
                  id = level.method_17889();
                  class_1799 copy = st.method_7972();
                  copy.method_57379(class_9334.field_49646, id);
                  f.method_6933(copy, false);
               }

               byMap.put(id.comp_2315(), f);
               if (f.method_6934() != 0) {
                  f.method_6939(0);
               }
            }

            out.addAll(PanelScreen.group(level, frames.values()));
         }
      }

      screens = List.copyOf(out);
   }

   private static void push(ControlPanel.Viewer v, PanelScreen s, PanelCanvas canvas) {
      for (int r = 0; r < s.rows; r++) {
         for (int c = 0; c < s.cols; c++) {
            class_9209 id = s.tiles[r * s.cols + c];
            if (id != null) {
               byte[] now = canvas.tile(c, r);
               byte[] was = v.sent.get(id.comp_2315());
               int x0 = 0;
               int y0 = 0;
               int x1 = 127;
               int y1 = 127;
               if (was != null) {
                  x0 = Integer.MAX_VALUE;
                  y0 = Integer.MAX_VALUE;
                  x1 = -1;
                  y1 = -1;

                  for (int y = 0; y < 128; y++) {
                     for (int x = 0; x < 128; x++) {
                        int i = y * 128 + x;
                        if (now[i] != was[i]) {
                           if (x < x0) {
                              x0 = x;
                           }

                           if (x > x1) {
                              x1 = x;
                           }

                           if (y < y0) {
                              y0 = y;
                           }

                           if (y > y1) {
                              y1 = y;
                           }
                        }
                     }
                  }

                  if (x1 < 0) {
                     continue;
                  }
               }

               int w = x1 - x0 + 1;
               int h = y1 - y0 + 1;
               byte[] patch = new byte[w * h];

               for (int y = 0; y < h; y++) {
                  System.arraycopy(now, (y0 + y) * 128 + x0, patch, y * w, w);
               }

               v.player.field_13987.method_14364(new class_2683(id, (byte)0, true, Optional.empty(), Optional.of(new class_5637(x0, y0, w, h, patch))));
               v.sent.put(id.comp_2315(), now);
            }
         }
      }
   }

   record Hover(PanelScreen screen, double sx, double sy) {
   }

   static final class Viewer {
      class_3222 player;
      class_3218 level;
      int fullAt;
      final Map<Integer, byte[]> sent = new HashMap<>();
      final Map<String, PanelUi.Session> sessions = new HashMap<>();
      int lastClick = -100;
      int pendingClicks;
      int pendingScroll;
   }
}
