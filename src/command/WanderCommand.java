package vexbot.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2172;
import net.minecraft.class_2277;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.i18n.VexText;
import vexbot.team.TeamManager;
import vexbot.wander.WanderAreas;

public final class WanderCommand {
   private WanderCommand() {
   }

   private static boolean op(class_2168 s) {
      return class_2170.method_71774(class_2170.field_31839).method_75032(s);
   }

   public static LiteralArgumentBuilder<class_2168> node() {
      return (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)class_2170.method_9247("wander").requires(WanderCommand::op))
         .then(
            ((RequiredArgumentBuilder)((RequiredArgumentBuilder)class_2170.method_9244("botName", BotTargetArgument.target())
                     .suggests(BotTargetArgument.SUGGEST)
                     .then(class_2170.method_9247("stop").executes(ctx -> forBots(ctx, null, -1, WanderCommand.Mode.STOP))))
                  .then(class_2170.method_9247("show").executes(ctx -> forBots(ctx, null, -1, WanderCommand.Mode.SHOW))))
               .then(
                  ((RequiredArgumentBuilder)class_2170.method_9244("radius", IntegerArgumentType.integer(3, 64))
                        .executes(ctx -> forBots(ctx, null, IntegerArgumentType.getInteger(ctx, "radius"), WanderCommand.Mode.SET)))
                     .then(
                        class_2170.method_9244("pos", class_2277.method_9737())
                           .executes(
                              ctx -> forBots(ctx, class_2277.method_9736(ctx, "pos"), IntegerArgumentType.getInteger(ctx, "radius"), WanderCommand.Mode.SET)
                           )
                     )
               )
         );
   }

   public static LiteralArgumentBuilder<class_2168> teamNode(String name) {
      return (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)class_2170.method_9247(name).requires(WanderCommand::op))
         .then(
            ((RequiredArgumentBuilder)((RequiredArgumentBuilder)class_2170.method_9244("teamName", StringArgumentType.word())
                     .suggests((ctx, b) -> class_2172.method_9265(TeamManager.teamNames(), b))
                     .then(class_2170.method_9247("stop").executes(ctx -> forTeam(ctx, null, -1, WanderCommand.Mode.STOP))))
                  .then(class_2170.method_9247("show").executes(ctx -> forTeam(ctx, null, -1, WanderCommand.Mode.SHOW))))
               .then(
                  ((RequiredArgumentBuilder)class_2170.method_9244("radius", IntegerArgumentType.integer(3, 64))
                        .executes(ctx -> forTeam(ctx, null, IntegerArgumentType.getInteger(ctx, "radius"), WanderCommand.Mode.SET)))
                     .then(
                        class_2170.method_9244("pos", class_2277.method_9737())
                           .executes(
                              ctx -> forTeam(ctx, class_2277.method_9736(ctx, "pos"), IntegerArgumentType.getInteger(ctx, "radius"), WanderCommand.Mode.SET)
                           )
                     )
               )
         );
   }

   private static int forBots(CommandContext<class_2168> ctx, class_243 pos, int radius, WanderCommand.Mode mode) {
      List<String> names = new ArrayList<>();
      int n = BotTargetArgument.runForEach(ctx, "botName", names::add);
      return n == 0 ? 0 : apply((class_2168)ctx.getSource(), names, pos, radius, mode, null);
   }

   private static int forTeam(CommandContext<class_2168> ctx, class_243 pos, int radius, WanderCommand.Mode mode) {
      String teamName = StringArgumentType.getString(ctx, "teamName");
      TeamManager.BotTeam team = TeamManager.get(teamName);
      if (team == null) {
         ((class_2168)ctx.getSource()).method_9213(VexText.literal("[VexBot] No team named '§e" + teamName + "§r'."));
         return 0;
      } else {
         List<String> names = new ArrayList<>(team.getBotNames());
         if (names.isEmpty()) {
            ((class_2168)ctx.getSource()).method_9213(VexText.literal("[VexBot] Team §e" + team.getName() + "§r has no bots."));
            return 0;
         } else {
            return apply((class_2168)ctx.getSource(), names, pos, radius, mode, team.getName());
         }
      }
   }

   private static int apply(class_2168 src, List<String> names, class_243 pos, int radius, WanderCommand.Mode mode, String team) {
      MinecraftServer server = src.method_9211();
      String who = team != null ? "Team §e" + team + "§r" : (names.size() == 1 ? "§e" + names.get(0) + "§r" : "§e" + names.size() + "§r bot(s)");
      switch (mode) {
         case STOP:
            int stopped = 0;

            for (String namex : names) {
               if (WanderAreas.clear(server, namex)) {
                  stopped++;
               }
            }

            int s = stopped;
            src.method_9226(() -> VexText.literal("[VexBot] " + who + " stopped wandering (" + s + " had an area)."), false);
            return Math.max(1, stopped);
         case SHOW:
            Set<String> shown = new HashSet<>();

            for (String name : names) {
               WanderAreas.Area a = WanderAreas.get(name);
               if (a != null) {
                  String k = a.dimension() + a.centreBlock() + a.radius();
                  if (shown.add(k)) {
                     class_3218 level = levelOf(src, a.dimension());
                     if (level != null) {
                        WanderAreas.preview(level, a.centre(), a.radius());
                     }
                  }
               }
            }

            if (shown.isEmpty()) {
               src.method_9213(VexText.literal("[VexBot] " + who + " has no wander area. Set one with §e/vexbot wander <bot> <radius>§r."));
               return 0;
            }

            return shown.size();
         default:
            class_243 shared = pos != null ? pos : (src.method_9228() instanceof class_3222 sp ? sp.method_73189() : null);
            Set<String> drawn = new HashSet<>();
            int set = 0;

            for (String namexx : names) {
               class_3222 bot = server.method_3760().method_14566(namexx);
               class_243 centre = shared != null ? shared : (bot != null ? bot.method_73189() : null);
               if (centre != null) {
                  class_3218 level = shared != null ? src.method_9225() : bot.method_51469();
                  if (level instanceof class_3218) {
                     String dim = level.method_27983().method_29177().toString();
                     WanderAreas.set(server, namexx, new WanderAreas.Area(dim, centre.field_1352, centre.field_1351, centre.field_1350, radius));
                     if (drawn.add(dim + class_2338.method_49638(centre))) {
                        WanderAreas.preview(level, centre, radius);
                     }

                     set++;
                  }
               }
            }

            if (set == 0) {
               src.method_9213(VexText.literal("[VexBot] None of those bots are online to give an area to."));
               return 0;
            } else {
               int s = set;
               src.method_9226(
                  () -> VexText.literal(
                     "[VexBot] "
                        + who
                        + " will wander within §e"
                        + radius
                        + "§r blocks ("
                        + s
                        + " bot(s)). The green ring shows the area; §e/vexbot wander <bot> stop§r ends it."
                  ),
                  false
               );
               return set;
            }
      }
   }

   private static class_3218 levelOf(class_2168 src, String dim) {
      for (class_3218 l : src.method_9211().method_3738()) {
         if (l.method_27983().method_29177().toString().equals(dim)) {
            return l;
         }
      }

      return null;
   }

   private static enum Mode {
      SET,
      STOP,
      SHOW;
   }
}
