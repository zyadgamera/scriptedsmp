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

/** The PvP kits, exactly as exported: slot -> item (36-39 armour, 40 offhand). */
final class Kits {
    static String name(Practice.Mode m, String variant) {
        return switch (m) {
            case SWORDPVP -> "sword";
            case SMP -> variant.equals("diamond") ? "smp_diamond" : variant.equals("money") ? "smp_money" : "smp";
            case AXE, NETHPOT, POTPVP, SPEARPVP, UHC, CARTPVP, MACEPVP -> m.id;
            default -> null;
        };
    }

    static Map<Integer, ItemStack> load(ServerWorld w, String name) {
        Map<Integer, ItemStack> out = new LinkedHashMap<>();
        try (Reader in = new InputStreamReader(Kits.class.getResourceAsStream("/kits/" + name + ".json"), StandardCharsets.UTF_8)) {
            var ops = w.getRegistryManager().getOps(JsonOps.INSTANCE);
            for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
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
