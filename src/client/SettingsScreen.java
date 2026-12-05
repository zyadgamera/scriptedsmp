package vexbot.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.class_11905;
import net.minecraft.class_11908;
import net.minecraft.class_11909;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_437;
import vexbot.net.SettingsClick;
import vexbot.net.SettingsSnapshot;

public class SettingsScreen extends class_437 implements SettingsUi.Host, SettingsUi.Canvas {
   private static SettingsScreen current;
   private final SettingsUi ui;
   private class_332 g;
   private float scale = 1.0F;
   private int left;
   private int top;

   private SettingsScreen(SettingsSnapshot data) {
      super(class_2561.method_43470("Settings"));
      this.ui = new SettingsUi(this, data);
   }

   public static boolean available() {
      return true;
   }

   public static void open(SettingsSnapshot data) {
      try {
         if (current != null) {
            current.ui.accept(data);
            return;
         }

         class_310.method_1551().method_1507(new SettingsScreen(data));
      } catch (Throwable var2) {
         vexbot.VexBot.LOGGER.warn("[VexBot] could not open the settings screen", var2);
         current = null;
      }
   }

   protected void method_25426() {
      current = this;

      try {
         this.layout();
      } catch (Throwable var2) {
         vexbot.VexBot.LOGGER.warn("[VexBot] settings screen failed to lay out", var2);
         this.bail();
      }
   }

   private void layout() {
      this.scale = Math.min(1.0F, Math.min((this.field_22789 - 10.0F) / 420.0F, (this.field_22790 - 10.0F) / 250.0F));
      this.left = Math.round((this.field_22789 - 420.0F * this.scale) / 2.0F);
      this.top = Math.round((this.field_22790 - 250.0F * this.scale) / 2.0F);
   }

   public void method_25432() {
      if (current == this) {
         current = null;
      }
   }

   @Override
   public void close() {
      this.method_25419();
   }

   @Override
   public void runCommand(String command) {
      if (this.field_22787 != null && this.field_22787.field_1724 != null) {
         this.field_22787.field_1724.field_3944.method_45730(command);
      }
   }

   @Override
   public void send(SettingsClick click) {
      try {
         ClientPlayNetworking.send(click);
      } catch (Throwable var3) {
         vexbot.VexBot.LOGGER.warn("[VexBot] could not send a settings click", var3);
      }
   }

   @Override
   public void fill(int x0, int y0, int x1, int y1, int argb) {
      this.g.method_25294(x0, y0, x1, y1, argb);
   }

   @Override
   public void text(int x, int y, String s, int argb) {
      this.g.method_51433(this.field_22793, s, x, y, argb, true);
   }

   @Override
   public int width(String s) {
      return this.field_22793.method_1727(s);
   }

   @Override
   public String trim(String s, int max) {
      return this.field_22793.method_27523(s, max);
   }

   public void method_25394(class_332 graphics, int mouseX, int mouseY, float partial) {
      boolean pushed = false;

      try {
         this.method_25420(graphics, mouseX, mouseY, partial);
         this.g = graphics;
         graphics.method_51448().pushMatrix();
         pushed = true;
         graphics.method_51448().translate(this.left, this.top);
         graphics.method_51448().scale(this.scale, this.scale);
         this.ui.draw(this, this.localX(mouseX), this.localY(mouseY));
      } catch (Throwable var7) {
         vexbot.VexBot.LOGGER.warn("[VexBot] settings screen failed to draw", var7);
         if (pushed) {
            graphics.method_51448().popMatrix();
         }

         this.g = null;
         this.bail();
         return;
      }

      graphics.method_51448().popMatrix();
      this.g = null;
   }

   private void bail() {
      try {
         this.method_25419();
      } catch (Throwable var2) {
      }
   }

   private int localX(double x) {
      return (int)Math.round((x - this.left) / this.scale);
   }

   private int localY(double y) {
      return (int)Math.round((y - this.top) / this.scale);
   }

   public boolean method_25402(class_11909 event, boolean doubled) {
      try {
         boolean shift = (event.comp_4797() & 1) != 0;
         if (this.ui.clicked(this.localX(event.comp_4798()), this.localY(event.comp_4799()), event.method_74245(), shift)) {
            return true;
         }
      } catch (Throwable var4) {
         vexbot.VexBot.LOGGER.warn("[VexBot] settings screen failed on a click", var4);
         this.bail();
         return true;
      }

      return super.method_25402(event, doubled);
   }

   public boolean method_25401(double mouseX, double mouseY, double dx, double dy) {
      try {
         this.ui.scrolled(dy);
      } catch (Throwable var10) {
         this.bail();
      }

      return true;
   }

   public boolean method_25400(class_11905 event) {
      try {
         if (this.ui.typed(event.method_74226())) {
            return true;
         }
      } catch (Throwable var3) {
         vexbot.VexBot.LOGGER.warn("[VexBot] settings screen failed on a keystroke", var3);
         this.bail();
         return true;
      }

      return super.method_25400(event);
   }

   public boolean method_25404(class_11908 event) {
      try {
         if (this.ui.key(event.comp_4795())) {
            return true;
         }
      } catch (Throwable var3) {
         vexbot.VexBot.LOGGER.warn("[VexBot] settings screen failed on a key", var3);
         this.bail();
         return true;
      }

      return super.method_25404(event);
   }

   public boolean method_25421() {
      return false;
   }
}
