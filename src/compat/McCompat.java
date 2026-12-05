package vexbot.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.class_10710;
import net.minecraft.class_124;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1282;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_1538;
import net.minecraft.class_1542;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1701;
import net.minecraft.class_174;
import net.minecraft.class_1767;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2392;
import net.minecraft.class_2398;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_268;
import net.minecraft.class_2680;
import net.minecraft.class_3222;
import net.minecraft.class_6862;
import net.minecraft.class_9288;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;

public final class McCompat {
   public static final String MC_VERSION = "1.21.11";

   private McCompat() {
   }

   public static Set<String> tags(class_1297 entity) {
      return entity.method_5752();
   }

   public static class_1792 pane(class_1767 colour) {
      return switch (colour) {
         case field_7952 -> class_1802.field_8736;
         case field_7946 -> class_1802.field_8761;
         case field_7958 -> class_1802.field_8119;
         case field_7951 -> class_1802.field_8196;
         case field_7947 -> class_1802.field_8703;
         case field_7961 -> class_1802.field_8581;
         case field_7954 -> class_1802.field_8500;
         case field_7944 -> class_1802.field_8871;
         case field_7967 -> class_1802.field_8240;
         case field_7955 -> class_1802.field_8085;
         case field_7945 -> class_1802.field_8739;
         case field_7966 -> class_1802.field_8747;
         case field_7957 -> class_1802.field_8501;
         case field_7942 -> class_1802.field_8656;
         case field_7964 -> class_1802.field_8879;
         case field_7963 -> class_1802.field_8157;
         default -> throw new MatchException(null, null);
      };
   }

   public static class_1269 interactAt(class_1297 target, class_1657 who, class_243 hit, class_1268 hand) {
      return target.method_5664(who, hit, hand);
   }

   public static class_1269 interactOn(class_1657 who, class_1297 target, class_1268 hand, class_243 hit) {
      return who.method_7287(target, hand);
   }

   public static List<class_1799> nonEmptyItems(class_9288 box) {
      List<class_1799> out = new ArrayList<>();

      for (class_1799 stack : box.method_59715()) {
         out.add(stack);
      }

      return out;
   }

   public static void setTeamColour(class_268 team, class_124 colour) {
      team.method_1141(colour);
   }

   public static boolean teamColourIs(class_268 team, class_124 colour) {
      return team.method_1202() == colour;
   }

   public static void setTeamPrefix(class_268 team, class_2561 prefix) {
      team.method_1138(prefix);
   }

   public static class_2392 itemParticle(class_1799 stack) {
      return new class_2392(class_2398.field_11218, stack);
   }

   public static boolean isPlayerType(class_1299<?> type) {
      return type == class_1299.field_6097;
   }

   public static boolean entityTypeIs(class_1299<?> type, class_6862<class_1299<?>> tag) {
      return type.method_20210(tag);
   }

   public static class_1299<class_1538> lightningBolt() {
      return class_1299.field_6112;
   }

   public static class_1792 dye(class_1767 colour) {
      return switch (colour) {
         case field_7952 -> class_1802.field_8446;
         case field_7946 -> class_1802.field_8492;
         case field_7958 -> class_1802.field_8669;
         case field_7951 -> class_1802.field_8273;
         case field_7947 -> class_1802.field_8192;
         case field_7961 -> class_1802.field_8131;
         case field_7954 -> class_1802.field_8330;
         case field_7944 -> class_1802.field_8298;
         case field_7967 -> class_1802.field_8851;
         case field_7955 -> class_1802.field_8632;
         case field_7945 -> class_1802.field_8296;
         case field_7966 -> class_1802.field_8345;
         case field_7957 -> class_1802.field_8099;
         case field_7942 -> class_1802.field_8408;
         case field_7964 -> class_1802.field_8264;
         case field_7963 -> class_1802.field_8226;
         default -> throw new MatchException(null, null);
      };
   }

   public static class_1792 shulkerBox(class_1767 colour) {
      if (colour == null) {
         return class_1802.field_8545;
      } else {
         return switch (colour) {
            case field_7952 -> class_1802.field_8722;
            case field_7946 -> class_1802.field_8380;
            case field_7958 -> class_1802.field_8050;
            case field_7951 -> class_1802.field_8829;
            case field_7947 -> class_1802.field_8271;
            case field_7961 -> class_1802.field_8548;
            case field_7954 -> class_1802.field_8520;
            case field_7944 -> class_1802.field_8627;
            case field_7967 -> class_1802.field_8451;
            case field_7955 -> class_1802.field_8213;
            case field_7945 -> class_1802.field_8816;
            case field_7966 -> class_1802.field_8350;
            case field_7957 -> class_1802.field_8584;
            case field_7942 -> class_1802.field_8461;
            case field_7964 -> class_1802.field_8676;
            case field_7963 -> class_1802.field_8268;
            default -> throw new MatchException(null, null);
         };
      }
   }

   public static void sendMessage(class_3222 to, class_2561 text, boolean actionBar) {
      to.method_7353(text, actionBar);
   }

   public static void triggerEntityHurtPlayer(class_3222 victim, class_1282 source, float original, float dealt, boolean blocked) {
      class_174.field_1209.method_22467(victim, source, original, dealt, blocked);
   }

   public static void triggerPlayerHurtEntity(class_3222 attacker, class_1297 victim, class_1282 source, float original, float dealt, boolean blocked) {
      class_174.field_1199.method_9097(attacker, victim, source, original, dealt, blocked);
   }

   public static String instrumentId(class_1799 stack) {
      if (stack != null && !stack.method_7960()) {
         class_10710 c = (class_10710)stack.method_58694(class_9334.field_49612);
         return c == null ? null : c.comp_3598().method_67385().map(k -> k.method_29177().method_12832()).orElse(null);
      } else {
         return null;
      }
   }

   public static void stopAdvancementTriggers(class_3222 p) {
      p.method_14236().method_12881();
   }

   public static void resumeAdvancementTriggers(class_3222 p, MinecraftServer server) {
      p.method_14236().method_12886(server.method_3851());
   }

   public static void swing(class_1309 e, class_1268 hand) {
      e.method_6104(hand);
   }

   public static boolean justSwung(class_1309 e) {
      return e.field_6252 && e.field_6279 <= 0;
   }

   public static int invulnerableTime(class_1297 e) {
      return e.field_6008;
   }

   public static void setInvulnerableTime(class_1297 e, int ticks) {
      e.field_6008 = ticks;
   }

   public static class_1542 drop(class_1657 p, class_1799 s, boolean around) {
      return p.method_7328(s, around);
   }

   public static class_1542 drop(class_1657 p, class_1799 s, boolean around, boolean withThrower) {
      return p.method_7329(s, around, withThrower);
   }

   public static void placeBack(class_1661 inv, class_1799 s) {
      inv.method_7398(s);
   }

   public static boolean blocksMotion(class_2680 s) {
      return s.method_51366();
   }

   public static void markVelocityDirty(class_1297 e) {
      e.field_6037 = true;
   }

   public static void setInvulnerable(class_1297 e, boolean on) {
      e.method_5684(on);
   }

   public static class_1701 newTntMinecart(class_1937 level) {
      return new class_1701(class_1299.field_6053, level);
   }
}
