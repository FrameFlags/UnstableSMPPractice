package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class PursuitGoal implements TacticalGoal {

    public static final double BAND_A = 6.0;
    public static final double BAND_B = 10.0;
    public static final double BAND_C = 48.0;
    public static final double BAND_D = 64.0;
    public static final double UNSEEN_FULL_BAND = 8.0;
    public static final double UNSEEN_FACTOR = 0.65;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.PURSUIT;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget()) return 0.0;
        GoalContext.TargetFacts target = context.target();

        boolean remembered = !target.visible() && target.distance() > UNSEEN_FULL_BAND;
        double band = remembered
            ? 1.0
            : UtilityCurve.trapezoid(target.distance(), BAND_A, BAND_B, BAND_C, BAND_D);
        double awareness = target.visible() ? 1.0 : UNSEEN_FACTOR;

        return UtilityCurve.clamp01(band * awareness);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.PURSUIT;
    }
}
