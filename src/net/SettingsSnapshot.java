package vexbot.net;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2540;
import net.minecraft.class_2960;
import net.minecraft.class_8710;
import net.minecraft.class_9139;
import net.minecraft.class_8710.class_9154;

public record SettingsSnapshot(String scope, List<SettingsSnapshot.Category> categories, List<SettingsSnapshot.Row> rows) implements class_8710 {
   public static final class_2960 CHANNEL = class_2960.method_60654("vexbot:settings");
   public static final class_9154<SettingsSnapshot> TYPE = new class_9154(CHANNEL);
   public static final int DESC_MAX = 160;
   public static final int VALUE_MAX = 128;
   public static final class_9139<class_2540, SettingsSnapshot> CODEC = class_8710.method_56484(SettingsSnapshot::write, SettingsSnapshot::read);

   private void write(class_2540 buf) {
      buf.method_10814(this.scope);
      buf.method_10804(this.categories.size());

      for (SettingsSnapshot.Category c : this.categories) {
         buf.method_10814(c.section());
         buf.method_10814(c.name());
         buf.method_10814(c.blurb());
         buf.method_10804(c.count());
      }

      buf.method_10804(this.rows.size());

      for (SettingsSnapshot.Row r : this.rows) {
         buf.method_10814(r.category());
         buf.method_10814(r.key());
         buf.method_10814(r.name());
         buf.method_10788(r.description(), 160);
         buf.method_10814(r.kind());
         buf.method_10788(r.value(), 128);
      }
   }

   private static SettingsSnapshot read(class_2540 buf) {
      String scope = buf.method_19772();
      int n = buf.method_10816();
      List<SettingsSnapshot.Category> cats = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         cats.add(new SettingsSnapshot.Category(buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.method_10816()));
      }

      int m = buf.method_10816();
      List<SettingsSnapshot.Row> rows = new ArrayList<>(m);

      for (int i = 0; i < m; i++) {
         rows.add(
            new SettingsSnapshot.Row(
               buf.method_19772(), buf.method_19772(), buf.method_19772(), buf.method_10800(160), buf.method_19772(), buf.method_10800(128)
            )
         );
      }

      return new SettingsSnapshot(scope, cats, rows);
   }

   public class_9154<? extends class_8710> method_56479() {
      return TYPE;
   }

   public record Category(String section, String name, String blurb, int count) {
   }

   public record Row(String category, String key, String name, String description, String kind, String value) {
   }
}
