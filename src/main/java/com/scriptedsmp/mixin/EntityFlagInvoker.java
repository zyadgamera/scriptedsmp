package com.scriptedsmp.mixin;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** lets the bot really glide, instead of looking like it is swimming */
@Mixin(Entity.class)
public interface EntityFlagInvoker {
    @Invoker("setFlag")
    void scriptedsmp$setFlag(int index, boolean value);
}
