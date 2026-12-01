package me.dratii.jobs;

import me.dratii.data.tracking.postNL.Token;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

import java.io.IOException;

import static me.dratii.Globals.*;
import static me.dratii.handlers.ErrorHandler.sendError;

public class FetchPostNLApiKey implements Job{
    private static Token GetApiKey() {
        Request request = new Request.Builder()
                .url("https://postnl.post/api/v1/auth/token")
                .post(RequestBody.EMPTY)
                .addHeader("Accept", "application/json")
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) throw new IOException("Unexpected code " + response);

            return gson.fromJson(response.body().string(), Token.class);
        } catch (IOException e) {
            sendError(e.getMessage());
        }
        return null;
    }

    @Override
    public void execute(JobExecutionContext context) {
        Token token = GetApiKey();
        if (token == null || token.access_token() == null || token.access_token().isBlank()) {
            sendError("Could not refresh the PostNL API key; keeping the previous one.");
            return;
        }
        PostNLApiKey = token.access_token();
    }
}
