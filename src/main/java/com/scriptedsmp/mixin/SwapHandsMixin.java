package com.scriptedsmp.mixin;

import com.scriptedsmp.Practice;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While practising, the swap-offhand key (F unless you rebind it) resets instead. */
@Mixin(ServerPlayNetworkHandler.class)
public abstract class SwapHandsMixin {
    @Shadow public ServerPlayerEntity player;

    @Inject(method = "onPlayerAction", at = @At("HEAD"), cancellable = true)
    private void scriptedsmp$reset(PlayerActionC2SPacket packet, CallbackInfo ci) {
        if (packet.getAction() != PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND) return;
        // this method is first called off the main thread; only act once it has been moved over
        if (!player.getEntityWorld().getServer().isOnThread()) return;
        if (Practice.resetKey(player)) ci.cancel();
    }
}
