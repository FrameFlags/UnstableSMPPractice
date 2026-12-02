package com.frameflags.unstablesmppractice.primebot.combat;

public record MeleePlan(
    float forward,
    boolean sprint,
    boolean jump,
    boolean attack,
    boolean critExpected,
    boolean friendlySuppressed
) {
    public static final MeleePlan IDLE = new MeleePlan(0.0f, false, false, false, false, false);
}
