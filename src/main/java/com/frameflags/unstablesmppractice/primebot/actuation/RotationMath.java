package com.frameflags.unstablesmppractice.primebot.actuation;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Pure mathematical utilities for player rotation, angular differences,
 * interpolation, and coordinate-to-angle translations.
 */
public final class RotationMath {

    public static final float MIN_PITCH = -90.0f;
    public static final float MAX_PITCH = 90.0f;

    private RotationMath() {}

    /**
     * Immutable representation of a 2D look angle (yaw, pitch).
     */
    public record Rotation(float yaw, float pitch) {
        public Rotation {
            yaw = normalizeYaw(yaw);
            pitch = clampPitch(pitch);
        }
    }

    /**
     * Normalizes a yaw angle into the standard Minecraft range {@code [-180.0, +180.0)}.
     */
    public static float normalizeYaw(float yaw) {
        float normalized = yaw % 360.0f;
        if (normalized >= 180.0f) {
            normalized -= 360.0f;
        } else if (normalized < -180.0f) {
            normalized += 360.0f;
        }
        return normalized;
    }

    /**
     * Clamps pitch into the physical Minecraft range {@code [-90.0, +90.0]}.
     */
    public static float clampPitch(float pitch) {
        return MathHelper.clamp(pitch, MIN_PITCH, MAX_PITCH);
    }

    /**
     * Calculates the shortest signed angular difference between two yaw angles.
     * Returns a value in {@code [-180.0, +180.0]}.
     */
    public static float angleDifference(float from, float to) {
        float diff = normalizeYaw(to) - normalizeYaw(from);
        return normalizeYaw(diff);
    }

    /**
     * Advances {@code current} angle toward {@code target} by at most {@code maxStep} degrees.
     */
    public static float stepAngle(float current, float target, float maxStep) {
        if (maxStep <= 0.0f) {
            return normalizeYaw(current);
        }
        float diff = angleDifference(current, target);
        if (Math.abs(diff) <= maxStep) {
            return normalizeYaw(target);
        }
        float step = Math.signum(diff) * maxStep;
        return normalizeYaw(current + step);
    }

    /**
     * Advances pitch toward target pitch, clamped to {@code [-90.0, +90.0]}.
     */
    public static float stepPitch(float currentPitch, float targetPitch, float maxStep) {
        float clampedCurrent = clampPitch(currentPitch);
        float clampedTarget = clampPitch(targetPitch);
        if (maxStep <= 0.0f) {
            return clampedCurrent;
        }
        float diff = clampedTarget - clampedCurrent;
        if (Math.abs(diff) <= maxStep) {
            return clampedTarget;
        }
        return clampPitch(clampedCurrent + Math.signum(diff) * maxStep);
    }

    /**
     * Calculates the exact (yaw, pitch) needed to look from {@code eyePos} toward {@code targetPos}.
     */
    public static Rotation lookAt(Vec3d eyePos, Vec3d targetPos) {
        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;

        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

        float pitch;
        if (horizontalDistance < 1e-6) {
            pitch = dy > 0 ? MIN_PITCH : MAX_PITCH;
        } else {
            pitch = (float) Math.toDegrees(-Math.atan2(dy, horizontalDistance));
        }

        return new Rotation(yaw, pitch);
    }

    /**
     * Converts a (yaw, pitch) angle pair into a normalized 3D forward direction vector.
     */
    public static Vec3d toDirectionVector(float yaw, float pitch) {
        float yawRad = (float) Math.toRadians(yaw);
        float pitchRad = (float) Math.toRadians(-pitch);

        double x = -Math.sin(yawRad) * Math.cos(pitchRad);
        double y = Math.sin(pitchRad);
        double z = Math.cos(yawRad) * Math.cos(pitchRad);

        return new Vec3d(x, y, z).normalize();
    }
}
