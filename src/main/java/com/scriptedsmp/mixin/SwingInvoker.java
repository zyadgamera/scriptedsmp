package com.scriptedsmp.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface SwingInvoker {
    @Invoker("tickHandSwing")
    void scriptedsmp$tickHandSwing();
}
