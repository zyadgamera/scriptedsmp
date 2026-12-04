package com.scriptedsmp.mixin;

import com.scriptedsmp.ScriptedSmp;
import net.minecraft.server.PlayerManager;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerManager.class)
public abstract class PlayerManagerMixin {

    // With proximity chat on, the global join / leave / death broadcasts are dropped;
    // ScriptedSmp sends them only to players within range instead.
    @Inject(method = "broadcast(Lnet/minecraft/text/Text;Z)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void scriptedsmp$local(Text message, boolean overlay, CallbackInfo ci) {
        if (ScriptedSmp.proximityOn() && ScriptedSmp.isLocalOnly(message)) ci.cancel();
    }
}
