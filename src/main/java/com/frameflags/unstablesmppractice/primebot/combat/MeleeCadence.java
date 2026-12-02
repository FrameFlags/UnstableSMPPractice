package com.frameflags.unstablesmppractice.primebot.combat;

import java.util.Objects;
import java.util.Random;

public record MeleeCadence(float attackAt,
                           float fullCharge,
                           float jumpCharge,
                           float guardSwingAt) {

    public static final MeleeCadence DEFAULT = new MeleeCadence(
            MeleeRhythm.ATTACK_AT,
            MeleeRhythm.FULL_CHARGE,
            MeleeRhythm.JUMP_CHARGE,
            MeleeRhythm.GUARD_SWING_AT);

    private static final float MIN_CHARGE = 0.05f;
    private static final float MAX_CHARGE = 1.0f;

    public MeleeCadence {
        if (!Float.isFinite(attackAt) || !Float.isFinite(fullCharge)
                || !Float.isFinite(jumpCharge) || !Float.isFinite(guardSwingAt)) {
            throw new IllegalArgumentException("cadence thresholds must be finite");
        }
        attackAt = clamp(attackAt);
        fullCharge = clamp(fullCharge);
        jumpCharge = clamp(jumpCharge);
        guardSwingAt = clamp(guardSwingAt);
    }

    public static MeleeCadence sample(double jitter, Random random) {
        Objects.requireNonNull(random, "random");
        if (jitter <= 0.0) {
            return DEFAULT;
        }
        double amount = Math.min(jitter, 0.5);
        return new MeleeCadence(
                jitter(MeleeRhythm.ATTACK_AT, amount, random),
                jitter(MeleeRhythm.FULL_CHARGE, amount, random),
                jitter(MeleeRhythm.JUMP_CHARGE, amount, random),
                jitter(MeleeRhythm.GUARD_SWING_AT, amount, random));
    }

    private static float jitter(float base, double amount, Random random) {
        double delta = (random.nextDouble() * 2.0 - 1.0) * amount;
        return (float) Math.max(MIN_CHARGE, Math.min(MAX_CHARGE, base + delta));
    }

    private static float clamp(float value) {
        return Math.max(MIN_CHARGE, Math.min(MAX_CHARGE, value));
    }
}
