package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class MeleeEngageGoal implements TacticalGoal {

    public static final double RANGE_FULL = 3.0;
    public static final double RANGE_ZERO = 24.0;
    public static final double UNSEEN_FACTOR = 0.35;
    public static final double UNSEEN_MAX_DISTANCE = 8.0;
    public static final double BLOCKING_FACTOR = 0.35;
    public static final double FINISH_START = 0.60;
    public static final double FINISH_FULL = 0.90;
    public static final double FINISH_BOOST = 0.50;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.MELEE_ENGAGE;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget() || !context.kit().hasMeleeWeapon()) return 0.0;
        GoalContext.TargetFacts target = context.target();

        double proximity = UtilityCurve.inverseRamp(target.distance(), RANGE_FULL, RANGE_ZERO);
        double awareness = target.visible()
            ? 1.0
            : (target.distance() <= UNSEEN_MAX_DISTANCE ? UNSEEN_FACTOR : 0.0);
        double blocking = target.blocking() ? BLOCKING_FACTOR : 1.0;
        double finish = 1.0 + FINISH_BOOST * UtilityCurve.ramp(
            1.0 - target.healthFraction(), FINISH_START, FINISH_FULL);

        return UtilityCurve.clamp01(proximity * awareness * blocking * finish);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.MELEE_ENGAGE;
    }
}
