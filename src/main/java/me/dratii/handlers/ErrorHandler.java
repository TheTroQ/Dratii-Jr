package me.dratii.handlers;

import club.minnced.discord.webhook.send.WebhookEmbed;
import club.minnced.discord.webhook.send.WebhookEmbedBuilder;

import static me.dratii.Globals.DEFAULT_LOG;
import static me.dratii.Globals.webhookClient;

public class ErrorHandler {

    public static void sendError(String errorMessage) {
        WebhookEmbed embed = new WebhookEmbedBuilder()
                .setTitle(new WebhookEmbed.EmbedTitle("Error occured!",null))
                .setColor(0xFF0000)
                .setDescription(errorMessage)
                .build();
        DEFAULT_LOG.error(errorMessage);
        if (webhookClient != null) {
            try {
                webhookClient.send(embed);
            } catch (RuntimeException e) {
                DEFAULT_LOG.error("Could not deliver the error webhook: {}", e.getMessage());
            }
        }
    }
}
