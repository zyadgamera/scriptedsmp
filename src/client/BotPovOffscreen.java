package vexbot.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.class_1011;
import net.minecraft.class_11246;
import net.minecraft.class_1132;
import net.minecraft.class_1297;
import net.minecraft.class_276;
import net.minecraft.class_310;
import net.minecraft.class_318;
import net.minecraft.class_3222;
import net.minecraft.class_332;
import net.minecraft.class_6367;
import net.minecraft.class_742;
import net.minecraft.class_9779;
import net.minecraft.class_758.class_4596;
import org.jcodec.api.awt.AWTSequenceEncoder;
import vexbot.mixin.GameRendererAccessor;
import vexbot.mixin.MinecraftRenderTargetAccessor;

public final class BotPovOffscreen {
   private static final int FPS = 20;
   private static final int QUEUE_LIMIT = 8;
   private static final int MAX_DIM = 1280;
   public static volatile boolean rendering = false;
   private static final Map<String, BotPovOffscreen.Recording> active = new ConcurrentHashMap<>();

   private BotPovOffscreen() {
   }

   public static synchronized void startRecording(String botName) {
      if (!active.containsKey(botName)) {
         try {
            class_310 mc = class_310.method_1551();
            File dir = new File(mc.field_1697, "vexbot-pov");
            dir.mkdirs();
            String safe = botName.replaceAll("[^a-zA-Z0-9_-]", "_");
            File out = new File(dir, safe + "-" + System.currentTimeMillis() + ".mp4");
            AWTSequenceEncoder enc = AWTSequenceEncoder.createSequenceEncoder(out, 20);
            active.put(botName, new BotPovOffscreen.Recording(botName, out, enc));
            System.out.println("[VexBot] POV recording → " + out.getName());
         } catch (Throwable var6) {
            System.out.println("[VexBot] POV recording failed to start (" + botName + "): " + var6);
         }
      }
   }

   public static void stopRecording(String botName) {
      BotPovOffscreen.Recording rec = active.remove(botName);
      if (rec != null) {
         rec.stop = true;
         class_310.method_1551().execute(() -> {
            class_276 t = rec.target;
            rec.target = null;
            if (t != null) {
               t.method_1238();
            }
         });
      }
   }

   public static void stopAll() {
      for (String name : Set.copyOf(active.keySet())) {
         stopRecording(name);
      }
   }

   public static Set<String> activeBots() {
      return Set.copyOf(active.keySet());
   }

   public static void onFrameEnd(class_9779 delta, boolean renderedLevel) {
      if (renderedLevel) {
         class_310 mc = class_310.method_1551();
         if (mc.field_1687 != null && mc.field_1773 != null) {
            if (!active.isEmpty()) {
               long now = System.nanoTime();
               long interval = 50000000L;

               for (BotPovOffscreen.Recording rec : active.values()) {
                  if (rec.lastCaptureNanos == 0L || now - rec.lastCaptureNanos >= interval) {
                     class_1297 bot = findPlayer(mc, rec.bot);
                     if (bot != null) {
                        rec.lastCaptureNanos = now;
                        rec.target = ensureTarget(rec.target, mc.method_1522());
                        renderInto(mc, bot, rec.target, delta);
                        captureInto(rec);
                     }
                  }
               }
            }
         }
      }
   }

   private static void renderInto(class_310 mc, class_1297 bot, class_276 target, class_9779 delta) {
      class_276 real = mc.method_1522();
      class_1297 prevCam = mc.method_1560();
      MinecraftRenderTargetAccessor acc = (MinecraftRenderTargetAccessor)mc;

      try {
         acc.vexbot$setMainRenderTarget(target);
         acc.vexbot$setCameraEntity(bot);
         mc.field_1773.method_19418().method_19321(mc.field_1687, bot, false, false, delta.method_60637(true));
         rendering = true;

         try {
            mc.field_1773.method_3188(delta);
         } finally {
            rendering = false;
         }

         drawOverlay(mc, bot);
      } catch (Throwable var16) {
         System.out.println("[VexBot] POV render failed: " + var16);
      } finally {
         acc.vexbot$setMainRenderTarget(real);
         acc.vexbot$setCameraEntity((class_1297)(prevCam != null ? prevCam : mc.field_1724));
      }
   }

