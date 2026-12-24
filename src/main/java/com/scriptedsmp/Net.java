package com.scriptedsmp;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Server says "open this menu", the screen answers with what was picked. */
public final class Net {
    public record Open(String data) implements CustomPayload {
        public static final Id<Open> ID = new Id<>(Identifier.of("scriptedsmp", "open"));
        public static final PacketCodec<RegistryByteBuf, Open> CODEC = PacketCodec.tuple(PacketCodecs.STRING, Open::data, Open::new);
        @Override public Id<Open> getId() { return ID; }
    }

    public record Pick(String data) implements CustomPayload {
        public static final Id<Pick> ID = new Id<>(Identifier.of("scriptedsmp", "pick"));
        public static final PacketCodec<RegistryByteBuf, Pick> CODEC = PacketCodec.tuple(PacketCodecs.STRING, Pick::data, Pick::new);
        @Override public Id<Pick> getId() { return ID; }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Open.ID, Open.CODEC);
        PayloadTypeRegistry.playC2S().register(Pick.ID, Pick.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Pick.ID, (payload, context) -> {
            ServerPlayerEntity p = context.player();
            // same permission the /smp command needs
            if (!CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK).test(p.getCommandSource())) return;
            String[] a = payload.data().split("\\|", -1);
            if (a.length == 4 && a[0].equals("practice")) {
                Practice.pick(p, a[1], a[2], a[3]);
            } else if (a.length == 4 && a[0].equals("step")) {
                StepBlock.pick(p, a[1], a[2], a[3]);
            }
        });
    }

    /** false = this player doesn't have the mod on their computer */
    static boolean open(ServerPlayerEntity p, String data) {
        if (!ServerPlayNetworking.canSend(p, Open.ID)) return false;
        ServerPlayNetworking.send(p, new Open(data));
        return true;
    }
}
