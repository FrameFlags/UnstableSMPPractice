package com.frameflags.unstablesmppractice.primebot.actuation;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.Objects;

public final class RotationActuator {

    private float currentYaw;
    private float currentPitch;
    private float targetYaw;
    private float targetPitch;

    private RotationConstraints constraints = RotationConstraints.INSTANT;

    public RotationActuator() {}

    public RotationActuator(float initialYaw, float initialPitch) {
        snapTo(initialYaw, initialPitch);
    }

    public void snapTo(float yaw, float pitch) {
        float normalizedYaw = RotationMath.normalizeYaw(yaw);
        float clampedPitch = RotationMath.clampPitch(pitch);
        this.currentYaw = normalizedYaw;
        this.currentPitch = clampedPitch;
        this.targetYaw = normalizedYaw;
        this.targetPitch = clampedPitch;
    }

    public void setTarget(float yaw, float pitch) {
        this.targetYaw = RotationMath.normalizeYaw(yaw);
        this.targetPitch = RotationMath.clampPitch(pitch);
    }

    public void setTargetLookAt(Vec3d eyePos, Vec3d targetPos) {
        RotationMath.Rotation rot = RotationMath.lookAt(eyePos, targetPos);
        setTarget(rot.yaw(), rot.pitch());
    }

    public void snapLookAt(Vec3d eyePos, Vec3d targetPos) {
        RotationMath.Rotation rot = RotationMath.lookAt(eyePos, targetPos);
        snapTo(rot.yaw(), rot.pitch());
    }

    public void setConstraints(RotationConstraints constraints) {
        this.constraints = Objects.requireNonNull(constraints, "constraints");
    }

    public RotationConstraints getConstraints() {
        return constraints;
    }

    public float getYaw() {
        return currentYaw;
    }

    public float getPitch() {
        return currentPitch;
    }

    public float getTargetYaw() {
        return targetYaw;
    }

    public float getTargetPitch() {
        return targetPitch;
    }

    public boolean isAtTarget(float tolerance) {
        float yawDiff = Math.abs(RotationMath.angleDifference(currentYaw, targetYaw));
        float pitchDiff = Math.abs(targetPitch - currentPitch);
        return yawDiff <= tolerance && pitchDiff <= tolerance;
    }

    public void applyTo(net.minecraft.server.network.ServerPlayerEntity player) {
        if (player == null || player.isRemoved()) return;

        if (constraints.isInstant()) {
            this.currentYaw = targetYaw;
            this.currentPitch = targetPitch;
        } else {
            this.currentYaw = RotationMath.stepAngle(currentYaw, targetYaw, constraints.maxYawSpeed());
            this.currentPitch = RotationMath.stepPitch(currentPitch, targetPitch, constraints.maxPitchSpeed());
        }

        player.setYaw(currentYaw);
        player.setPitch(currentPitch);
        player.setHeadYaw(currentYaw);
        player.setBodyYaw(currentYaw);
    }
}
