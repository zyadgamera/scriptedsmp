package vexbot.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2277;
import net.minecraft.class_2350;
import net.minecraft.class_243;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.fakeplayer.bot.BotPlayerActionPack;
import vexbot.i18n.VexText;
import vexbot.platform.Internals;

public final class ControlCli {
   private static final Set<String> MANUAL = ConcurrentHashMap.newKeySet();

   private ControlCli() {
   }

   public static boolean isManual(String botName) {
      return !MANUAL.isEmpty() && MANUAL.contains(botName.toLowerCase(Locale.ROOT));
   }

   public static void forget(String botName) {
      MANUAL.remove(botName.toLowerCase(Locale.ROOT));
   }

   public static LiteralArgumentBuilder<class_2168> control() {
      RequiredArgumentBuilder<class_2168, BotTargetArgument.Target> bot = class_2170.method_9244("bot", BotTargetArgument.target())
         .suggests(BotTargetArgument.SUGGEST);
      bot.then(moveDirs(class_2170.method_9247("move")));
      LiteralArgumentBuilder<class_2168> look = (LiteralArgumentBuilder<class_2168>)((LiteralArgumentBuilder)class_2170.method_9247("look")
            .then(class_2170.method_9247("at").then(class_2170.method_9244("pos", class_2277.method_9737()).executes(ctx -> {
               class_243 p = class_2277.method_9736(ctx, "pos");
               return each(ctx, "looks at a point", ap -> ap.lookAt(p));
            }))))
         .then(
            class_2170.method_9244("yaw", FloatArgumentType.floatArg(-180.0F, 360.0F))
               .then(class_2170.method_9244("pitch", FloatArgumentType.floatArg(-90.0F, 90.0F)).executes(ctx -> {
                  float y = FloatArgumentType.getFloat(ctx, "yaw");
                  float p = FloatArgumentType.getFloat(ctx, "pitch");
                  return each(ctx, "looks " + y + " " + p, ap -> ap.look(y, p));
               }))
         );

      for (class_2350 d : class_2350.values()) {
         String n = d.method_15434();
         look.then(class_2170.method_9247(n).executes(ctx -> each(ctx, "looks " + n, ap -> ap.look(d))));
      }

      bot.then(look);
      bot.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247("turn")
                  .then(class_2170.method_9247("left").executes(ctx -> each(ctx, "turns left", ap -> ap.turn(-90.0F, 0.0F)))))
               .then(class_2170.method_9247("right").executes(ctx -> each(ctx, "turns right", ap -> ap.turn(90.0F, 0.0F)))))
            .then(class_2170.method_9247("back").executes(ctx -> each(ctx, "turns around", ap -> ap.turn(180.0F, 0.0F))))
      );
      action(bot, "jump", BotPlayerActionPack.ActionType.JUMP);
      action(bot, "use", BotPlayerActionPack.ActionType.USE);
      action(bot, "attack", BotPlayerActionPack.ActionType.ATTACK);
      action(bot, "drop", BotPlayerActionPack.ActionType.DROP_ITEM);
      action(bot, "dropstack", BotPlayerActionPack.ActionType.DROP_STACK);
      action(bot, "swaphands", BotPlayerActionPack.ActionType.SWAP_HANDS);
      action(bot, "swing", BotPlayerActionPack.ActionType.SWING);
      bot.then(class_2170.method_9247("hotbar").then(class_2170.method_9244("slot", IntegerArgumentType.integer(1, 9)).executes(ctx -> {
         int s = IntegerArgumentType.getInteger(ctx, "slot");
         return each(ctx, "holds hotbar slot " + s, ap -> ap.setSlot(s));
      })));
      bot.then(class_2170.method_9247("sneak").executes(ctx -> each(ctx, "sneaks", ap -> ap.setSneaking(true))));
      bot.then(class_2170.method_9247("unsneak").executes(ctx -> each(ctx, "stops sneaking", ap -> ap.setSneaking(false))));
      bot.then(class_2170.method_9247("sprint").executes(ctx -> each(ctx, "sprints", ap -> ap.setSprinting(true))));
      bot.then(class_2170.method_9247("unsprint").executes(ctx -> each(ctx, "stops sprinting", ap -> ap.setSprinting(false))));
      bot.then(class_2170.method_9247("stop").executes(ctx -> each(ctx, "stops everything", BotPlayerActionPack::stopAll)));
      bot.then(class_2170.method_9247("release").executes(ControlCli::release));
      return (LiteralArgumentBuilder<class_2168>)class_2170.method_9247("control").then(bot);
   }

   public static LiteralArgumentBuilder<class_2168> move() {
      return (LiteralArgumentBuilder<class_2168>)class_2170.method_9247("move")
         .then(moveDirs(class_2170.method_9244("bot", BotTargetArgument.target()).suggests(BotTargetArgument.SUGGEST)));
   }

   private static <T extends ArgumentBuilder<class_2168, T>> T moveDirs(T node) {
      return (T)node.then(class_2170.method_9247("forward").executes(ctx -> each(ctx, "moves forward", ap -> ap.setForward(1.0F))))
         .then(class_2170.method_9247("backward").executes(ctx -> each(ctx, "moves backward", ap -> ap.setForward(-1.0F))))
         .then(class_2170.method_9247("left").executes(ctx -> each(ctx, "moves left", ap -> ap.setStrafing(1.0F))))
         .then(class_2170.method_9247("right").executes(ctx -> each(ctx, "moves right", ap -> ap.setStrafing(-1.0F))))
         .then(class_2170.method_9247("stop").executes(ctx -> each(ctx, "stops moving", BotPlayerActionPack::stopMovement)));
   }

   private static void action(ArgumentBuilder<class_2168, ?> bot, String name, BotPlayerActionPack.ActionType type) {
      bot.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)class_2170.method_9247(name)
                        .executes(ctx -> each(ctx, name + " (once)", ap -> ap.start(type, BotPlayerActionPack.Action.once()))))
                     .then(class_2170.method_9247("once").executes(ctx -> each(ctx, name + " (once)", ap -> ap.start(type, BotPlayerActionPack.Action.once())))))
                  .then(
                     class_2170.method_9247("continuous")
                        .executes(ctx -> each(ctx, name + " (held)", ap -> ap.start(type, BotPlayerActionPack.Action.continuous())))
                  ))
               .then(class_2170.method_9247("interval").then(class_2170.method_9244("ticks", IntegerArgumentType.integer(1, 72000)).executes(ctx -> {
                  int t = IntegerArgumentType.getInteger(ctx, "ticks");
                  return each(ctx, name + " every " + t + " ticks", ap -> ap.start(type, BotPlayerActionPack.Action.interval(t)));
               }))))
            .then(class_2170.method_9247("stop").executes(ctx -> each(ctx, "stops " + name, ap -> ap.stop(type))))
      );
   }

   private static int each(CommandContext<class_2168> ctx, String what, Consumer<BotPlayerActionPack> act) {
      class_2168 src = (class_2168)ctx.getSource();
      MinecraftServer server = src.method_9211();
      return BotTargetArgument.runForEach(
         ctx,
         "bot",
         name -> {
            class_3222 p = BotManager.resolveTrackedBotPlayer(server, name);
            if (p == null) {
               src.method_9213(VexText.literal("[VexBot] No bot named '§e" + name + "§r'."));
            } else {
               BotPlayerActionPack ap = Internals.get().actionPack(p);
               if (ap != null) {
                  if (MANUAL.add(p.method_5820().toLowerCase(Locale.ROOT))) {
                     ap.stopAll();
                     src.method_9226(
                        () -> VexText.literal(
                           "[VexBot] "
                              + p.method_5820()
                              + " is under manual control (§e/vexbot control "
                              + p.method_5820()
                              + " release§r gives it back to its AI)."
                        ),
                        false
                     );
                  }

                  act.accept(ap);
                  p.method_5847(p.method_36454());
                  src.method_9226(() -> VexText.literal("[VexBot] " + p.method_5820() + " " + what + "."), false);
               }
            }
         }
      );
   }

   private static int release(CommandContext<class_2168> ctx) {
      class_2168 src = (class_2168)ctx.getSource();
      MinecraftServer server = src.method_9211();
      return BotTargetArgument.runForEach(ctx, "bot", name -> {
         class_3222 p = BotManager.resolveTrackedBotPlayer(server, name);
         String n = p != null ? p.method_5820() : name;
         boolean was = MANUAL.remove(n.toLowerCase(Locale.ROOT));
         if (p != null) {
            BotPlayerActionPack ap = Internals.get().actionPack(p);
            if (ap != null) {
               ap.stopAll();
            }
         }

         src.method_9226(() -> VexText.literal(was ? "[VexBot] " + n + " is back on its AI." : "[VexBot] " + n + " was not under manual control."), false);
      });
   }
}
