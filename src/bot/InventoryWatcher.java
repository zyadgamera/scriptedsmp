package vexbot.bot;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_2371;
import net.minecraft.class_6862;
import net.minecraft.class_6880;
import net.minecraft.class_7923;
import net.minecraft.class_9331;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vexbot.platform.Internals;

public final class InventoryWatcher {
   private static final Logger LOGGER = LoggerFactory.getLogger("VexBot-Inventory");
   private static final boolean VERIFY = Boolean.getBoolean("vexbot.invverify");
   private static final AtomicLong VERIFY_QUERIES = new AtomicLong();
   private static final AtomicLong VERIFY_MISMATCHES = new AtomicLong();

   public static void onServerStopping(MinecraftServer server) {
      if (VERIFY) {
         LOGGER.info(verifyLine());
      }
   }

   private InventoryWatcher() {
   }

   public static void install(class_1657 player) {
      class_1661 inv = player.method_31548();
      class_2371<class_1799> cur = inv.method_67533();
      if (!(cur instanceof InventoryWatcher.Slots) && cur.size() <= 64) {
         class_1799[] copy = new class_1799[cur.size()];

         for (int i = 0; i < copy.length; i++) {
            copy[i] = (class_1799)cur.get(i);
         }

         Internals.get().replaceInventoryItems(inv, new InventoryWatcher.Slots(Arrays.asList(copy)));
      }
   }

   public static InventoryWatcher.Slots of(class_1657 player) {
      return player.method_31548().method_67533() instanceof InventoryWatcher.Slots s ? s : null;
   }

   public static int find(class_1657 player, class_1792 item) {
      class_2371<class_1799> items = player.method_31548().method_67533();
      if (!(items instanceof InventoryWatcher.Slots s)) {
         return scan(items, item);
      } else {
         int found = -1;

         for (long m = s.logged(item); m != 0L; m &= m - 1L) {
            int slot = Long.numberOfTrailingZeros(m);
            if (((class_1799)items.get(slot)).method_31574(item)) {
               found = slot;
               break;
            }
         }

         if (VERIFY) {
            verify("find " + item, player, found, scan(items, item));
         }

         return found;
      }
   }

   public static int find(class_1657 player, class_6862<class_1792> tag) {
      class_2371<class_1799> items = player.method_31548().method_67533();
      if (!(items instanceof InventoryWatcher.Slots s)) {
         return scan(items, tag);
      } else {
         int found = -1;

         for (long m = s.logged(tag); m != 0L; m &= m - 1L) {
            int slot = Long.numberOfTrailingZeros(m);
            if (((class_1799)items.get(slot)).method_31573(tag)) {
               found = slot;
               break;
            }
         }

         if (VERIFY) {
            verify("find " + tag, player, found, scan(items, tag));
         }

         return found;
      }
   }

   public static int count(class_1657 player, class_1792 item) {
      class_2371<class_1799> items = player.method_31548().method_67533();
      if (items instanceof InventoryWatcher.Slots s) {
         int total = 0;

         for (long m = s.logged(item); m != 0L; m &= m - 1L) {
            class_1799 stack = (class_1799)items.get(Long.numberOfTrailingZeros(m));
            if (stack.method_31574(item)) {
               total += stack.method_7947();
            }
         }

         if (VERIFY) {
            verify("count " + item, player, total, scanCount(items, item));
         }

         return total;
      } else {
         return scanCount(items, item);
      }
   }

   public static boolean holdsWith(class_1657 player, class_9331<?> type, class_1792 except) {
      class_2371<class_1799> items = player.method_31548().method_67533();
      if (!(items instanceof InventoryWatcher.Slots s)) {
         return scanWith(items, type, except);
      } else {
         boolean found = false;

         for (long m = s.loggedWith(type); m != 0L; m &= m - 1L) {
            class_1799 stack = (class_1799)items.get(Long.numberOfTrailingZeros(m));
            if (stack.method_57826(type) && !stack.method_31574(except)) {
               found = true;
               break;
            }
         }

         if (VERIFY) {
            verify("with " + type, player, found ? 1 : 0, scanWith(items, type, except) ? 1 : 0);
         }

         return found;
      }
   }

   private static boolean scanWith(class_2371<class_1799> items, class_9331<?> type, class_1792 except) {
      int i = 0;

      for (int n = items.size(); i < n; i++) {
         class_1799 s = (class_1799)items.get(i);
         if (s.method_57826(type) && !s.method_31574(except)) {
            return true;
         }
      }

      return false;
   }

   private static int scan(class_2371<class_1799> items, class_1792 item) {
      int i = 0;

      for (int n = items.size(); i < n; i++) {
         if (((class_1799)items.get(i)).method_31574(item)) {
            return i;
         }
      }

      return -1;
   }

   private static int scan(class_2371<class_1799> items, class_6862<class_1792> tag) {
      int i = 0;

      for (int n = items.size(); i < n; i++) {
         if (((class_1799)items.get(i)).method_31573(tag)) {
            return i;
         }
      }

      return -1;
   }

