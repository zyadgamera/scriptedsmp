package vexbot.panel;

import java.util.Arrays;
import net.minecraft.class_3620;
import net.minecraft.class_3620.class_6594;

final class PanelCanvas {
   static final int TILE = 128;
   static final byte BG = class_3620.field_15984.method_38481(class_6594.field_34762);
   static final byte BG2 = class_3620.field_15984.method_38481(class_6594.field_34759);
   static final byte BTN = class_3620.field_15984.method_38481(class_6594.field_34760);
   static final byte BTN_HOT = class_3620.field_15980.method_38481(class_6594.field_34761);
   static final byte HEADER = class_3620.field_16009.method_38481(class_6594.field_34761);
   static final byte TEXT = class_3620.field_16025.method_38481(class_6594.field_34761);
   static final byte DIM = class_3620.field_15993.method_38481(class_6594.field_34761);
   static final byte GOLD = class_3620.field_15994.method_38481(class_6594.field_34761);
   static final byte GOLD_DK = class_3620.field_15994.method_38481(class_6594.field_34759);
   static final byte GREEN = class_3620.field_16001.method_38481(class_6594.field_34761);
   static final byte RED = class_3620.field_16002.method_38481(class_6594.field_34760);
   static final byte RED_DK = class_3620.field_16020.method_38481(class_6594.field_34760);
   static final byte CYAN = class_3620.field_15983.method_38481(class_6594.field_34761);
   static final byte WHITE = class_3620.field_16022.method_38481(class_6594.field_34761);
   static final byte DARK = class_3620.field_16009.method_38481(class_6594.field_34762);
   final int cols;
   final int rows;
   final int scale;
   final int pw;
   final int ph;
   final int w;
   final int h;
   final byte[] px;
   private static final String[] POINTER = new String[]{
      "#.......", "##......", "#o#.....", "#oo#....", "#ooo#...", "#oooo#..", "#ooooo#.", "#oooooo#", "#ooo####", "#o#o#...", "##.#o#..", "....##.."
   };

   PanelCanvas(int cols, int rows) {
      this.cols = cols;
      this.rows = rows;
      this.pw = cols * 128;
      this.ph = rows * 128;
      this.scale = Math.max(1, (int)Math.round(Math.min(this.pw, this.ph) / 192.0));
      this.w = this.pw / this.scale;
      this.h = this.ph / this.scale;
      this.px = new byte[this.pw * this.ph];
   }

   void clear(byte c) {
      Arrays.fill(this.px, c);
   }

   void fill(int x, int y, int fw, int fh, byte c) {
      int x0 = Math.max(0, x * this.scale);
      int y0 = Math.max(0, y * this.scale);
      int x1 = Math.min(this.pw, (x + fw) * this.scale);
      int y1 = Math.min(this.ph, (y + fh) * this.scale);

      for (int yy = y0; yy < y1; yy++) {
         int row = yy * this.pw;

         for (int xx = x0; xx < x1; xx++) {
            this.px[row + xx] = c;
         }
      }
   }

   void outline(int x, int y, int fw, int fh, byte c) {
      this.fill(x, y, fw, 1, c);
      this.fill(x, y + fh - 1, fw, 1, c);
      this.fill(x, y, 1, fh, c);
      this.fill(x + fw - 1, y, 1, fh, c);
   }

   int text(int x, int y, String s, byte c) {
      for (int i = 0; i < s.length(); i++) {
         boolean[] g = PanelFont.glyph(s.charAt(i));

         for (int gy = 0; gy < 7; gy++) {
            for (int gx = 0; gx < 5; gx++) {
               if (g[gy * 5 + gx]) {
                  this.fill(x + gx, y + gy, 1, 1, c);
               }
            }
         }

         x += 6;
      }

      return x;
   }

   void textRight(int right, int y, String s, byte c) {
      this.text(right - PanelFont.width(s), y, s, c);
   }

   void textCenter(int x, int y, int fw, String s, byte c) {
      s = fit(s, fw - 2);
      this.text(x + (fw - PanelFont.width(s)) / 2, y, s, c);
   }

   static String fit(String s, int maxW) {
      int n = Math.max(0, (maxW + 1) / 6);
      if (s.length() <= n) {
         return s;
      } else {
         return n <= 1 ? s.substring(0, Math.max(0, n)) : s.substring(0, n - 1) + ".";
      }
   }

   void bar(int x, int y, int bw, int bh, double frac) {
      frac = Math.max(0.0, Math.min(1.0, frac));
      this.fill(x, y, bw, bh, DARK);
      byte c = frac > 0.5 ? GREEN : (frac > 0.25 ? GOLD : RED);
      this.fill(x, y, (int)Math.round(bw * frac), bh, c);
   }

   void pointer(int x, int y) {
      for (int py = 0; py < POINTER.length; py++) {
         for (int pxx = 0; pxx < POINTER[py].length(); pxx++) {
            char ch = POINTER[py].charAt(pxx);
            if (ch == '#') {
               this.fill(x + pxx, y + py, 1, 1, DARK);
            } else if (ch == 'o') {
               this.fill(x + pxx, y + py, 1, 1, WHITE);
            }
         }
      }
   }

   byte[] tile(int col, int row) {
      byte[] out = new byte[16384];

      for (int y = 0; y < 128; y++) {
         System.arraycopy(this.px, (row * 128 + y) * this.pw + col * 128, out, y * 128, 128);
      }

      return out;
   }
}
