package me.dratii.tracking;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import me.dratii.data.tracking.postNL.Data;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;

import static me.dratii.Globals.PostNLApiKey;
import static me.dratii.Globals.client;
import static me.dratii.Globals.gson;
import static me.dratii.handlers.ErrorHandler.sendError;

public class PostNL {

    private static final MediaType JSON = MediaType.parse("application/json");

    public static Data getTrackingInfo(String number) {
        JsonArray items = new JsonArray();
        items.add(number);
        JsonObject payload = new JsonObject();
        payload.add("items", items);
        payload.addProperty("language_code", "en");

        RequestBody body = RequestBody.create(payload.toString(), JSON);
        Request req = new Request.Builder()
                .url("https://postnl.post/api/v1/tracking-items")
                .addHeader("Accept", "application/json")
                .addHeader("authorization", "Bearer " + PostNLApiKey)
                .post(body)
                .build();

        try (Response response = client.newCall(req).execute()) {
            if (!response.isSuccessful()) {
                sendError("PostNL tracking failed for " + number + ": HTTP " + response.code());
                return null;
            }
            return gson.fromJson(response.body().string(), Data.class);
        } catch (IOException | RuntimeException e) {
            sendError("PostNL tracking failed for " + number + ": " + e.getMessage());
            return null;
        }
    }
}
