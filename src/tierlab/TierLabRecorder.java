package vexbot.tierlab;

import com.google.gson.JsonObject;
import java.util.Locale;
import net.minecraft.class_3222;

final class TierLabRecorder {
   private final StringBuilder sb = new StringBuilder(65536);
   private int tick = 0;
   private final int[] hits = new int[2];
   private final int[] crits = new int[2];
   private final int[] blocked = new int[2];
   private final float[] damage = new float[2];
   private final int[] chain = new int[2];
   private final int[] longest = new int[2];
   private final int[] combos = new int[2];
   private final int[] lastHit = new int[]{-100, -100};
   private float playerHpEnd;
   private float botHpEnd;

   TierLabRecorder() {
      this.sb.append("v1 t|px,py,pz,pyaw,ppitch,php,pground,psprint,psneak,pblock,pcharge|bx,by,bz,byaw,bpitch,bhp,bground,bsprint,bsneak,bblock,bcharge\n");
   }

   void sample(class_3222 player, class_3222 bot) {
      this.tick++;
      this.sb.append(this.tick).append('|');
      this.one(player);
      this.sb.append('|');
      if (bot != null) {
         this.one(bot);
      }

      this.sb.append('\n');
      this.playerHpEnd = player.method_6032() + player.method_6067();
      if (bot != null) {
         this.botHpEnd = bot.method_6032() + bot.method_6067();
      }
   }

   private void one(class_3222 p) {
      this.sb
         .append(
            String.format(
               Locale.ROOT,
               "%.2f,%.2f,%.2f,%.0f,%.0f,%.1f,%d,%d,%d,%d,%.2f",
               p.method_23317(),
               p.method_23318(),
               p.method_23321(),
               p.method_36454(),
               p.method_36455(),
               p.method_6032() + p.method_6067(),
               p.method_24828() ? 1 : 0,
               p.method_5624() ? 1 : 0,
               p.method_5715() ? 1 : 0,
               p.method_6039() ? 1 : 0,
               p.method_7261(0.0F)
            )
         );
   }

   void hit(int atTick, boolean byPlayer, float dmg, boolean crit, boolean wasBlocked) {
      int i = byPlayer ? 0 : 1;
      int o = 1 - i;
      this.hits[i]++;
      this.damage[i] = this.damage[i] + dmg;
      if (crit) {
         this.crits[i]++;
      }

      if (wasBlocked) {
         this.blocked[i]++;
      }

      this.chain[i] = atTick - this.lastHit[i] <= 20 ? this.chain[i] + 1 : 1;
      if (this.chain[i] == 3) {
         this.combos[i]++;
      }

      this.longest[i] = Math.max(this.longest[i], this.chain[i]);
      this.chain[o] = 0;
      this.lastHit[i] = atTick;
      this.sb.append(String.format(Locale.ROOT, "h,%d,%s,%.2f,%d,%d\n", atTick, byPlayer ? "p" : "b", dmg, crit ? 1 : 0, wasBlocked ? 1 : 0));
   }

   String track() {
      return this.sb.toString();
   }

   JsonObject stats(String winner) {
      JsonObject o = new JsonObject();
      o.addProperty("winner", winner);
      o.addProperty("ticks", this.tick);
      String[] who = new String[]{"player", "bot"};

      for (int i = 0; i < 2; i++) {
         JsonObject w = new JsonObject();
         w.addProperty("hits", this.hits[i]);
         w.addProperty("crits", this.crits[i]);
         w.addProperty("damage", Math.round(this.damage[i] * 10.0F) / 10.0);
         w.addProperty("blocked", this.blocked[i]);
         w.addProperty("combos", this.combos[i]);
         w.addProperty("longest_combo", this.longest[i]);
         o.add(who[i], w);
      }

      o.addProperty("player_hp_end", Math.round(this.playerHpEnd * 10.0F) / 10.0);
      o.addProperty("bot_hp_end", Math.round(this.botHpEnd * 10.0F) / 10.0);
      return o;
   }
}
