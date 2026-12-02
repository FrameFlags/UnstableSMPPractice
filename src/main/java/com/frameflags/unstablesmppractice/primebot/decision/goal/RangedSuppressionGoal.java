package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class RangedSuppressionGoal implements TacticalGoal {

    public static final double BAND_A = 4.0;
    public static final double BAND_B = 7.0;
    public static final double BAND_C = 16.0;
    public static final double BAND_D = 24.0;
    public static final double UNSEEN_FACTOR = 0.25;
    public static final double UNSEEN_MAX_DISTANCE = 10.0;
    public static final double BLOCKING_FACTOR = 0.50;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.RANGED_SUPPRESSION;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget()
                || !context.kit().hasRangedWeapon()
                || !context.kit().hasRangedAmmo()) {
            return 0.0;
        }
        GoalContext.TargetFacts target = context.target();

        double band = UtilityCurve.trapezoid(target.distance(), BAND_A, BAND_B, BAND_C, BAND_D);
        double awareness = target.visible()
            ? 1.0
            : (target.distance() <= UNSEEN_MAX_DISTANCE ? UNSEEN_FACTOR : 0.0);
        double blocking = target.blocking() ? BLOCKING_FACTOR : 1.0;

        return UtilityCurve.clamp01(band * awareness * blocking);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.RANGED_SUPPRESSION;
    }
}
