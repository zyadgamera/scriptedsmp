package vexbot.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import net.minecraft.class_1011;
import net.minecraft.class_310;
import net.minecraft.class_318;
import org.jcodec.api.awt.AWTSequenceEncoder;

public final class BotPovRecorder {
   private static final int FPS = 20;
   private static final int QUEUE_LIMIT = 8;
   private static volatile BotPovRecorder.Session session;
   private static long lastCaptureNanos = 0L;

   private BotPovRecorder() {
   }

   public static void onSpectatingBot(class_310 mc, String botName) {
      if (session == null) {
         start(mc, botName);
      }

      if (session != null) {
         captureFrame(mc);
      }
   }

   public static void onNotSpectating() {
      stop();
   }

   private static synchronized void start(class_310 mc, String botName) {
      if (session == null) {
         try {
            File dir = new File(mc.field_1697, "vexbot-pov");
            dir.mkdirs();
            String safe = botName.replaceAll("[^a-zA-Z0-9_-]", "_");
            BotPovRecorder.Session s = new BotPovRecorder.Session(new File(dir, safe + "-" + System.currentTimeMillis() + ".mp4"));
            lastCaptureNanos = 0L;
            session = s;
            s.worker.start();
            System.out.println("[VexBot] POV recording → " + s.outFile.getName());
         } catch (Throwable var5) {
            session = null;
            System.out.println("[VexBot] POV recording failed to start: " + var5);
         }
      }
   }

   private static synchronized void stop() {
      BotPovRecorder.Session s = session;
      if (s != null) {
         session = null;
         s.stopRequested = true;
      }
   }

   private static void captureFrame(class_310 mc) {
      long now = System.nanoTime();
      long interval = 50000000L;
      if (lastCaptureNanos == 0L || now - lastCaptureNanos >= interval) {
         lastCaptureNanos = now;
         BotPovRecorder.Session s = session;
         if (s != null) {
            try {
               class_318.method_1663(mc.method_1522(), ni -> {
                  try {
                     if (!s.stopRequested) {
                        BufferedImage bi = toBufferedImage(ni);
                        s.queue.offer(bi);
                     }
                  } catch (Throwable var6) {
                  } finally {
                     ni.close();
                  }
               });
            } catch (Throwable var7) {
            }
         }
      }
   }

   private static BufferedImage toBufferedImage(class_1011 ni) {
      int w = ni.method_4307();
      int h = ni.method_4323();
      int[] abgr = ni.method_48463();
      int[] rgb = new int[w * h];

      for (int i = 0; i < rgb.length; i++) {
         int v = abgr[i];
         int r = v & 0xFF;
         int g = v >> 8 & 0xFF;
         int b = v >> 16 & 0xFF;
         rgb[i] = r << 16 | g << 8 | b;
      }

      BufferedImage bi = new BufferedImage(w, h, 1);
      bi.setRGB(0, 0, w, h, rgb, 0, w);
      return bi;
   }

   private static final class Session implements Runnable {
      final AWTSequenceEncoder encoder;
      final BlockingQueue<BufferedImage> queue = new ArrayBlockingQueue<>(8);
      final File outFile;
      final Thread worker;
      volatile boolean stopRequested = false;

      Session(File outFile) throws Exception {
         this.outFile = outFile;
         this.encoder = AWTSequenceEncoder.createSequenceEncoder(outFile, 20);
         this.worker = new Thread(this, "vexbot-pov-encoder");
         this.worker.setDaemon(true);
      }

      @Override
      public void run() {
         try {
            while (!this.stopRequested || !this.queue.isEmpty()) {
               BufferedImage img = this.queue.poll(200L, TimeUnit.MILLISECONDS);
               if (img != null) {
                  this.encoder.encodeImage(img);
               }
            }
         } catch (Throwable var10) {
            System.out.println("[VexBot] POV encode error: " + var10);
         } finally {
            try {
               this.encoder.finish();
            } catch (Throwable var9) {
            }

            System.out.println("[VexBot] POV recording saved: " + this.outFile.getAbsolutePath());
         }
      }
   }
}
