package me.dratii.handlers;

import me.dratii.data.schema.Data;

import static me.dratii.Globals.packageStore;

public class RemovePackageHandler {

    /** Removes a package from the in-memory list and persists the change. */
    public static void removePackage(Data packToRemove) {
        packageStore.remove(packToRemove);
    }
}
