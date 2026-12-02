package com.frameflags.unstablesmppractice.primebot.combat;

public record MeleeFacts(
    boolean targetValid,
    double distance,
    double facingDot,
    float charge,
    boolean onGround,
    boolean falling,
    boolean targetVulnerable,
    boolean hasWeapon,
    boolean friendlyInCone,
    int jumpCooldownTicks,
    double targetArmor,
    int breachSlot,
    boolean targetVisible
) {
    public MeleeFacts {
        charge = Math.clamp(charge, 0.0f, 1.0f);
        if (jumpCooldownTicks < 0) jumpCooldownTicks = 0;
        targetArmor = Math.max(0.0, targetArmor);
    }

    public MeleeFacts(boolean targetValid, double distance, double facingDot, float charge,
                      boolean onGround, boolean falling, boolean targetVulnerable,
                      boolean hasWeapon, boolean friendlyInCone, int jumpCooldownTicks) {
        this(targetValid, distance, facingDot, charge, onGround, falling, targetVulnerable,
                hasWeapon, friendlyInCone, jumpCooldownTicks, 0.0, -1, true);
    }

    public static final double ATTACK_RANGE = 3.0;
    public static final double FACING_DOT = 0.95;

    public boolean inAttackRange() {
        return distance <= ATTACK_RANGE;
    }

    public boolean aimed() {
        return facingDot >= FACING_DOT;
    }
}
