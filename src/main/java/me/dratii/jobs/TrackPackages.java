package me.dratii.jobs;

import me.dratii.data.schema.Carriers;
import me.dratii.data.schema.Data;
import me.dratii.data.schema.Statuses;
import me.dratii.data.tracking.cainiao.CainiaoInfo;
import me.dratii.data.tracking.cainiao.LatestTrace;
import me.dratii.data.tracking.dpd.DPDInfo;
import me.dratii.data.tracking.dpd.DPDStatuses;
import me.dratii.data.tracking.gls.GLSData;
import me.dratii.data.tracking.gls.GLSstatuses;
import me.dratii.data.tracking.inPost.InPostInfo;
import me.dratii.data.tracking.inPost.InPostStatuses;
import me.dratii.data.tracking.postNL.Data__1;
import me.dratii.data.tracking.postNL.Event;
import me.dratii.data.tracking.postNL.Item;
import me.dratii.data.tracking.postNL.PostNLStatuses;
import me.dratii.data.tracking.yuntrack.LastTrackEvent;
import me.dratii.data.tracking.yuntrack.YunTrackInfo;
import me.dratii.data.tracking.yuntrack.YunTrackStatuses;
import me.dratii.handlers.EmbedHandler;
import me.dratii.handlers.RemovePackageHandler;
import me.dratii.tracking.Cainiao;
import me.dratii.tracking.DPD;
import me.dratii.tracking.GLS;
import me.dratii.tracking.InPost;
import me.dratii.tracking.PostNL;
import me.dratii.tracking.YunTrack;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

import static me.dratii.Globals.czas;
import static me.dratii.Globals.packageStore;
import static me.dratii.handlers.ErrorHandler.sendError;

public class TrackPackages {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public void inpost(Data data) {
        InPostInfo dane = InPost.getTrackingInfo(data.number);
        if (dane == null || dane.tracking_details() == null || dane.tracking_details().length == 0
                || dane.status() == null || dane.tracking_details()[0] == null) {
            return;
        }

        Statuses status = InPostStatuses.Status.getOrDefault(dane.status(), Statuses.UNKNOWN);
        String newStatus = status.getName();
        if (newStatus.equals(data.status)) {
            return;
        }

        String newTime = formatIsoTime(dane.tracking_details()[0].datetime());
        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.InPost, data.number,
                status.getEmoji() + " " + newStatus, newTime, null, data.friendlyName).build(), data.owner);
        data.status = newStatus;
        persist(data, status);
    }

    public void cainiao(Data data) {
        CainiaoInfo dane = Cainiao.getTrackingInfo(data.number);
        if (dane == null || dane.latestTrace() == null) {
            return;
        }

        LatestTrace trace = dane.latestTrace();
        String newStatus = trace.getDesc();
        if (newStatus == null || newStatus.equals(data.status)) {
            return;
        }

        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.Cainiao, data.number, newStatus,
                dane.time(), dane.status(), data.friendlyName).build(), data.owner);
        data.status = newStatus;
        saveData();
    }

    public void PostNL(Data data) {
        me.dratii.data.tracking.postNL.Data dane = PostNL.getTrackingInfo(data.number);
        Event event = Optional.ofNullable(dane)
                .map(me.dratii.data.tracking.postNL.Data::getData)
                .map(Data__1::getItems)
                .filter(items -> !items.isEmpty())
                .map(List::getFirst)
                .map(Item::getEvents)
                .filter(events -> !events.isEmpty())
                .map(List::getFirst)
                .orElse(null);
        if (event == null || event.getStatusDescription() == null) {
            return;
        }

        String newStatus = event.getStatusDescription();
        if (newStatus.equals(data.status)) {
            return;
        }

        Statuses status = PostNLStatuses.Status.getOrDefault(event.getCategory(), Statuses.UNKNOWN);
        String category = event.getCategory() == null ? newStatus : event.getCategory();
        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.PostNL, data.number, newStatus,
                formatPostNlTime(event.getDatetimeLocal()), status.getEmoji() + " " + category,
                data.friendlyName).build(), data.owner);
        data.status = newStatus;
        persist(data, status);
    }

    public void DPD(Data data) {
        DPDInfo info = DPD.getTrackingInfo(data.number);
        if (info == null || info.status() == null) {
            return;
        }

        String newStatus = info.status();
        if (newStatus.equals(data.status)) {
            return;
        }

        Statuses status = DPDStatuses.Status.getOrDefault(newStatus, Statuses.UNKNOWN);
        String date = (info.date() == null ? "" : info.date()) + " " + (info.time() == null ? "" : info.time());
        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.DPD, data.number,
                status.getEmoji() + " " + newStatus, date.trim(), null, data.friendlyName).build(), data.owner);
        data.status = newStatus;
        persist(data, status);
    }

    public void GLS(Data data) {
        GLSData info = GLS.getTrackingInfo(data.number);
        if (info == null || info.Event() == null || info.status() == null) {
            return;
        }

        String newStatus = info.Event();
        if (newStatus.equals(data.status)) {
            return;
        }

        Statuses status = GLSstatuses.Status.getOrDefault(info.status(), Statuses.UNKNOWN);
        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.gls, data.number,
                status.getEmoji() + " " + newStatus, info.Date(), null, data.friendlyName).build(), data.owner);
        data.status = newStatus;
        persist(data, status);
    }

    public void YunTrack(Data data) {
        YunTrackInfo info = YunTrack.getTrackingInfo(data.number);
        if (info == null || info.lastTrackEvent() == null) {
            return;
        }

        LastTrackEvent event = info.lastTrackEvent();
        String newStatus = event.getProcessContent();
        if (newStatus == null || newStatus.equals(data.status)) {
            return;
        }

        Statuses status = YunTrackStatuses.Status.getOrDefault(event.getTrackingStatus(), Statuses.UNKNOWN);
        EmbedHandler.SendEmbed(EmbedHandler.TrackingEmbed(Carriers.yuntrack, data.number,
                status.getEmoji() + " " + newStatus, event.getProcessDate(), null, data.friendlyName).build(), data.owner);
        data.status = newStatus;
        persist(data, status);
    }

    /** Saves the status change, and drops the package in the same write when it was delivered. */
    private void persist(Data data, Statuses status) {
        if (status == Statuses.DELIVERED) {
            RemovePackageHandler.removePackage(data);
        } else {
            saveData();
        }
    }

    private void saveData() {
        try {
            packageStore.save();
        } catch (RuntimeException e) {
            sendError("Could not save packages: " + e.getMessage());
        }
    }

    private static String formatIsoTime(String datetime) {
        if (datetime == null) {
            return "";
        }
        String[] parts = datetime.split("T", 2);
        return parts.length == 2 ? parts[0] + " " + parts[1] : parts[0];
    }

    private static String formatPostNlTime(String datetimeLocal) {
        if (datetimeLocal == null) {
            return "";
        }
        try {
            LocalDateTime parsed = LocalDateTime.parse(datetimeLocal, czas);
            return parsed.format(DATE_FORMAT) + " " + parsed.format(TIME_FORMAT);
        } catch (DateTimeParseException e) {
            return datetimeLocal;
        }
    }
}
