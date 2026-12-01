package me.dratii.tracking;

import me.dratii.data.tracking.cainiao.CainiaoInfo;
import me.dratii.data.tracking.cainiao.Data;
import me.dratii.data.tracking.cainiao.Module;
import okhttp3.HttpUrl;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.Objects;

import static me.dratii.Globals.CAINIAO_LOG;
import static me.dratii.Globals.client;
import static me.dratii.Globals.gson;
import static me.dratii.handlers.ErrorHandler.sendError;

public class Cainiao {

    public static CainiaoInfo getTrackingInfo(String number) {
        HttpUrl url = Objects.requireNonNull(HttpUrl.parse("https://global.cainiao.com/global/detail.json"))
                .newBuilder()
                .addQueryParameter("mailNos", number)
                .addQueryParameter("lang", "en-US")
                .addQueryParameter("language", "en-US")
                .build();

        Request request = new Request.Builder()
                .url(url)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                CAINIAO_LOG.error("Unexpected code {}", response.code());
                return null;
            }
            Data data = gson.fromJson(response.body().string(), Data.class);
            if (data == null || data.getModule() == null || data.getModule().isEmpty()) {
                return null;
            }
            Module module = data.getModule().getFirst();
            if (module == null || module.getLatestTrace() == null) {
                return null;
            }
            return new CainiaoInfo(module.getStatus(), module.getDaysNumber(),
                    module.getStatusDesc(), module.getLatestTrace());
        } catch (IOException | RuntimeException e) {
            sendError("Cainiao tracking failed for " + number + ": " + e.getMessage());
            return null;
        }
    }
}
