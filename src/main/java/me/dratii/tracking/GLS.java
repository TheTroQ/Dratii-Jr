package me.dratii.tracking;

import me.dratii.data.tracking.gls.GLSData;
import me.dratii.data.tracking.gls.Root;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;

import static me.dratii.Globals.client;
import static me.dratii.Globals.configData;
import static me.dratii.Globals.gson;
import static me.dratii.handlers.ErrorHandler.sendError;

public class GLS {
    public static GLSData getTrackingInfo(String number) {
        Request request = new Request.Builder()
                .url("https://api-tt.de.gls-group.com/app/service/open/rest/PL/en/rstt001?match=" + number)
                .get()
                .addHeader("x-api-key", configData.GLSAPIkey())
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                sendError("GLS tracking failed for " + number + ": HTTP " + response.code());
                return null;
            }
            Root data = gson.fromJson(response.body().string(), Root.class);
            if (data == null || data.tuStatus == null || data.tuStatus.isEmpty()
                    || data.tuStatus.getFirst() == null
                    || data.tuStatus.getFirst().history == null
                    || data.tuStatus.getFirst().history.isEmpty()
                    || data.tuStatus.getFirst().history.getFirst() == null) {
                return null;
            }
            var latest = data.tuStatus.getFirst().history.getFirst();
            return new GLSData(latest.evtDscr,
                    latest.address == null ? null : latest.address.city,
                    latest.date,
                    data.tuStatus.getFirst().progressBar == null
                            ? null
                            : data.tuStatus.getFirst().progressBar.statusInfo);
        } catch (IOException | RuntimeException e) {
            sendError("GLS tracking failed for " + number + ": " + e.getMessage());
            return null;
        }
    }
}
