package com.frameflags.unstablesmppractice.primebot.combat;

public final class MeleeFootworkSolver {

    private MeleeFootworkSolver() {}

    public static MeleeFootworkPlan solve(MeleeFootworkFacts facts) {
        if (facts == null) return MeleeFootworkPlan.IDLE;

        float forward = facts.rhythmForward();
        float strafe = 0.0f;
        boolean jump = false;
        boolean comboBreak = false;
        boolean wallGuard = false;
        boolean circling = false;

        boolean left = ((facts.phaseTicks() / MeleeFootwork.STRAFE_PERIOD) & 1) == 0;

        if (facts.hurtTicks() > 0 && facts.distance() <= MeleeFootwork.COMBO_BREAK_RANGE) {
            comboBreak = true;
            forward = -MeleeFootwork.RETREAT_INPUT;
            strafe = left ? MeleeFootwork.COMBO_STRAFE : -MeleeFootwork.COMBO_STRAFE;
            jump = facts.onGround() && !facts.ceilingBlocked();
        } else if (!facts.targetBlocking()
                && facts.distance() >= MeleeFootwork.ORBIT_MIN
                && facts.distance() <= MeleeFootwork.ORBIT_MAX) {
            strafe = left ? MeleeFootwork.CIRCLE_INPUT : -MeleeFootwork.CIRCLE_INPUT;
            circling = true;
        }

        if (strafe != 0.0f) {
            if (facts.wallLeft() && facts.wallRight()) {
                strafe = 0.0f;
                wallGuard = true;
            } else if (facts.wallLeft() && strafe > 0.0f) {
                strafe = -strafe;
                wallGuard = true;
            } else if (facts.wallRight() && strafe < 0.0f) {
                strafe = -strafe;
                wallGuard = true;
            }
        }
        if (forward < 0.0f && facts.wallBehind()) {
            forward = 0.0f;
            wallGuard = true;
        }

        return new MeleeFootworkPlan(forward, strafe, jump, comboBreak, wallGuard, circling);
    }
}
