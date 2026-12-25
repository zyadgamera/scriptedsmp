package com.scriptedsmp.client;

import com.scriptedsmp.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ScriptedSmpClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Net.Open.ID, (payload, context) -> {
            String data = payload.data();
            if (data.startsWith("step|")) {
                context.client().setScreen(new StepScreen(data.substring(5)));
            } else {
                String[] a = data.split("\\|", -1);
                context.client().setScreen(new PracticeScreen(a.length > 1 ? a[1] : "", a.length > 2 ? a[2] : ""));
            }
        });
    }
}
