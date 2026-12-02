package com.frameflags.unstablesmppractice.primebot.combat;

public record MeleeFootworkFacts(
    double distance,
    boolean targetBlocking,
    boolean onGround,
    int hurtTicks,
    boolean wallBehind,
    boolean wallLeft,
    boolean wallRight,
    boolean ceilingBlocked,
    int phaseTicks,
    float rhythmForward
) {
    public MeleeFootworkFacts {
        if (distance < 0.0) distance = 0.0;
        if (hurtTicks < 0) hurtTicks = 0;
        if (phaseTicks < 0) phaseTicks = 0;
        rhythmForward = Math.clamp(rhythmForward, -1.0f, 1.0f);
    }
}
