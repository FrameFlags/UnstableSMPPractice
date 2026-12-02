package com.frameflags.unstablesmppractice.primebot.perception.filter;

import net.minecraft.util.math.Vec3d;

/**
 * Immutable state snapshot emitted by a {@link StateEstimator}.
 */
public record FilterState(
        Vec3d position,
        Vec3d velocity,
        double positionVariance,
        double velocityVariance,
        long lastUpdateTick,
        boolean valid
) {
    public static final FilterState UNINITIALIZED = new FilterState(
            Vec3d.ZERO, Vec3d.ZERO, Double.MAX_VALUE, Double.MAX_VALUE, 0L, false);
}
