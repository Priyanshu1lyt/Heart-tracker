package com.heart.coordinates;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Local JSON store: only x, y, z and timestamp. Entries expire after 5 hours. */
public final class CoordinateStore {
    public static final long RETENTION_MS = 5L * 60L * 60L * 1000L;
    private static final long DEDUPE_MS = 30_000L;
    private static final Logger LOG = LoggerFactory.getLogger("heart_coordinate_tracker");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<ArrayList<Entry>>() {}.getType();
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static Path file;

    public static final class Entry {
        public double x;
        public double y;
        public double z;
        public long time;
    }

    private CoordinateStore() {}

    private static Path file() {
        if (file == null) {
            file = FabricLoader.getInstance().getConfigDir().resolve("heart_coordinate_tracker.json");
        }
        return file;
    }

    public static boolean valid(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                && Math.abs(x) <= 30_000_000D && Math.abs(z) <= 30_000_000D && Math.abs(y) <= 4096D;
    }

    public static synchronized void load() {
        ENTRIES.clear();
        Path f = file();
        if (Files.isRegularFile(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                List<Entry> loaded = GSON.fromJson(r, LIST_TYPE);
                if (loaded != null) {
                    for (Entry e : loaded) {
                        if (e != null && valid(e.x, e.y, e.z)) {
                            ENTRIES.add(e);
                        }
                    }
                }
            } catch (IOException | RuntimeException ex) {
                LOG.warn("Could not read coordinate history, starting fresh", ex);
            }
            ENTRIES.sort((a, b) -> Long.compare(a.time, b.time));
        }
        pruneAndSave();
    }

    /** Adds a capture. Returns false if rejected (invalid or duplicate). */
    public static synchronized boolean add(double x, double y, double z) {
        if (!valid(x, y, z)) {
            return false;
        }
        x = round(x);
        y = round(y);
        z = round(z);
        long now = System.currentTimeMillis();
        if (!ENTRIES.isEmpty()) {
            Entry last = ENTRIES.get(ENTRIES.size() - 1);
            if (now - last.time < DEDUPE_MS && last.x == x && last.y == y && last.z == z) {
                return false;
            }
        }
        Entry e = new Entry();
        e.x = x;
        e.y = y;
        e.z = z;
        e.time = now;
        ENTRIES.add(e);
        prune();
        save();
        return true;
    }

    /** Newest first. */
    public static synchronized List<Entry> snapshot() {
        pruneAndSave();
        List<Entry> copy = new ArrayList<>(ENTRIES);
        Collections.reverse(copy);
        return copy;
    }

    public static synchronized void clear() {
        ENTRIES.clear();
        save();
    }

    public static synchronized void pruneAndSave() {
        if (prune()) {
            save();
        }
    }

    private static boolean prune() {
        long now = System.currentTimeMillis();
        return ENTRIES.removeIf(e -> e.time > now + 60_000L || now - e.time > RETENTION_MS);
    }

    private static double round(double v) {
        return Math.round(v * 1000D) / 1000D;
    }

    private static void save() {
        Path f = file();
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        try {
            Files.createDirectories(f.getParent());
            Files.writeString(tmp, GSON.toJson(ENTRIES, LIST_TYPE), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            LOG.warn("Could not save coordinate history", ex);
        }
    }
}
