package com.heart.coordinates;

public final class CoordinateEntry {

    public double x;
    public double y;
    public double z;
    public long timestamp;

    public CoordinateEntry(
            double x,
            double y,
            double z,
            long timestamp
    ) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.timestamp = timestamp;
    }
}
