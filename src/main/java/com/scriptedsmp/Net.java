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
            String[] a = payload.data().split("\\|", -1);
            if (a.length != 4) return;
            if (a[0].equals("duel")) { // fighting a friend needs no permission
                Duels.challenge(p, a[1], a[2]);
                return;
            }
            // everything else needs the same permission the /smp command needs
            if (!CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK).test(p.getCommandSource())) return;
            switch (a[0]) {
                case "practice" -> Practice.pick(p, a[1], a[2], a[3]);
                case "step" -> StepBlock.pick(p, a[1], a[2], a[3]);
                case "set" -> {
                    if (java.util.List.of(Practice.SETTINGS).contains(a[1])) Practice.set(p.getUuid(), a[1], a[2].equals("1"));
                }
                case "util" -> {
                    switch (a[1]) {
                        case "stats" -> Practice.stats(p);
                        case "layout" -> Practice.resetLayouts(p);
                        case "step" -> StepBlock.menu(p);
                        case "kit" -> CustomKit.open(p);
                        case "twist" -> Twists.menu(p);
                        default -> { }
                    }
                }
                default -> { }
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
