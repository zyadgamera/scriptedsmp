package vexbot;

import net.minecraft.class_243;
import net.minecraft.class_3222;
import vexbot.access.PlayerBlocklist;
import vexbot.bot.BotManager;
import vexbot.bot.BotPersistence;
import vexbot.bot.InventoryWatcher;
import vexbot.bot.ai.BotHide;
import vexbot.bot.ai.MaceDiveForecast;
import vexbot.bot.ai.OrbitalStrikeController;
import vexbot.combat.CombatRecorder;
import vexbot.command.VexBotCommand;
import vexbot.compat.McCompat;
import vexbot.effects.WitherDeathEffect;
import vexbot.extensions.ExtensionPuller;
import vexbot.fakeplayer.bot.BotPlayer;
import vexbot.fakeplayer.bot.LateSkins;
import vexbot.i18n.VexLang;
import vexbot.i18n.VexText;
import vexbot.kit.KitManager;
import vexbot.kit.KitPotion;
import vexbot.march.TeamMine;
import vexbot.name.NamePoolStorage;
import vexbot.nick.SkinStorage;
import vexbot.nick.TeamSkinManager;
import vexbot.nullsys.NullGrief;
import vexbot.nullsys.NullTicks;
import vexbot.panel.ControlPanel;
import vexbot.path.PathManager;
import vexbot.perf.LagMinimizer;
import vexbot.perf.NearbyOthers;
import vexbot.platform.Platform;
import vexbot.stats.Stats;
import vexbot.team.TeamHornSummon;
import vexbot.tierlab.TierLab;
import vexbot.update.UpdateNotice;
import vexbot.util.ExplosionRules;
import vexbot.util.HeldShow;
import vexbot.util.NameTagPainter;
import vexbot.voice.VoiceLines;
import vexbot.wander.WanderAreas;
import vexbot.when.WhenTriggers;

public final class VexBotCore {
   private VexBotCore() {
   }

   public static void init() {
      Platform p = Platform.get();
      ExtensionPuller.ensureConfig();
      VexBotCommand.register();
      p.onPlayerUseBlock((sp, pos) -> ExplosionRules.note(sp, class_243.method_24953(pos)));
      p.onPlayerAttackEntity((attacker, target) -> ExplosionRules.note(attacker, target.method_73189()));
      p.onPlayerAttackEntity(LagMinimizer::playerAttacked);
      p.onPlayerAttackEntity((attacker, target) -> {
         if (target instanceof class_3222 botPlayer && McCompat.tags(botPlayer).contains("vexbot")) {
            BotManager.notifyBotHurtBy(botPlayer.method_5477().getString(), attacker.method_5477().getString());
         }
      });
      p.onPlayerUseItem((sp, hand, stack) -> {
         TeamHornSummon.onUseItem(sp, stack);
         if (OrbitalStrikeController.isOrbitalRod(stack)) {
            ExplosionRules.noteStrike(sp);
         }

         String kitName = KitPotion.getKitName(stack);
         if (kitName == null) {
            return false;
         } else if (vexbot.BotSettings.kitPotionDoSplash) {
            return false;
         } else {
            boolean applied = KitManager.give(vexbot.VexBot.SERVER, sp, kitName);
            if (!applied) {
               sp.method_64398(VexText.literal(sp, "§cKit '§e" + kitName + "§c' no longer exists."));
               return true;
            } else {
               if (!vexbot.BotSettings.silentCommands) {
                  sp.method_64398(VexText.literal(sp, "§aKit §e" + kitName + " §arestored!"));
               }

               return true;
            }
         }
      });
      ControlPanel.init(p);
      p.onServerStarted(PlayerBlocklist::onServerStarted);
      p.onServerStopping(InventoryWatcher::onServerStopping);
      p.onServerStopping(MaceDiveForecast::onServerStopping);
      p.onServerStopping(NearbyOthers::onServerStopping);
      p.onServerStarted(UpdateNotice::onServerStarted);
      p.onEndServerTick(PlayerBlocklist::tick);
      p.onEndServerTick(BotManager::onServerTick);
      p.onEndServerTick(HeldShow::tick);
      p.onEndServerTick(TeamMine::serverTick);
      p.onEndServerTick(BotPersistence::onServerTick);
      p.onEndServerTick(Stats::tick);
      p.onEndServerTick(TierLab::tick);
      p.addInputInterceptor(TierLab.INPUT);
      p.onEndServerTick(NameTagPainter::onServerTick);
      p.onEndServerTick(CombatRecorder::onServerTick);
      p.onEndServerTick(TeamSkinManager::onServerTick);
      p.onEndServerTick(NullTicks::serverTick);
      p.onEndServerTick(NullGrief::serverTick);
      p.onEndServerTick(BotHide::serverTick);
      p.onEndServerTick(WanderAreas::tick);
      p.onEndServerTick(VoiceLines::serverTick);
      p.onServerStarting(server -> vexbot.VexBot.SERVER = server);
      VoiceLines.registerDeathHook();
      WitherDeathEffect.register();
      WhenTriggers.register();
      p.onServerStarted(server -> {
         SkinStorage.ensureFolders(server);
         NamePoolStorage.ensureFolder(server);
         vexbot.SettingsPersistence.load(server);
         VexLang.load(server);
         VoiceLines.load(server);
         WanderAreas.load(server);
         WhenTriggers.load(server);
         PathManager.load(server);
         BotPersistence.restore(server);
      });
      p.onServerStopping(server -> {
         VoiceLines.stop();
         BotPlayer.saveNoAccount(true);
         LateSkins.save(true);
         vexbot.SettingsPersistence.save(server);
         PathManager.save(server);
         BotPersistence.save(server);
         BotManager.killAll(server);
         Stats.stopping(server);
         vexbot.VexBot.SERVER = null;
      });
      vexbot.VexBot.LOGGER.info("VexBot initialized ({}).", p.loaderName());
   }
}
