package com.frameflags.unstablesmppractice.primebot.perception.filter;

import net.minecraft.util.math.Vec3d;

/**
 * Detects sudden discontinuous state transitions (teleportation, Ender Pearls, respawns).
 */
public final class DiscontinuityDetector {

    public static final double DEFAULT_DISPLACEMENT_THRESHOLD = 4.0;
    public static final double DEFAULT_MAX_VELOCITY = 10.0;

    private final double displacementThreshold;
    private final double maxVelocity;

    public DiscontinuityDetector() {
        this(DEFAULT_DISPLACEMENT_THRESHOLD, DEFAULT_MAX_VELOCITY);
    }

    public DiscontinuityDetector(double displacementThreshold, double maxVelocity) {
        this.displacementThreshold = displacementThreshold;
        this.maxVelocity = maxVelocity;
    }

    public boolean isDiscontinuous(Vec3d previousPos, Vec3d newPos) {
        if (previousPos == null || newPos == null) return true;

        if (Double.isNaN(newPos.x) || Double.isNaN(newPos.y) || Double.isNaN(newPos.z)
                || Double.isInfinite(newPos.x) || Double.isInfinite(newPos.y) || Double.isInfinite(newPos.z)) {
            return true;
        }

        double dx = newPos.x - previousPos.x;
        double dy = newPos.y - previousPos.y;
        double dz = newPos.z - previousPos.z;
        double distSq = dx * dx + dy * dy + dz * dz;

        return distSq > (displacementThreshold * displacementThreshold);
    }

    public boolean isVelocityAnomalous(Vec3d velocity) {
        if (velocity == null) return true;
        if (Double.isNaN(velocity.x) || Double.isNaN(velocity.y) || Double.isNaN(velocity.z)
                || Double.isInfinite(velocity.x) || Double.isInfinite(velocity.y) || Double.isInfinite(velocity.z)) {
            return true;
        }
        return velocity.lengthSquared() > (maxVelocity * maxVelocity);
    }

    public double getDisplacementThreshold() {
        return displacementThreshold;
    }

    public double getMaxVelocity() {
        return maxVelocity;
    }
}
