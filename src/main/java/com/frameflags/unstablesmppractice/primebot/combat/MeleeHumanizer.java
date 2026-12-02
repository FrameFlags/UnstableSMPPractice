package com.frameflags.unstablesmppractice.primebot.combat;

import com.frameflags.unstablesmppractice.primebot.actuation.RotationMath;
import com.frameflags.unstablesmppractice.primebot.tuning.HumanizationSettings;

import java.util.Objects;
import java.util.Random;

public final class MeleeHumanizer {

    public static final int TARGET_GRACE_TICKS = 4;

    private final HumanizationSettings settings;
    private final long seed;
    private final Random random;

    private int targetId = Integer.MIN_VALUE;
    private int reactionTicks;
    private int lostTicks;

    public MeleeHumanizer(HumanizationSettings settings, long seed) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.seed = seed;
        this.random = new Random(seed);
    }

    public HumanizationSettings settings() {
        return settings;
    }

    public boolean isPerfect() {
        return settings.isPerfect();
    }

    public void observeTarget(int entityId) {
        lostTicks = 0;
        if (entityId != targetId) {
            targetId = entityId;
            reactionTicks = settings.reactionDelayTicks();
        } else if (reactionTicks > 0) {
            reactionTicks--;
        }
    }

    public void targetLost() {
        if (targetId == Integer.MIN_VALUE) {
            return;
        }
        if (++lostTicks > TARGET_GRACE_TICKS) {
            clearTarget();
        }
    }

    public void clearTarget() {
        targetId = Integer.MIN_VALUE;
        reactionTicks = 0;
        lostTicks = 0;
    }

    public boolean reactionReady() {
        return reactionTicks <= 0;
    }

    public int reactionTicksRemaining() {
        return Math.max(0, reactionTicks);
    }

    public RotationMath.Rotation jitter(RotationMath.Rotation ideal) {
        Objects.requireNonNull(ideal, "ideal");
        double amount = settings.aimErrorDegrees();
        if (amount <= 0.0) {
            return ideal;
        }
        float yaw = ideal.yaw() + (float) ((random.nextDouble() * 2.0 - 1.0) * amount);
        float pitch = ideal.pitch() + (float) ((random.nextDouble() * 2.0 - 1.0) * amount);
        return new RotationMath.Rotation(yaw, pitch);
    }

    public boolean rollMiss() {
        return settings.missChance() > 0.0 && random.nextDouble() < settings.missChance();
    }

    public MeleeCadence cadence() {
        return MeleeCadence.sample(settings.cadenceJitter(), random);
    }

    public void reset() {
        random.setSeed(seed);
        clearTarget();
    }
}
