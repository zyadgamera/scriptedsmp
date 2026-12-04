package com.scriptedsmp;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Looks up any real Minecraft account and returns {textureValue, textureSignature}. */
public final class SkinFetcher {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static CompletableFuture<String[]> fetch(String username) {
        if (!username.matches("[A-Za-z0-9_]{1,16}")) {
            return CompletableFuture.failedFuture(new RuntimeException("Not a valid Minecraft username"));
        }
        HttpRequest idReq = HttpRequest.newBuilder(URI.create("https://api.mojang.com/users/profiles/minecraft/" + username)).GET().build();
        return HTTP.sendAsync(idReq, HttpResponse.BodyHandlers.ofString()).thenCompose(r -> {
            if (r.statusCode() != 200) throw new CompletionException(new RuntimeException("No Minecraft account named " + username));
            String id = JsonParser.parseString(r.body()).getAsJsonObject().get("id").getAsString();
            HttpRequest profReq = HttpRequest.newBuilder(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false")).GET().build();
            return HTTP.sendAsync(profReq, HttpResponse.BodyHandlers.ofString());
        }).thenApply(r -> {
            if (r.statusCode() == 429) throw new CompletionException(new RuntimeException("Mojang is rate-limiting skin lookups, try again in a minute"));
            if (r.statusCode() != 200) throw new CompletionException(new RuntimeException("Couldn't fetch that skin (HTTP " + r.statusCode() + ")"));
            for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("properties")) {
                JsonObject o = e.getAsJsonObject();
                if ("textures".equals(o.get("name").getAsString())) {
                    return new String[]{ o.get("value").getAsString(), o.has("signature") ? o.get("signature").getAsString() : null };
                }
            }
            throw new CompletionException(new RuntimeException("That account has no skin data"));
        });
    }
}
