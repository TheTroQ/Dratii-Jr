package me.dratii.jobs;

import me.dratii.data.schema.Data;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

import java.time.Duration;
import java.util.List;

import static me.dratii.Globals.packageStore;
import static me.dratii.handlers.ErrorHandler.sendError;

@DisallowConcurrentExecution
public class UpdatePackages implements Job {

    private static final Duration REQUEST_DELAY =
            Duration.ofSeconds(Long.getLong("tracker.requestDelaySeconds", 60L));

    private final TrackPackages trackPackages = new TrackPackages();

    public List<Data> loadData() {
        return packageStore.load();
    }

    @Override
    public void execute(JobExecutionContext context) {
        List<Data> packages;
        try {
            packages = loadData();
        } catch (RuntimeException e) {
            sendError("Could not read the package list: " + e.getMessage());
            return;
        }
        for (int i = 0; i < packages.size(); i++) {
            if (i > 0) {
                sleepBetweenRequests();
            }
            Data dane = packages.get(i);
            try {
                track(dane);
            } catch (Exception e) {
                // One broken carrier/response must not stop the remaining packages.
                sendError("Tracking " + dane.carrier + " " + dane.number + " failed: " + e);
            }
        }
    }

    private void track(Data dane) {
        switch (dane.carrier) {
            case PostNL -> trackPackages.PostNL(dane);
            case InPost -> trackPackages.inpost(dane);
            case Cainiao -> trackPackages.cainiao(dane);
            case DPD -> trackPackages.DPD(dane);
            case gls -> trackPackages.GLS(dane);
            case yuntrack -> trackPackages.YunTrack(dane);
            case null, default -> sendError("Unknown carrier: " + dane.carrier);
        }
    }

    private void sleepBetweenRequests() {
        try {
            Thread.sleep(REQUEST_DELAY.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
