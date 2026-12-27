package com.scriptedsmp.mixin;

import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreeperEntity.class)
public interface CreeperFuseAccessor {
    @Accessor("fuseTime")
    void scriptedsmp$setFuseTime(int ticks);
}
