package me.dratii.discord;

import me.dratii.data.schema.Carriers;
import me.dratii.data.schema.Data;
import me.dratii.handlers.TrackerFileUpdateHandler;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static me.dratii.Globals.packageStore;

public class Listeners extends ListenerAdapter {

    private static final String REMOVE_PREFIX = "remove|";
    private static final int BUTTONS_PER_ROW = 5;
    private static final int MAX_BUTTONS = BUTTONS_PER_ROW * 5;

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        switch (event.getName()) {
            case "addpackage" -> addPackage(event);
            case "removepackage" -> showRemoveButtons(event);
            default -> {
            }
        }
    }

    private void addPackage(SlashCommandInteractionEvent event) {
        String number = option(event, "packagenumber");
        String name = option(event, "name");
        Carriers carrier = getCarrier(option(event, "carrier"));
        if (number == null || number.isBlank() || name == null || name.isBlank() || carrier == null) {
            event.reply("Package number, carrier and name are required.").setEphemeral(true).queue();
            return;
        }

        event.deferReply(false).queue();
        try {
            boolean added = TrackerFileUpdateHandler.updateFile(
                    new Data(event.getUser().getId(), "TBU", number.trim(), carrier, name.trim()));
            event.getHook().editOriginal(added
                    ? "Paczka dodana!"
                    : "Ta paczka jest już śledzona.").queue();
        } catch (Exception e) {
            event.getHook().editOriginal("Nie udało się dodać paczki: " + e.getMessage()).queue();
        }
    }

    private void showRemoveButtons(SlashCommandInteractionEvent event) {
        event.deferReply(true).queue();
        String owner = event.getUser().getId();
        List<Data> owned;
        try {
            owned = packageStore.load().stream()
                    .filter(data -> Objects.equals(owner, data.owner))
                    .toList();
        } catch (Exception e) {
            event.getHook().editOriginal("Nie udało się odczytać paczek: " + e.getMessage()).queue();
            return;
        }

        if (owned.isEmpty()) {
            event.getHook().editOriginal("Nie znaleziono paczek!").queue();
            return;
        }

        List<Button> buttons = owned.stream()
                .limit(MAX_BUTTONS)
                .map(data -> Button.primary(buttonId(data), label(data)))
                .toList();
        List<ActionRow> rows = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i += BUTTONS_PER_ROW) {
            rows.add(ActionRow.of(buttons.subList(i, Math.min(i + BUTTONS_PER_ROW, buttons.size()))));
        }

        event.getHook().editOriginal("Click the button to remove the package.")
                .setComponents(rows)
                .queue();
        event.getHook().deleteOriginal().queueAfter(20, TimeUnit.SECONDS);
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        String id = event.getComponentId();
        if (!id.startsWith(REMOVE_PREFIX)) {
            return;
        }

        String[] parts = id.split("\\|", 4);
        if (parts.length != 4) {
            return;
        }

        String owner = parts[1];
        if (!owner.equals(event.getUser().getId())) {
            event.reply("You can only remove your own packages.").setEphemeral(true).queue();
            return;
        }

        Carriers carrier;
        try {
            carrier = Carriers.valueOf(parts[2]);
        } catch (IllegalArgumentException e) {
            return;
        }

        event.deferReply(true).queue();
        String number = parts[3];
        try {
            Data target = packageStore.load().stream()
                    .filter(data -> Objects.equals(owner, data.owner)
                            && Objects.equals(number, data.number)
                            && data.carrier == carrier)
                    .findFirst()
                    .orElse(null);
            if (target == null) {
                event.getHook().editOriginal("Ta paczka nie jest już śledzona.").queue();
                return;
            }
            packageStore.remove(target);
            event.getHook().editOriginal("Package removed").queue();
        } catch (Exception e) {
            event.getHook().editOriginal("Nie udało się usunąć paczki: " + e.getMessage()).queue();
        }
    }

    private static String buttonId(Data data) {
        return REMOVE_PREFIX + data.owner + "|" + data.carrier + "|" + data.number;
    }

    private static String label(Data data) {
        String label = data.friendlyName == null || data.friendlyName.isBlank()
                ? data.number
                : data.friendlyName;
        return label.length() > 80 ? label.substring(0, 80) : label;
    }

    private static String option(SlashCommandInteractionEvent event, String name) {
        OptionMapping option = event.getOption(name);
        return option == null ? null : option.getAsString();
    }

    private Carriers getCarrier(String carrier) {
        if (carrier == null) {
            return null;
        }
        try {
            return Carriers.valueOf(carrier);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
