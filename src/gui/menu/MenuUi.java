package vexbot.gui.menu;

import net.minecraft.class_2561;
import net.minecraft.class_2583;
import net.minecraft.class_2960;
import net.minecraft.class_5250;
import net.minecraft.class_5251;
import net.minecraft.class_11719.class_11721;

public final class MenuUi {
   public static final int TITLE_X = 8;
   public static final int OX = -72;
   public static final int OY = -9;
   public static final int W = 320;
   public static final int H = 240;
   static final String NAMESPACE = "vexbot_ui";
   static final char PANEL = '\ue200';
   public static final char PILL_ON = '\ue300';
   public static final char PILL_OFF = '\ue301';
   public static final char CTRL_BOX = '\ue302';
   public static final char SIDE_SEL = '\ue303';
   public static final char BADGE = '\ue304';
   private static final char[] CHIP = new char[]{'\ue310', '\ue311', '\ue312', '\ue313', '\ue314', '\ue315'};
   private static final int[] CHIP_W = new int[]{24, 40, 56, 72, 88, 104};
   public static final int PANEL_ADVANCE = 321;
   public static final int PILL_ADVANCE = 27;
   public static final int BOX_ADVANCE = 53;
   public static final int SEL_ADVANCE = 73;
   public static final int BADGE_ADVANCE = 21;
   private static final int[] STEPS = new int[]{256, 128, 64, 32, 16, 8, 4, 2, 1};
   private static final char[] NEG = new char[]{'\ue090', '\ue080', '\ue040', '\ue020', '\ue010', '\ue008', '\ue004', '\ue002', '\ue001'};
   private static final char[] POS = new char[]{'\ue190', '\ue180', '\ue140', '\ue120', '\ue110', '\ue108', '\ue104', '\ue102', '\ue101'};
   private static final class_2583 SHIFT = font("shift");
   private static final class_2583 UI = font("ui");
   private final class_5250 out = class_2561.method_43473();
   private int pen = 8;

   private static class_2583 font(String name) {
      return class_2583.field_24360.method_27704(new class_11721(class_2960.method_60655("vexbot_ui", name)));
   }

   public static int width(String s) {
      int w = 0;

      for (int i = 0; i < s.length(); i++) {
         w += advance(s.charAt(i));
      }

      return w;
   }

   private static int advance(char c) {
      return c >= 32 && c <= 126 ? "42466662444626266666666666225656766666666466666666666666666464663666665662653666666646666664247".charAt(c - 32) - 48 : 6;
   }

   public static String fit(String s, int max) {
      StringBuilder clean = new StringBuilder(s.length());

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         clean.append(c >= ' ' && c <= '~' ? c : '?');
      }

      String t = clean.toString();
      if (width(t) <= max) {
         return t;
      } else {
         int dot = advance('.');
         int w = 0;
         int i = 0;

         while (i < t.length() && w + advance(t.charAt(i)) + dot <= max) {
            w += advance(t.charAt(i++));
         }

         return t.substring(0, i) + ".";
      }
   }

   private void moveTo(int windowX) {
      int d = windowX - this.pen;
      if (d != 0) {
         char[] set = d < 0 ? NEG : POS;
         int left = Math.abs(d);
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < STEPS.length; i++) {
            while (left >= STEPS[i]) {
               sb.append(set[i]);
               left -= STEPS[i];
            }
         }

         this.out.method_10852(class_2561.method_43470(sb.toString()).method_10862(SHIFT));
         this.pen = windowX;
      }
   }

   public MenuUi panel() {
      this.moveTo(-72);
      this.out.method_10852(class_2561.method_43470(String.valueOf('\ue200')).method_10862(UI));
      this.pen += 321;
      return this;
   }

   public MenuUi text(int x, int y, String s, int rgb) {
      if (s != null && !s.isEmpty()) {
         this.moveTo(x + -72);
         this.out.method_10852(class_2561.method_43470(s).method_10862(font("y" + y).method_27703(class_5251.method_27717(rgb))));
         this.pen = this.pen + width(s);
         return this;
      } else {
         return this;
      }
   }

   public MenuUi textRight(int right, int y, String s, int rgb) {
      return s != null && !s.isEmpty() ? this.text(right - width(s), y, s, rgb) : this;
   }

   public MenuUi art(int x, int y, char glyph, int advance) {
      this.moveTo(x + -72);
      this.out.method_10852(class_2561.method_43470(String.valueOf(glyph)).method_10862(font("y" + y)));
      this.pen += advance;
      return this;
   }

   public MenuUi pill(int x, int y, boolean on) {
      return this.art(x, y, (char)(on ? '\ue300' : '\ue301'), 27);
   }

   public static int chipWidthFor(String text) {
      int w = width(text) + 8;

      for (int cw : CHIP_W) {
         if (cw >= w) {
            return cw;
         }
      }

      return -1;
   }

   public MenuUi chip(int x, int y, String label, int rgb) {
      int want = chipWidthFor(label);
      if (want < 0) {
         return this;
      } else {
         int idx = 0;

         while (idx < CHIP_W.length - 1 && CHIP_W[idx] < want) {
            idx++;
         }

         this.art(x, y, CHIP[idx], CHIP_W[idx] + 1);
         return this.text(x + 4, y, label, rgb);
      }
   }

   public class_2561 build() {
      return this.out;
   }
}
