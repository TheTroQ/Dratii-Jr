package me.dratii.data;

import com.google.gson.Gson;
import me.dratii.data.schema.Carriers;
import me.dratii.data.schema.Data;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackageStoreTest {

    private final Gson gson = new Gson();

    @Test
    void missingFileLoadsAsEmpty(@TempDir Path dir) {
        PackageStore store = new PackageStore(dir.resolve("packages/packs.json"), gson);

        assertTrue(store.load().isEmpty());
    }

    @Test
    void addPersistsPackageAndRejectsDuplicate(@TempDir Path dir) {
        Path file = dir.resolve("packages/packs.json");
        PackageStore store = new PackageStore(file, gson);
        store.load();
        Data data = new Data("owner", "TBU", "123", Carriers.DPD, "Shoes");

        assertTrue(store.add(data));
        assertFalse(store.add(new Data("owner", "TBU", "123", Carriers.DPD, "Shoes again")));

        List<Data> reloaded = new PackageStore(file, gson).load();
        assertEquals(1, reloaded.size());
        assertEquals("Shoes", reloaded.getFirst().friendlyName);
    }

    @Test
    void removeActuallyDeletesThePackageFromDisk(@TempDir Path dir) {
        Path file = dir.resolve("packages/packs.json");
        PackageStore store = new PackageStore(file, gson);
        store.load();
        Data keep = new Data("owner", "TBU", "111", Carriers.InPost, "Keep");
        Data remove = new Data("owner", "TBU", "222", Carriers.PostNL, "Delivered");
        store.add(keep);
        store.add(remove);

        assertTrue(store.remove(remove));

        List<Data> reloaded = new PackageStore(file, gson).load();
        assertEquals(1, reloaded.size());
        assertEquals("111", reloaded.getFirst().number);
        assertFalse(store.remove(remove), "removing an unknown package must not fail silently");
    }

    @Test
    void addWithoutExplicitLoadKeepsExistingPackages(@TempDir Path dir) {
        Path file = dir.resolve("packages/packs.json");
        PackageStore first = new PackageStore(file, gson);
        first.load();
        first.add(new Data("owner", "TBU", "111", Carriers.InPost, "Existing"));

        // A fresh instance (e.g. after a restart) must not wipe the file on its first add.
        PackageStore second = new PackageStore(file, gson);
        assertTrue(second.add(new Data("owner", "TBU", "222", Carriers.DPD, "New")));

        assertEquals(2, new PackageStore(file, gson).load().size());
    }

    @Test
    void statusChangesArePersistedOnSave(@TempDir Path dir) {
        Path file = dir.resolve("packages/packs.json");
        PackageStore store = new PackageStore(file, gson);
        store.load();
        store.add(new Data("owner", "TBU", "123", Carriers.gls, "Gift"));

        store.all().getFirst().status = "DOSTARCZONA";
        store.save();

        assertEquals("DOSTARCZONA", new PackageStore(file, gson).load().getFirst().status);
    }
}
