package com.frameflags.unstablesmppractice.primebot.perception.filter;

import net.minecraft.util.math.Vec3d;

/**
 * Common contract for temporal state estimators filtering 3D position and velocity.
 */
public interface StateEstimator {

    void reset(Vec3d initialPosition, Vec3d initialVelocity, long tick);

    void predict(double dt);

    void update(Vec3d measuredPosition, long tick);

    FilterState getState();

    boolean isInitialized();
}
