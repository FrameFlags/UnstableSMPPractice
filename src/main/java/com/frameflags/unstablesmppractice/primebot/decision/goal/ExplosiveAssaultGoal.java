package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class ExplosiveAssaultGoal implements TacticalGoal {

    public static final double RANGE_FULL = 4.0;
    public static final double RANGE_ZERO = 7.0;
    public static final double LOW_HP_FRACTION = 0.35;
    public static final double LOW_HP_FACTOR = 0.25;
    public static final double UNSEEN_FACTOR = 0.20;
    public static final double EXPLOSIVE_PREFERENCE = 1.0;
    public static final double AREA_DENIAL_PREFERENCE = 0.55;
    public static final float TRADE_TARGET_HEALTH = 8.0f;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.EXPLOSIVE_ASSAULT;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget()) return 0.0;
        if (!context.kit().hasExplosive() && !context.kit().hasAreaDenial()) return 0.0;
        GoalContext.TargetFacts target = context.target();

        double proximity = UtilityCurve.inverseRamp(target.distance(), RANGE_FULL, RANGE_ZERO);
        boolean totemTrade = context.kit().hasDeathProtection()
            && target.health() <= TRADE_TARGET_HEALTH;
        double selfPreservation = context.selfHealthFraction() >= 0.35 || totemTrade
            ? 1.0
            : 0.25;
        double awareness = target.visible() ? 1.0 : 0.20;
        double preference = context.kit().hasExplosive()
            ? 1.0
            : 0.55;

        return UtilityCurve.clamp01(proximity * selfPreservation * awareness * preference);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.EXPLOSIVE_ASSAULT;
    }
}
