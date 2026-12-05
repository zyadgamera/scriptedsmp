package vexbot.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import vexbot.net.SettingsClick;
import vexbot.net.SettingsSnapshot;

public final class SettingsUi {
   private final SettingsUi.Host host;
   private SettingsSnapshot data;
   private String category = "";
   private String query = "";
   private boolean searching;
   private int scroll;
   private final List<SettingsSnapshot.Row> shown = new ArrayList<>();

   public SettingsUi(SettingsUi.Host host, SettingsSnapshot data) {
      this.host = host;
      this.accept(data);
   }

   public void accept(SettingsSnapshot next) {
      this.data = next;
      if (this.category.isEmpty() && !next.categories().isEmpty()) {
         this.category = next.categories().get(0).name();
      }

      this.refilter();
   }

   private void refilter() {
      this.shown.clear();
      String q = this.query.toLowerCase(Locale.ROOT);

      for (SettingsSnapshot.Row r : this.data.rows()) {
         boolean hit = q.isEmpty()
            ? r.category().equals(this.category)
            : r.key().toLowerCase(Locale.ROOT).contains(q)
               || r.name().toLowerCase(Locale.ROOT).contains(q)
               || r.description().toLowerCase(Locale.ROOT).contains(q);
         if (hit) {
            this.shown.add(r);
         }
      }

      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.shown.size() - SettingsLayout.rowsVisible())));
   }

   private void round(SettingsUi.Canvas c, int x0, int y0, int x1, int y1, int argb, int r) {
      r = Math.max(0, Math.min(r, Math.min((x1 - x0) / 2, (y1 - y0) / 2)));
      c.fill(x0, y0 + r, x1, y1 - r, argb);

      for (int d = 0; d < r; d++) {
         int in = r - 1 - d;
         c.fill(x0 + in, y0 + d, x1 - in, y0 + d + 1, argb);
         c.fill(x0 + in, y1 - 1 - d, x1 - in, y1 - d, argb);
      }
   }

   private String fit(SettingsUi.Canvas c, String s, int max) {
      return c.width(s) <= max ? s : c.trim(s, max - c.width("...")) + "...";
   }

   private void textRight(SettingsUi.Canvas c, int right, int y, String s, int colour) {
      c.text(right - c.width(s), y, s, colour);
   }

   public void draw(SettingsUi.Canvas c, int mx, int my) {
      this.round(c, 0, 0, 420, 250, -14406856, 5);
      this.round(c, 1, 1, 419, 249, -15526368, 5);
      this.round(c, 1, 1, 101, 249, -15855337, 5);
      c.fill(100, 1, 101, 249, -14406856);
      c.text(14, 14, "Settings", -1446412);
      this.round(c, 10, 32, 90, 48, this.searching ? -11886849 : -14406856, 3);
      this.round(c, 11, 33, 89, 47, -16118767, 3);
      String box = this.query.isEmpty() ? "Search..." : this.query;
      c.text(16, 36, this.fit(c, box + (this.searching ? "_" : ""), 70), this.query.isEmpty() && !this.searching ? -10721672 : -1446412);

      for (SettingsUi.Side s : this.sidebar()) {
         if (s.heading != null) {
            c.text(16, s.y, s.heading, -10721672);
         } else {
            boolean on = this.query.isEmpty() && s.cat.name().equals(this.category);
            if (on) {
               this.round(c, 6, s.y - 5, 92, s.y + 11, -14932426, 3);
               c.fill(6, s.y - 3, 8, s.y + 9, -11886849);
            }

            c.text(16, s.y, this.fit(c, s.cat.name(), 58), on ? -1446412 : -7695194);
            this.textRight(c, 92, s.y, String.valueOf(s.cat.count()), -10721672);
         }
      }

      String head = this.query.isEmpty() ? this.category : "Search";
      c.text(114, 14, head, -1446412);
      String badge = this.shown.size() + " settings";
      int bx = 114 + c.width(head) + 6;
      this.round(c, bx, 12, bx + c.width(badge) + 10, 24, -13883884, 4);
      c.text(bx + 5, 14, badge, -670639);
      c.text(114, 32, this.fit(c, this.blurb(), 286), -7695194);
      this.button(c, 302, 362, "Per-team...", -7695194, mx, my);
      this.button(c, 366, 406, "Close", -670639, mx, my);
      c.fill(108, 48, 410, 49, -14406856);
      c.text(114, 56, this.query.isEmpty() ? "GENERAL" : "RESULTS", -10721672);

      for (int i = 0; i < SettingsLayout.rowsVisible(); i++) {
         int idx = this.scroll + i;
         if (idx >= this.shown.size()) {
            break;
         }

         this.row(c, this.shown.get(idx), 68 + i * 26, i, mx, my);
      }

      if (this.shown.size() > SettingsLayout.rowsVisible()) {
         c.fill(413, 68, 416, 228, -15065303);
         int span = 160;
         int bar = Math.max(12, span * SettingsLayout.rowsVisible() / this.shown.size());
         int at = (span - bar) * this.scroll / Math.max(1, this.shown.size() - SettingsLayout.rowsVisible());
         c.fill(413, 68 + at, 416, 68 + at + bar, -13353908);
      }

      c.text(114, 236, "Click a row to change it · Esc closes", -10721672);
      this.textRight(c, 406, 236, this.data.scope(), -10721672);
   }

   private void button(SettingsUi.Canvas c, int x0, int x1, String label, int colour, int mx, int my) {
      boolean hot = mx >= x0 && mx <= x1 && my >= 10 && my <= 26;
      this.round(c, x0, 10, x1, 26, hot ? -11886849 : -14406856, 3);
      this.round(c, x0 + 1, 11, x1 - 1, 25, hot ? -14932426 : -15526368, 3);
      c.text(x0 + (x1 - x0 - c.width(label)) / 2, 14, label, colour);
   }

   private void row(SettingsUi.Canvas c, SettingsSnapshot.Row r, int y, int i, int mx, int my) {
      boolean hot = my >= y && my < y + 26 && mx >= 100;
      if (hot) {
         this.round(c, 106, y, 410, y + 26 - 2, -14932426, 3);
      } else if (i % 2 == 0) {
         this.round(c, 106, y, 410, y + 26 - 2, -15197147, 3);
      }

      int pen = 114 + c.width(r.name());
      c.text(114, y + 4, r.name(), -1446412);
      int cw = c.width(r.key()) + 8;
      if (pen + 6 + cw < 344) {
         this.round(c, pen + 6, y + 4 - 1, pen + 6 + cw, y + 4 + 9, -14736079, 3);
         c.text(pen + 10, y + 4, r.key(), -8747880);
      }

      c.text(114, y + 14, this.fit(c, r.description(), 226), -10721672);
      int band = 24;
      if ("BOOL".equals(r.kind())) {
         boolean on = "on".equalsIgnoreCase(r.value());
         int x0 = 378;
         int t = y + (band - 12) / 2;
         this.round(c, x0, t, 404, t + 12, on ? -13664272 : -13025202, 5);
         int kx = on ? 394 : x0 + 2;
         this.round(c, kx, t + 2, kx + 8, t + 12 - 2, on ? -1 : -6906452, 3);
      } else {
         boolean num = "NUMBER".equals(r.kind()) || "PERCENT".equals(r.kind());
         int w = 56;
         int x0 = 404 - w;
         int t = y + (band - 14) / 2;
         this.round(c, x0, t, 404, t + 14, -14406856, 3);
         this.round(c, x0 + 1, t + 1, 403, t + 14 - 1, -15526368, 3);
         int ty = t + 3;
         c.text(x0 + 5, ty, num ? "-" : "<", -7695194);
         this.textRight(c, 399, ty, num ? "+" : ">", -7695194);
         String v = this.fit(c, r.value(), w - 24);
         c.text(x0 + (w - c.width(v)) / 2, ty, v, -670639);
      }
   }

   private String blurb() {
      for (SettingsSnapshot.Category cat : this.data.categories()) {
         if (cat.name().equals(this.category)) {
            return cat.blurb();
         }
      }

      return "";
   }

   private List<SettingsUi.Side> sidebar() {
      List<SettingsUi.Side> out = new ArrayList<>();
      List<String> sections = new ArrayList<>();

      for (SettingsSnapshot.Category c : this.data.categories()) {
         if (!sections.contains(c.section())) {
            sections.add(c.section());
         }
      }

      int[] counts = new int[sections.size()];

      for (SettingsSnapshot.Category cx : this.data.categories()) {
         counts[sections.indexOf(cx.section())]++;
      }

      for (int s = 0; s < sections.size(); s++) {
         int sy = SettingsLayout.sectionY(counts, s);
         out.add(new SettingsUi.Side(sy, sections.get(s), null));
         int i = 0;

         for (SettingsSnapshot.Category cx : this.data.categories()) {
            if (cx.section().equals(sections.get(s))) {
               out.add(new SettingsUi.Side(SettingsLayout.entryY(sy, i++), null, cx));
            }
         }
      }

      return out;
   }

   public boolean clicked(int mx, int my, int button, boolean shift) {
      this.searching = mx >= 10 && mx <= 90 && my >= 32 && my <= 48;
      if (this.searching) {
         return true;
      } else {
         if (my >= 10 && my <= 26) {
            if (mx >= 366 && mx <= 406) {
               this.host.close();
               return true;
            }

            if (mx >= 302 && mx <= 362) {
               this.host.close();
               this.host.runCommand("vexbot team");
               return true;
            }
         }

         if (mx < 100) {
            for (SettingsUi.Side s : this.sidebar()) {
               if (s.cat != null && my >= s.y - 5 && my <= s.y + 11) {
                  this.category = s.cat.name();
                  this.query = "";
                  this.scroll = 0;
                  this.refilter();
                  return true;
               }
            }

            return true;
         } else if (my >= 68 && my < 228) {
            int i = (my - 68) / 26 + this.scroll;
            if (i >= 0 && i < this.shown.size()) {
               SettingsSnapshot.Row r = this.shown.get(i);
               boolean inBox = mx >= 348;
               boolean back = !"BOOL".equals(r.kind()) && (button == 1 || inBox && mx < 376);
               this.host.send(new SettingsClick(r.key(), !back, shift));
               return true;
            } else {
               return true;
            }
         } else {
            return mx >= 0 && mx <= 420 && my >= 0 && my <= 250;
         }
      }
   }

   public void scrolled(double dy) {
      int max = Math.max(0, this.shown.size() - SettingsLayout.rowsVisible());
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)Math.signum(dy)));
   }

   public boolean typed(String s) {
      if (!this.searching) {
         return false;
      } else {
         this.query = this.query + s;
         this.scroll = 0;
         this.refilter();
         return true;
      }
   }

   public boolean key(int code) {
      if (!this.searching) {
         return false;
      } else {
         switch (code) {
            case 256:
               this.searching = false;
               this.query = "";
               this.scroll = 0;
               this.refilter();
               return true;
            case 257:
            case 335:
               this.searching = false;
               return true;
            case 259:
               if (!this.query.isEmpty()) {
                  this.query = this.query.substring(0, this.query.length() - 1);
                  this.scroll = 0;
                  this.refilter();
               }

               return true;
            default:
               return false;
         }
      }
   }

   public interface Canvas {
      void fill(int var1, int var2, int var3, int var4, int var5);

      void text(int var1, int var2, String var3, int var4);

      int width(String var1);

      String trim(String var1, int var2);
   }

   public interface Host {
      void close();

      void runCommand(String var1);

      void send(SettingsClick var1);
   }

   private record Side(int y, String heading, SettingsSnapshot.Category cat) {
   }
}