   private static void drawOverlay(class_310 mc, class_1297 clientBot) {
      class_1132 server = mc.method_1576();
      if (server != null) {
         class_3222 sbot = server.method_3760().method_14602(clientBot.method_5667());
         if (sbot != null) {
            try {
               GameRendererAccessor gra = (GameRendererAccessor)mc.field_1773;
               class_11246 state = gra.vexbot$guiRenderState();
               state.method_70926();
               int sw = mc.method_22683().method_4486();
               int sh = mc.method_22683().method_4502();
               class_332 g = new class_332(mc, state, sw, sh);
               BotPovHud.drawForBot(g, mc, sbot);
               gra.vexbot$guiRenderer().method_70890(gra.vexbot$fogRenderer().method_71109(class_4596.field_60101));
            } catch (Throwable var9) {
               System.out.println("[VexBot] POV overlay failed: " + var9);
            }
         }
      }
   }

   private static void captureInto(BotPovOffscreen.Recording rec) {
      rec.captures++;

      try {
         class_318.method_1663(rec.target, ni -> {
            rec.callbacks++;

            try {
               if (rec.queue.offer(toBufferedImage(ni))) {
                  rec.queued++;
               }
            } catch (Throwable var6) {
               rec.lastErr = "img:" + var6;
            } finally {
               ni.close();
            }
         });
      } catch (Throwable var2) {
         rec.lastErr = "grab:" + var2;
      }
   }

   private static class_276 ensureTarget(class_276 t, class_276 real) {
      double scale = Math.min(1.0, 1280.0 / Math.max(real.field_1482, real.field_1481));
      int w = Math.max(2, (int)Math.round(real.field_1482 * scale) & -2);
      int h = Math.max(2, (int)Math.round(real.field_1481 * scale) & -2);
      if (t == null) {
         return new class_6367("vexbot_pov", w, h, true);
      } else {
         if (t.field_1482 != w || t.field_1481 != h) {
            t.method_1234(w, h);
         }

         return t;
      }
   }

   private static class_1297 findPlayer(class_310 mc, String name) {
      for (class_742 p : mc.field_1687.method_18456()) {
         if (p.method_5477().getString().equals(name)) {
            return p;
         }
      }

      return null;
   }

   private static BufferedImage toBufferedImage(class_1011 ni) {
      int w = ni.method_4307();
      int h = ni.method_4323();
      int[] abgr = ni.method_48463();
      int[] rgb = new int[w * h];

      for (int i = 0; i < rgb.length; i++) {
         int v = abgr[i];
         rgb[i] = (v & 0xFF) << 16 | (v >> 8 & 0xFF) << 8 | v >> 16 & 0xFF;
      }

      BufferedImage bi = new BufferedImage(w, h, 1);
      bi.setRGB(0, 0, w, h, rgb, 0, w);
      return bi;
   }

   private static final class Recording {
      final String bot;
      final File outFile;
      final AWTSequenceEncoder encoder;
      final BlockingQueue<BufferedImage> queue = new ArrayBlockingQueue<>(8);
      final Thread worker;
      volatile boolean stop = false;
      long lastCaptureNanos = 0L;
      class_276 target;
      volatile int captures = 0;
      volatile int callbacks = 0;
      volatile int queued = 0;
      volatile String lastErr = null;

      Recording(String bot, File outFile, AWTSequenceEncoder encoder) {
         this.bot = bot;
         this.outFile = outFile;
         this.encoder = encoder;
         this.worker = new Thread(this::drain, "vexbot-pov-" + bot);
         this.worker.setDaemon(true);
         this.worker.start();
      }

      private void drain() {
         int frames = 0;

         try {
            while (!this.stop || !this.queue.isEmpty()) {
               BufferedImage img = this.queue.poll(200L, TimeUnit.MILLISECONDS);
               if (img != null) {
                  this.encoder.encodeImage(img);
                  frames++;
               }
            }
         } catch (Throwable var17) {
            System.out.println("[VexBot] POV encode error (" + this.bot + "): " + var17);
         } finally {
            try {
               this.encoder.finish();
            } catch (Throwable var16) {
            }

            String diag = "captures="
               + this.captures
               + " callbacks="
               + this.callbacks
               + " queued="
               + this.queued
               + " encoded="
               + frames
               + (this.lastErr != null ? " err=" + this.lastErr : "");
            if (frames == 0) {
               try {
                  this.outFile.delete();
               } catch (Throwable var15) {
               }

               System.out.println("[VexBot] POV '" + this.bot + "' captured NO frames — discarded. diag: " + diag);
            } else {
               System.out.println("[VexBot] POV recording saved: " + this.outFile.getAbsolutePath() + "  diag: " + diag);
            }
         }
      }
   }
}
