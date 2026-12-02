package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class LootEconomyGoal implements TacticalGoal {

    public static final double LOOT_SCORE = 0.60;
    public static final double MAX_THREAT_SEVERITY = 0.50;
    public static final double SAFE_TARGET_DISTANCE_START = 24.0;
    public static final double SAFE_TARGET_DISTANCE_END = 40.0;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.LOOT_ECONOMY;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (context.world().nearbyItemEntities() <= 0) return 0.0;
        GoalContext.ThreatFacts threat = context.threat();
        if (threat.highestSeverity() >= 0.50) return 0.0;
        if (threat.hostileCountWithin16() > 0) return 0.0;

        double distanceFactor = 1.0;
        if (context.hasTarget()) {
            distanceFactor = UtilityCurve.ramp(
                context.target().distance(), 24.0, 40.0);
        }

        return UtilityCurve.clamp01(LOOT_SCORE * distanceFactor);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.LOOT_ECONOMY;
    }
}
