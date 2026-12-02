package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class ShieldBreakGoal implements TacticalGoal {

    public static final double RANGE_FULL = 1.5;
    public static final double RANGE_ZERO = 4.5;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.SHIELD_BREAK;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget()) return 0.0;
        GoalContext.KitFacts kit = context.kit();
        if (!kit.hasShieldBreak() || !kit.hasMeleeWeapon()) return 0.0;
        GoalContext.TargetFacts target = context.target();
        if (!target.blocking()) return 0.0;

        return UtilityCurve.inverseRamp(target.distance(), RANGE_FULL, RANGE_ZERO);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.SHIELD_BREAK;
    }
}
