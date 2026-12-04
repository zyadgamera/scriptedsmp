package com.scriptedsmp.mixin;

import com.mojang.authlib.GameProfile;
import com.scriptedsmp.ScriptedSmp;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    // Everything that sends this player's name/skin to clients reads the profile through here.
    @Inject(method = "getGameProfile", at = @At("RETURN"), cancellable = true)
    private void scriptedsmp$profile(CallbackInfoReturnable<GameProfile> cir) {
        GameProfile orig = cir.getReturnValue();
        if (orig == null) return;
        GameProfile o = ScriptedSmp.overrideProfile(orig);
        if (o != null) cir.setReturnValue(o);
    }

    // Makes chat / death messages use the nickname too (skipped quietly if the method isn't there).
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true, require = 0)
    private void scriptedsmp$name(CallbackInfoReturnable<Text> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        String nick = ScriptedSmp.nickFor(self.getUuid());
        if (nick != null) cir.setReturnValue(Text.literal(nick));
    }
}
