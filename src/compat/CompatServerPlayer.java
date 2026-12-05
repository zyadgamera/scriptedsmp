package vexbot.compat;

import com.mojang.authlib.GameProfile;
import it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.minecraft.class_10707;
import net.minecraft.class_1267;
import net.minecraft.class_1282;
import net.minecraft.class_1293;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1665;
import net.minecraft.class_1676;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3468;
import net.minecraft.class_3483;
import net.minecraft.class_8103;
import net.minecraft.class_8791;
import net.minecraft.class_9334;
import net.minecraft.server.MinecraftServer;
import vexbot.platform.Internals;

public abstract class CompatServerPlayer extends class_3222 {
   protected CompatServerPlayer(MinecraftServer server, class_3218 level, GameProfile profile, class_8791 clientInfo) {
      super(server, level, profile, clientInfo);
   }

   public final void method_6005(double strength, double x, double z) {
      this.vexKnockback(strength, x, z);
   }

   protected final void superKnockback(double strength, double x, double z) {
      super.method_6005(strength, x, z);
   }

   protected abstract void vexKnockback(double var1, double var3, double var5);

   protected final void method_6090(class_3218 level, class_1309 attacker) {
      this.vexBlockUsingItem(level, attacker);
   }

   protected abstract void vexBlockUsingItem(class_3218 var1, class_1309 var2);

   protected boolean vexHurtServer(class_3218 serverLevel, class_1282 damageSource, float finalDamage) {
      class_1297 causingEntity = damageSource.method_5529();
      if (causingEntity instanceof class_1657 attacker && !this.method_7256(attacker)) {
         return false;
      } else if (causingEntity instanceof class_1665 arrow && arrow.method_24921() instanceof class_1657 arrowOwner && !this.method_7256(arrowOwner)) {
         return false;
      } else if (this.method_31549().field_7480 && !damageSource.method_48789(class_8103.field_42242)) {
         return false;
      } else {
         this.field_6278 = 0;
         if (damageSource.method_5514()) {
            class_1267 difficulty = serverLevel.method_8407();
            if (difficulty == class_1267.field_5801) {
               finalDamage = 0.0F;
            }

            if (difficulty == class_1267.field_5805) {
               finalDamage = Math.min(finalDamage / 2.0F + 1.0F, finalDamage);
            }

            if (difficulty == class_1267.field_5807) {
               finalDamage = finalDamage * 3.0F / 2.0F;
            }
         }

         if (finalDamage == 0.0F) {
            return false;
         } else if (!((AllowDamage)ServerLivingEntityEvents.ALLOW_DAMAGE.invoker()).allowDamage(this, damageSource, finalDamage)) {
            return false;
         } else {
            if (finalDamage < 0.0F) {
               finalDamage = 0.0F;
            }

            float blockedDamage = this.method_67346(serverLevel, damageSource, finalDamage);
            finalDamage -= blockedDamage;
            boolean blocked = blockedDamage > 0.0F;
            if (blocked) {
            }

            if (damageSource.method_48789(class_8103.field_42252) && McCompat.entityTypeIs(this.method_5864(), class_3483.field_29826)) {
               finalDamage *= 5.0F;
            }

            if (damageSource.method_48789(class_8103.field_42240) && !this.method_6118(class_1304.field_6169).method_7960()) {
               this.method_36977(damageSource, finalDamage);
               finalDamage *= 0.75F;
            }

            if (Float.isNaN(finalDamage) || Float.isInfinite(finalDamage)) {
               finalDamage = Float.MAX_VALUE;
            }

            boolean cleanHit = true;
            if (McCompat.invulnerableTime(this) > 10.0F && !damageSource.method_48789(class_8103.field_42969)) {
               if (finalDamage <= this.field_6253) {
                  return false;
               }

               float hpBefore = this.method_6032() + this.method_6067();
               this.method_6074(serverLevel, damageSource, finalDamage - this.field_6253);
               this.field_6253 = finalDamage;
               cleanHit = false;
            } else {
               this.field_6253 = finalDamage;
               McCompat.setInvulnerableTime(this, 20);
               float hpBefore = this.method_6032() + this.method_6067();
               this.method_6074(serverLevel, damageSource, finalDamage);
               if (!blocked) {
                  this.field_6254 = 10;
                  this.field_6235 = this.field_6254;
               }
            }

            this.method_65344(damageSource);
            this.method_65343(damageSource);
            if (cleanHit) {
               if (blocked) {
                  class_10707 blocksAttacks = (class_10707)this.method_6030().method_58694(class_9334.field_56396);
                  if (blocksAttacks != null) {
                     blocksAttacks.method_67199(serverLevel, this);
                  }
               } else {
                  serverLevel.method_48760(this, damageSource);
               }

               if (!blocked && !damageSource.method_48789(class_8103.field_42255)) {
                  this.method_5785();
               }

               if (!damageSource.method_48789(class_8103.field_45065)) {
                  double kb_x = 0.0;
                  double kb_z = 0.0;
                  if (damageSource.method_5526() instanceof class_1676 projectile) {
                     DoubleDoubleImmutablePair kbVector = projectile.method_59959(this, damageSource);
                     kb_x = -kbVector.leftDouble();
                     kb_z = -kbVector.rightDouble();
                  } else if (damageSource.method_5510() != null) {
                     kb_x = damageSource.method_5510().method_10216() - this.method_23317();
                     kb_z = damageSource.method_5510().method_10215() - this.method_23321();
                  }

                  this.superKnockback(0.4, kb_x, kb_z);
                  if (!blocked) {
                     this.method_48761(kb_x, kb_z);
                  }
               }
            }

            if (this.method_29504()) {
               try {
                  if (!Internals.get().checkTotemDeathProtection(this, damageSource)) {
                     if (cleanHit) {
                        this.method_56078(this.method_6002());
                        Internals.get().playSecondaryHurtSound(this, damageSource);
                     }

                     this.method_6078(damageSource);
                  }
               } catch (Exception var16) {
                  throw new RuntimeException(var16);
               }
            } else if (cleanHit) {
               this.method_6013(damageSource);
               Internals.get().playSecondaryHurtSound(this, damageSource);
            }

            boolean took = !blocked || finalDamage > 0.0F;
            if (took) {
               Internals.get().setLastDamage(this, damageSource, this.method_51469().method_75260());

               for (class_1293 mobEffectInstance : this.method_6026()) {
                  mobEffectInstance.method_58621(serverLevel, this, damageSource, finalDamage);
               }
            }

            McCompat.triggerEntityHurtPlayer(this, damageSource, finalDamage, finalDamage, blocked);
            if (blockedDamage > 0.0F && blockedDamage < 3.4028235E37F) {
               this.method_7339(class_3468.field_15380, Math.round(blockedDamage * 10.0F));
            }

            if (damageSource.method_5529() instanceof class_3222 serverPlayer) {
               McCompat.triggerPlayerHurtEntity(serverPlayer, this, damageSource, finalDamage, finalDamage, blocked);
            }

            return took;
         }
      }
   }
}
