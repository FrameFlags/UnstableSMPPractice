package com.frameflags.unstablesmppractice.primebot.perception.spatial;

import net.minecraft.util.math.Vec3d;

/**
 * Pure mathematical utilities for spatial distance calculations.
 */
public final class DistanceMath {

    private DistanceMath() {}

    public static double euclidean(Vec3d a, Vec3d b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double dz = b.z - a.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static double squared(Vec3d a, Vec3d b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double dz = b.z - a.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public static double horizontal(Vec3d a, Vec3d b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static double horizontalSquared(Vec3d a, Vec3d b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        return dx * dx + dz * dz;
    }

    public static double verticalDifference(Vec3d a, Vec3d b) {
        if (a == null || b == null) return 0.0;
        return b.y - a.y;
    }

    public static double verticalDistance(Vec3d a, Vec3d b) {
        if (a == null || b == null) return Double.MAX_VALUE;
        return Math.abs(b.y - a.y);
    }

    public static double distance3D(Vec3d a, Vec3d b) {
        return euclidean(a, b);
    }

    public static double squaredDistance3D(Vec3d a, Vec3d b) {
        return squared(a, b);
    }

    public static double horizontalDistance(Vec3d a, Vec3d b) {
        return horizontal(a, b);
    }
}
