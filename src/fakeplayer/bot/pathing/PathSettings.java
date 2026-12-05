package vexbot.fakeplayer.bot.pathing;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.class_2246;
import net.minecraft.class_2248;

public class PathSettings {
   private final Set<class_2248> avoidedBlocks = new LinkedHashSet<>();
   private PathSettings.MoveType moveType = PathSettings.MoveType.SPRINT;
   private double maxHorizontalDistance = 1.0;
   private double maxVerticalDistance = 2.0;
   private double nodeHorizontalDistance = 0.25;
   private double nodeVerticalDistance = 0.5;
   private boolean stopFollowing = true;
   private double horizontalMoveCost = 1.0;
   private double verticalMoveCost = 1.5;
   private double swimCostMultiplier = 3.0;
   private boolean debug = false;

   public PathSettings() {
      this.avoidedBlocks.add(class_2246.field_10164);
      this.avoidedBlocks.add(class_2246.field_10092);
      this.avoidedBlocks.add(class_2246.field_10036);
      this.avoidedBlocks.add(class_2246.field_22089);
      this.avoidedBlocks.add(class_2246.field_10029);
      this.avoidedBlocks.add(class_2246.field_16999);
      this.avoidedBlocks.add(class_2246.field_10606);
      this.avoidedBlocks.add(class_2246.field_10343);
      this.avoidedBlocks.add(class_2246.field_37571);
      this.avoidedBlocks.add(class_2246.field_10167);
      this.avoidedBlocks.add(class_2246.field_10425);
      this.avoidedBlocks.add(class_2246.field_10025);
      this.avoidedBlocks.add(class_2246.field_10546);
   }

   public void copyFrom(PathSettings other) {
      this.avoidedBlocks.clear();
      this.avoidedBlocks.addAll(other.avoidedBlocks);
      this.moveType = other.moveType;
      this.maxHorizontalDistance = other.maxHorizontalDistance;
      this.maxVerticalDistance = other.maxVerticalDistance;
      this.nodeHorizontalDistance = other.nodeHorizontalDistance;
      this.nodeVerticalDistance = other.nodeVerticalDistance;
      this.stopFollowing = other.stopFollowing;
      this.horizontalMoveCost = other.horizontalMoveCost;
      this.verticalMoveCost = other.verticalMoveCost;
      this.swimCostMultiplier = other.swimCostMultiplier;
      this.debug = other.debug;
   }

   public boolean isNotAvoided(class_2248 block) {
      return !this.avoidedBlocks.contains(block);
   }

   public Set<class_2248> getAvoidedBlocks() {
      return Collections.unmodifiableSet(this.avoidedBlocks);
   }

   public void addAvoidedBlock(class_2248 block) {
      this.avoidedBlocks.add(block);
   }

   public boolean removeAvoidedBlock(class_2248 block) {
      return this.avoidedBlocks.remove(block);
   }

   public void clearAvoidedBlocks() {
      this.avoidedBlocks.clear();
   }

   public PathSettings.MoveType getMoveType() {
      return this.moveType;
   }

   public void setMoveType(PathSettings.MoveType moveType) {
      this.moveType = moveType;
   }

   public double getMaxHorizontalDistance() {
      return this.maxHorizontalDistance;
   }

   public void setMaxHorizontalDistance(double value) {
      if (!(value <= 0.0)) {
         this.maxHorizontalDistance = value;
      }
   }

   public double getMaxVerticalDistance() {
      return this.maxVerticalDistance;
   }

   public void setMaxVerticalDistance(double value) {
      this.maxVerticalDistance = value;
   }

   public double getNodeHorizontalDistance() {
      return this.nodeHorizontalDistance;
   }

   public void setNodeHorizontalDistance(double value) {
      if (!(value <= 0.0)) {
         this.nodeHorizontalDistance = value;
      }
   }

   public double getNodeVerticalDistance() {
      return this.nodeVerticalDistance;
   }

   public void setNodeVerticalDistance(double value) {
      this.nodeVerticalDistance = value;
   }

   public boolean isStopFollowing() {
      return this.stopFollowing;
   }

   public void setStopFollowing(boolean value) {
      this.stopFollowing = value;
   }

   public double getHorizontalMoveCost() {
      return this.horizontalMoveCost;
   }

   public void setHorizontalMoveCost(double value) {
      if (!(value <= 0.0)) {
         this.horizontalMoveCost = value;
      }
   }

   public double getVerticalMoveCost() {
      return this.verticalMoveCost;
   }

   public void setVerticalMoveCost(double value) {
      if (!(value <= 0.0)) {
         this.verticalMoveCost = value;
      }
   }

   public double getSwimCostMultiplier() {
      return this.swimCostMultiplier;
   }

   public void setSwimCostMultiplier(double value) {
      if (!(value <= 0.0)) {
         this.swimCostMultiplier = value;
      }
   }

   public void calculateSwimCost(double waterMovementEfficiency, boolean hasDolphinsGrace) {
      double base = 3.0;
      base *= 1.0 - waterMovementEfficiency * 0.9;
      if (hasDolphinsGrace) {
         base *= 0.3;
      }

      this.swimCostMultiplier = Math.max(0.1, base);
   }

   public boolean isDebug() {
      return this.debug;
   }

   public void setDebug(boolean value) {
      this.debug = value;
   }

   public boolean isWithinTarget(double hDist, double vDist) {
      boolean hOk = hDist <= this.maxHorizontalDistance;
      boolean vOk = this.maxVerticalDistance < 0.0 || vDist <= this.maxVerticalDistance;
      return hOk && vOk;
   }

   public boolean isWithinNode(double hDist, double vDist) {
      boolean hOk = hDist <= this.nodeHorizontalDistance;
      boolean vOk = this.nodeVerticalDistance < 0.0 || vDist <= this.nodeVerticalDistance;
      return hOk && vOk;
   }

   public static enum MoveType {
      WALK,
      SPRINT,
      SPRINT_JUMP;

      public String displayName() {
         return switch (this) {
            case WALK -> "walk";
            case SPRINT -> "sprint";
            case SPRINT_JUMP -> "sprint-jump";
         };
      }
   }
}
