package com.scriptedsmp.client;

import com.scriptedsmp.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ScriptedSmpClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Net.Open.ID, (payload, context) -> {
            String data = payload.data();
            context.client().setScreen(data.startsWith("step|")
                ? new StepScreen(data.substring(5)) : new PracticeScreen());
        });
    }
}
