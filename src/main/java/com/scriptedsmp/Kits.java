package com.scriptedsmp;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** The PvP kits, exactly as exported: slot -> item (36-39 armour, 40 offhand). "custom" is the player's own. */
final class Kits {
    static String name(Practice.Mode m, String variant) {
        return switch (m) {
            case SWORDPVP -> "sword";
            case SMP -> variant.equals("netherite") || variant.isEmpty() ? "smp" : "smp_" + variant;
            case AXE, NETHPOT, POTPVP, SPEARPVP, UHC, CARTPVP, MACEPVP, CREEPER, TRIDENT, MOLE, SUMO, BOXING -> m.id;
            case CRYSTALPVP -> "crystal";
            case ELYPVP -> "elytra";
            case KIT -> variant.equals("custom") ? "custom" : "kit_" + (variant.isEmpty() ? "mace" : variant);
            default -> null;
        };
    }

    static Map<Integer, ItemStack> load(ServerWorld w, String name, UUID owner) {
        if (name.equals("custom")) return CustomKit.items(w, owner);
        Map<Integer, ItemStack> out = new LinkedHashMap<>();
        try (Reader in = new InputStreamReader(Kits.class.getResourceAsStream("/kits/" + name + ".json"), StandardCharsets.UTF_8)) {
            var ops = w.getRegistryManager().getOps(JsonOps.INSTANCE);
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                if (!e.getKey().matches("\\d+")) continue;
                ItemStack.CODEC.parse(ops, e.getValue())
                    .resultOrPartial(error -> System.out.println("KITERROR " + name + " slot " + e.getKey() + ": " + error))
                    .ifPresent(stack -> out.put(Integer.parseInt(e.getKey()), stack));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }
}
