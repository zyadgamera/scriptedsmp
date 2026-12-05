package vexbot.team;

import vexbot.bot.ai.FollowFormation;

public final class TeamTactics {
   public volatile FollowFormation.Type formation = FollowFormation.Type.NONE;
   public volatile int formationSize = 10;
   public volatile double spacing = 2.0;
   public volatile double movementSpeed = 1.0;
   public volatile String boss = "";
   public volatile boolean protectBoss = true;
   public volatile boolean focusBossTarget = true;
   public volatile boolean followBoss = true;
   public volatile boolean maintainFormation = true;
   public volatile boolean retreatWhenLow = false;
   public volatile TeamTactics.ShieldBehaviour shieldBehaviour = TeamTactics.ShieldBehaviour.FREE;
   public volatile TeamTactics.RangedPositioning rangedPositioning = TeamTactics.RangedPositioning.ANYWHERE;
   public volatile TeamTactics.TargetPriority targetPriority = TeamTactics.TargetPriority.INDEPENDENT;
   public volatile double regroupDistance = 15.0;
   public volatile double maxDistanceFromBoss = 20.0;
   public volatile String hornPlayer = "";
   public volatile String hornType = "";
   public volatile FollowFormation.Type hornFormation = FollowFormation.Type.LINE;

   public boolean hasBoss() {
      return this.boss != null && !this.boss.isBlank();
   }

   public boolean hornArmed() {
      return this.hornType != null && !this.hornType.isBlank();
   }

   public boolean active() {
      return this.formation != FollowFormation.Type.NONE || this.hasBoss() || this.hornArmed() || this.targetPriority != TeamTactics.TargetPriority.INDEPENDENT;
   }

   public static enum GroupAction {
      NONE,
      JUMP,
      SWING,
      CROUCH,
      WAVE;
   }

   public static enum RangedPositioning {
      ANYWHERE,
      BEHIND_FRONTLINE,
      INSIDE;
   }

   public static enum ShieldBehaviour {
      FREE,
      SHIELDS_UP,
      SHIELD_WALL;
   }

   public static enum TargetPriority {
      INDEPENDENT,
      BOSS_TARGET,
      WEAKEST,
      BOSS_ATTACKER;
   }
}
