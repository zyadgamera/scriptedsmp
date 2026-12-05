package vexbot.fakeplayer;

import net.minecraft.class_1297;

public final class FakePlayerSettings {
   public static final boolean creativeNoClip = false;
   public static final double creativeFlySpeed = 1.0;
   public static final double creativeFlyDrag = 0.09;
   public static final boolean allowSpawningOfflinePlayers = true;
   public static final boolean allowListingBotPlayers = true;
   public static final int botPingToTicks = 25;
   public static final boolean botLagAttacks = false;
   public static final boolean botLagUses = false;
   public static final boolean shieldStunning = false;
   public static final int shieldStunningWindow = 3;
   public static final int shieldDelayTicks = 5;
   public static final FakePlayerSettings.ExplosionNoDmgMode explosionNoBlockDamage = FakePlayerSettings.ExplosionNoDmgMode.FALSE;
   public static final boolean explosionNoFire = false;
   public static final boolean windChargeNoTrigger = false;
   public static final boolean editablePlayerNbt = false;
   public static final boolean clientsIgnoreSlowTickRate = false;
   public static final boolean xpNoCooldown = false;
   public static final boolean noProjectileRandom = false;
   public static final boolean deleteChunkEntities = false;
   public static final boolean rainThroughMovingPiston = false;
   public static final boolean shulkerBoxAlwaysDrops = false;
   public static final boolean disableExperimentalScreen = false;

   private FakePlayerSettings() {
   }

   public static boolean isCreativeNoClipFlying(class_1297 entity) {
      return false;
   }

   public static enum ExplosionNoDmgMode {
      TRUE,
      FALSE,
      MOST;

      public boolean enabled() {
         return this != FALSE;
      }
   }
}
