package com.heart.coordinates;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CoordinateStore {

    private static final long RETENTION_MILLIS =
            5L * 60L * 60L * 1000L;

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Type LIST_TYPE =
            new TypeToken<ArrayList<CoordinateEntry>>() {}.getType();

    private static final List<CoordinateEntry> ENTRIES =
            new ArrayList<>();

    private static boolean pendingCapture = false;

    private CoordinateStore() {}

    private static Path file() {
        return MinecraftClient.getInstance()
                .runDirectory.toPath()
                .resolve("config")
                .resolve("heart-coordinate-tracker.json");
    }

    public static synchronized void loadAndPurge() {
        try {
            Path path = file();
            Files.createDirectories(path.getParent());

            if (Files.exists(path)) {
                List<CoordinateEntry> loaded =
                        GSON.fromJson(
                                Files.readString(path, StandardCharsets.UTF_8),
                                LIST_TYPE
                        );

                if (loaded != null) {
                    ENTRIES.addAll(loaded);
                }
            }

            purgeExpired();
            save();

        } catch (Exception e) {
            System.err.println(
                    "[Heart Coordinate Tracker] Load error: "
                            + e.getMessage()
            );
        }
    }

    public static synchronized void record(
            double x,
            double y,
            double z,
            long timestamp
    ) {
        purgeExpired();

        ENTRIES.add(
                0,
                new CoordinateEntry(x, y, z, timestamp)
        );

        save();

        System.out.println(
                "[Heart Coordinate Tracker] Saved: "
                        + x + ", " + y + ", " + z
        );
    }

    public static synchronized List<CoordinateEntry> getEntries() {
        purgeExpiredAndSave();
        return new ArrayList<>(ENTRIES);
    }

    public static synchronized void purgeExpiredAndSave() {
        int before = ENTRIES.size();

        purgeExpired();

        if (ENTRIES.size() != before) {
            save();
        }
    }

    public static synchronized void requestCaptureOnNextTick() {
        pendingCapture = true;
    }

    public static synchronized boolean consumePendingCapture() {
        boolean value = pendingCapture;
        pendingCapture = false;
        return value;
    }

    private static void purgeExpired() {
        long cutoff =
                System.currentTimeMillis() - RETENTION_MILLIS;

        ENTRIES.removeIf(
                entry -> entry.timestamp < cutoff
        );
    }

    private static void save() {
        try {
            Path path = file();

            Files.createDirectories(path.getParent());

            Files.writeString(
                    path,
                    GSON.toJson(ENTRIES),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            System.err.println(
                    "[Heart Coordinate Tracker] Save error: "
                            + e.getMessage()
            );
        }
    }
}
