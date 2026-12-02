package com.frameflags.unstablesmppractice.primebot.combat;

public record MeleeFootworkPlan(
    float forward,
    float strafe,
    boolean jump,
    boolean comboBreak,
    boolean wallGuard,
    boolean circling
) {
    public static final MeleeFootworkPlan IDLE =
        new MeleeFootworkPlan(0.0f, 0.0f, false, false, false, false);
}
