package me.dratii.handlers;

import me.dratii.data.schema.Data;

import static me.dratii.Globals.packageStore;

public class TrackerFileUpdateHandler {

    /**
     * Adds a package to the tracking list.
     *
     * @return {@code false} when the same owner already tracks this number/carrier pair
     */
    public static boolean updateFile(Data data) {
        return packageStore.add(data);
    }
}
