package vexbot.command;

import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.class_2168;
import net.minecraft.class_2172;
import net.minecraft.class_2300;
import net.minecraft.class_2303;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import vexbot.bot.BotManager;
import vexbot.compat.McCompat;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.i18n.VexText;
import vexbot.nick.NickManager;

public final class BotTargetArgument implements ArgumentType<BotTargetArgument.Target> {
   public static Supplier<ArgumentType<BotTargetArgument.Target>> FACTORY = BotTargetArgument::new;
   public static final SuggestionProvider<class_2168> SUGGEST = (ctx, builder) -> target().listSuggestions(ctx, builder);
   private static final SimpleCommandExceptionType AT_B_NO_OPTIONS = new SimpleCommandExceptionType(
      new LiteralMessage("@b takes no options; use @e[tag=vexbot,...] to filter bots")
   );

   public static ArgumentType<BotTargetArgument.Target> target() {
      return FACTORY.get();
   }

   public static BotTargetArgument raw() {
      return new BotTargetArgument();
   }

   public BotTargetArgument.Target parse(StringReader reader) throws CommandSyntaxException {
      if (reader.canRead() && reader.peek() == '@') {
         int after = reader.getCursor() + 1;
         char sel = after < reader.getString().length() ? reader.getString().charAt(after) : 0;
         if (sel != 'b' && sel != 'B') {
            class_2300 parsed = new class_2303(reader, true).method_9882();
            return new BotTargetArgument.Selector(parsed, Character.toLowerCase(sel));
         } else {
            reader.skip();
            reader.skip();
            if (reader.canRead() && reader.peek() == '[') {
               throw AT_B_NO_OPTIONS.createWithContext(reader);
            } else {
               return new BotTargetArgument.AllBots();
            }
         }
      } else {
         return new BotTargetArgument.Named(reader.readString());
      }
   }

   private static boolean selectorsAllowed(class_2168 source) {
      return true;
   }

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
      if (context.getSource() instanceof class_2172 ssp) {
         StringReader reader = new StringReader(builder.getInput());
         reader.setCursor(builder.getStart());
         class_2303 parser = new class_2303(reader, true);

         try {
            parser.method_9882();
         } catch (CommandSyntaxException var7) {
         }

         return parser.method_9908(builder, b -> {
            b.suggest("@b");
            List<String> names = new ArrayList<>(BotManager.getBotNames());
            names.addAll(ssp.method_9262());
            class_2172.method_9265(names, b);
         });
      } else {
         return Suggestions.empty();
      }
   }

   public static List<class_3222> resolve(class_2168 source, BotTargetArgument.Target t) {
      MinecraftServer server = source.method_9211();
      List<class_3222> out = new ArrayList<>();
      if ((t instanceof BotTargetArgument.AllBots || t instanceof BotTargetArgument.Selector) && !selectorsAllowed(source)) {
         return out;
      } else {
         if (t instanceof BotTargetArgument.AllBots) {
            for (class_3222 p : server.method_3760().method_14571()) {
               if (p instanceof BotPlayer && McCompat.tags(p).contains("vexbot") && !BotManager.isPracticeBot(NickManager.realName(p))) {
                  out.add(p);
               }
            }
         } else if (t instanceof BotTargetArgument.Selector s) {
            try {
               for (class_3222 px : s.selector().method_9813(source)) {
                  if (s.type() != 'a' || !(px instanceof BotPlayer)) {
                     out.add(px);
                  }
               }
            } catch (CommandSyntaxException var8) {
            }
         } else if (t instanceof BotTargetArgument.Named n) {
            class_3222 bot = BotManager.resolveTrackedBotPlayer(server, n.name());
            if (bot != null) {
               out.add(bot);
            } else {
               class_3222 pl = server.method_3760().method_14566(n.name());
               if (pl != null) {
                  out.add(pl);
               }
            }
         }

         return out;
      }
   }

   public static BotTargetArgument.Target get(CommandContext<class_2168> ctx, String name) {
      return (BotTargetArgument.Target)ctx.getArgument(name, BotTargetArgument.Target.class);
   }

   public static int runForEach(CommandContext<class_2168> ctx, String argName, Consumer<String> action) {
      class_2168 src = (class_2168)ctx.getSource();
      BotTargetArgument.Target t = get(ctx, argName);
      if ((t instanceof BotTargetArgument.AllBots || t instanceof BotTargetArgument.Selector) && !selectorsAllowed(src)) {
         src.method_9213(VexText.literal("[VexBot] §c@-selectors (@b, @a, …) only work from a command block§r — type a bot name in chat."));
         return 0;
      } else {
         List<class_3222> targets = resolve(src, t);
         if (targets.isEmpty()) {
            src.method_9213(VexText.literal("[VexBot] No targets matched."));
            return 0;
         } else {
            for (class_3222 p : targets) {
               action.accept(identityName(p));
            }

            return targets.size();
         }
      }
   }

   public static String firstName(class_2168 source, BotTargetArgument.Target t) {
      List<class_3222> r = resolve(source, t);
      return r.isEmpty() ? null : identityName(r.get(0));
   }

   public static List<String> resolveNamesGated(CommandContext<class_2168> ctx, String argName) {
      class_2168 src = (class_2168)ctx.getSource();
      BotTargetArgument.Target t = get(ctx, argName);
      if ((t instanceof BotTargetArgument.AllBots || t instanceof BotTargetArgument.Selector) && !selectorsAllowed(src)) {
         src.method_9213(VexText.literal("[VexBot] §c@-selectors (@b, @a, …) only work from a command block§r — use a bot name in chat."));
         return null;
      } else {
         List<String> names = new ArrayList<>();

         for (class_3222 p : resolve(src, t)) {
            names.add(identityName(p));
         }

         return names;
      }
   }

   private static String identityName(class_3222 p) {
      return !(p instanceof BotPlayer) && !McCompat.tags(p).contains("vexbot") ? p.method_5477().getString() : NickManager.realName(p);
   }

   public record AllBots() implements BotTargetArgument.Target {
   }

   public record Named(String name) implements BotTargetArgument.Target {
   }

   public record Selector(class_2300 selector, char type) implements BotTargetArgument.Target {
   }

   public sealed interface Target permits BotTargetArgument.AllBots, BotTargetArgument.Selector, BotTargetArgument.Named {
   }
}
