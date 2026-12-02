package com.frameflags.unstablesmppractice.primebot.actuation;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.PlayerInput;

import java.util.Objects;

public final class MovementInputState {

    private MovementIntent intent = MovementIntent.NONE;
    private boolean oneShotJump;
    private boolean oneShotDescend;

    public MovementInputState() {}

    public void setIntent(MovementIntent intent) {
        this.intent = Objects.requireNonNull(intent, "intent");
    }

    public MovementIntent getIntent() {
        return intent;
    }

    public void requestJump() {
        this.oneShotJump = true;
    }

    public boolean hasOneShotJump() {
        return oneShotJump;
    }

    public void cancelJump() {
        this.oneShotJump = false;
    }

    public void requestDescend() {
        this.oneShotDescend = true;
    }

    public boolean hasOneShotDescend() {
        return oneShotDescend;
    }

    public void reset() {
        this.intent = MovementIntent.NONE;
        this.oneShotJump = false;
        this.oneShotDescend = false;
    }

    public net.minecraft.util.PlayerInput toPlayerInput() {
        return toPlayerInput(intent.jump() || oneShotJump);
    }

    private net.minecraft.util.PlayerInput toPlayerInput(boolean jump) {
        boolean forward = intent.forward() > 1e-4f;
        boolean backward = intent.forward() < -1e-4f;
        boolean left = intent.strafe() > 1e-4f;
        boolean right = intent.strafe() < -1e-4f;
        boolean sneak = intent.sneak();
        boolean sprint = intent.sprint();

        return new net.minecraft.util.PlayerInput(forward, backward, left, right, jump, sneak, sprint);
    }

    public void applyTo(ServerPlayerEntity player) {
        if (player == null || player.isRemoved()) return;

        player.forwardSpeed = intent.forward();
        player.sidewaysSpeed = intent.strafe();

        boolean shouldJump = jumpInput(intent.jump(), oneShotJump,
                player.isTouchingWater(), oneShotDescend);
        player.setJumping(shouldJump);

        if (player.isSprinting() != intent.sprint()) {
            player.setSprinting(intent.sprint());
        }
        if (player.isSneaking() != intent.sneak()) {
            player.setSneaking(intent.sneak());
        }

        player.setPlayerInput(toPlayerInput());

        this.oneShotJump = false;
        this.oneShotDescend = false;
    }

    static boolean jumpInput(boolean intentJump, boolean oneShotJump,
                             boolean inWater, boolean descend) {
        if (inWater && descend) return false;
        return intentJump || oneShotJump || inWater;
    }
}
