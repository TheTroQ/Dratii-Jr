package me.dratii.data;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import me.dratii.data.schema.Data;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Single, synchronised access point for the package list.
 *
 * <p>Every read/write goes through the same lock and writes are atomic (temp file + move),
 * so a tracking job and a slash-command handler can no longer overwrite each other's changes
 * or leave a half-written JSON file behind.</p>
 */
public final class PackageStore {
    private final Path file;
    private final Gson gson;
    private List<Data> cache = new ArrayList<>();
    private boolean loaded;

    public PackageStore(Path file, Gson gson) {
        this.file = file.toAbsolutePath();
        this.gson = gson;
    }

    /** Re-reads the file and replaces the in-memory cache. A missing file means an empty list. */
    public synchronized List<Data> load() {
        List<Data> loadedPackages = new ArrayList<>();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Data[] data = gson.fromJson(reader, Data[].class);
                if (data != null) {
                    loadedPackages.addAll(Arrays.asList(data));
                }
            } catch (IOException | JsonParseException e) {
                throw new IllegalStateException("Could not read " + file, e);
            }
        }
        cache = loadedPackages;
        loaded = true;
        return List.copyOf(cache);
    }

    /** Snapshot of the current cache; the elements themselves are shared state. */
    public synchronized List<Data> all() {
        ensureLoaded();
        return List.copyOf(cache);
    }

    /** Adds a package unless the same owner/number/carrier is already tracked. */
    public synchronized boolean add(Data data) {
        ensureLoaded();
        if (cache.contains(data)) {
            return false;
        }
        cache.add(data);
        save();
        return true;
    }

    public synchronized boolean remove(Data data) {
        ensureLoaded();
        boolean removed = cache.remove(data);
        if (removed) {
            save();
        }
        return removed;
    }

    /** Persists the current cache atomically. */
    public synchronized void save() {
        ensureLoaded();
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path temp = parent == null
                    ? Files.createTempFile("packs", ".tmp")
                    : Files.createTempFile(parent, "packs", ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                gson.toJson(cache, writer);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write " + file, e);
        }
    }

    private void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }
}
