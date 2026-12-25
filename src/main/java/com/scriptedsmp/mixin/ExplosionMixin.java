package com.scriptedsmp.mixin;

import com.scriptedsmp.Practice;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.ExplosionImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Practice arenas are never broken or set on fire by carts, crystals or anchors. */
@Mixin(ExplosionImpl.class)
public abstract class ExplosionMixin {
    @Inject(method = "destroyBlocks", at = @At("HEAD"), cancellable = true)
    private void scriptedsmp$keepArena(List<BlockPos> blocks, CallbackInfo ci) {
        ExplosionImpl self = (ExplosionImpl) (Object) this;
        if (Practice.protects(self.getWorld(), self.getPosition())) ci.cancel();
    }
}