   private static int scanCount(class_2371<class_1799> items, class_1792 item) {
      int total = 0;
      int i = 0;

      for (int n = items.size(); i < n; i++) {
         class_1799 s = (class_1799)items.get(i);
         if (s.method_31574(item)) {
            total += s.method_7947();
         }
      }

      return total;
   }

   private static void verify(String what, class_1657 player, int logged, int scanned) {
      long q = VERIFY_QUERIES.incrementAndGet();
      if (logged != scanned) {
         long bad = VERIFY_MISMATCHES.incrementAndGet();
         if (bad <= 50L) {
            LOGGER.warn("[InvVerify] MISMATCH {} for {}: log says {}, full scan says {}", new Object[]{what, player.method_5820(), logged, scanned});
         }
      }

      if ((q & 131071L) == 0L) {
         LOGGER.info(verifyLine());
      }
   }

   private static String verifyLine() {
      return "[InvVerify] searches=" + VERIFY_QUERIES.get() + " mismatches=" + VERIFY_MISMATCHES.get();
   }

   public static final class Slots extends class_2371<class_1799> {
      private final class_1792[] kinds;
      private final long[] masks;
      private int kindCount;
      private final class_1792[] slotKind;
      private long pending;
      private int version;
      private class_9331<?> withType;
      private long withMask;
      private int withVersion = -1;

      Slots(List<class_1799> list) {
         super(list, class_1799.field_8037);
         int n = list.size();
         this.kinds = new class_1792[n];
         this.masks = new long[n];
         this.slotKind = new class_1792[n];

         for (int i = 0; i < n; i++) {
            this.enter(i, list.get(i));
         }
      }

      public class_1799 set(int index, class_1799 stack) {
         class_1799 prev = (class_1799)super.set(index, stack);
         this.version++;
         this.strike(index);
         this.enter(index, stack);
         return prev;
      }

      public int version() {
         return this.version;
      }

      private void strike(int slot) {
         long bit = 1L << slot;
         this.pending &= ~bit;
         class_1792 old = this.slotKind[slot];
         if (old != null) {
            this.slotKind[slot] = null;

            for (int j = 0; j < this.kindCount; j++) {
               if (this.kinds[j] == old) {
                  this.masks[j] = this.masks[j] & ~bit;
                  if (this.masks[j] == 0L) {
                     int last = --this.kindCount;
                     this.kinds[j] = this.kinds[last];
                     this.masks[j] = this.masks[last];
                     this.kinds[last] = null;
                     this.masks[last] = 0L;
                  }

                  return;
               }
            }
         }
      }

      private void enter(int slot, class_1799 stack) {
         if (stack != class_1799.field_8037) {
            long bit = 1L << slot;
            if (stack.method_7960()) {
               this.pending |= bit;
            } else {
               class_1792 kind = stack.method_7909();
               this.slotKind[slot] = kind;

               for (int j = 0; j < this.kindCount; j++) {
                  if (this.kinds[j] == kind) {
                     this.masks[j] = this.masks[j] | bit;
                     return;
                  }
               }

               this.kinds[this.kindCount] = kind;
               this.masks[this.kindCount] = bit;
               this.kindCount++;
            }
         }
      }

      private void resolvePending() {
         long p = this.pending;

         while (p != 0L) {
            int slot = Long.numberOfTrailingZeros(p);
            p &= p - 1L;
            class_1799 s = (class_1799)this.get(slot);
            if (!s.method_7960()) {
               this.pending &= ~(1L << slot);
               this.version++;
               this.enter(slot, s);
            }
         }
      }

      long logged(class_1792 item) {
         if (this.pending != 0L) {
            this.resolvePending();
         }

         for (int j = 0; j < this.kindCount; j++) {
            if (this.kinds[j] == item) {
               return this.masks[j];
            }
         }

         return 0L;
      }

      long logged(class_6862<class_1792> tag) {
         if (this.pending != 0L) {
            this.resolvePending();
         }

         long m = 0L;

         for (class_6880<class_1792> member : class_7923.field_41178.method_40286(tag)) {
            class_1792 item = (class_1792)member.comp_349();

            for (int j = 0; j < this.kindCount; j++) {
               if (this.kinds[j] == item) {
                  m |= this.masks[j];
                  break;
               }
            }
         }

         return m;
      }

      long loggedWith(class_9331<?> type) {
         if (this.pending != 0L) {
            this.resolvePending();
         }

         if (this.withType == type && this.withVersion == this.version && this.pending == 0L) {
            return this.withMask;
         } else {
            long m = 0L;
            int i = 0;

            for (int n = this.size(); i < n; i++) {
               if (((class_1799)this.get(i)).method_57826(type)) {
                  m |= 1L << i;
               }
            }

            if (this.pending == 0L) {
               this.withType = type;
               this.withMask = m;
               this.withVersion = this.version;
            }

            return m;
         }
      }
   }
}
