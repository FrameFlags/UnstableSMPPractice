package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class SustainGoal implements TacticalGoal {

    public static final double HEALTH_NEED_START = 0.20;
    public static final double HEALTH_NEED_FULL = 0.55;
    public static final double CRITICAL_PUSH_START = 0.55;
    public static final double CRITICAL_PUSH_FULL = 0.85;
    public static final double HUNGER_START = 14.0;
    public static final double HUNGER_FULL = 6.0;
    public static final double HUNGER_WEIGHT = 0.80;
    public static final double NO_HEAL_FACTOR = 0.30;
    public static final double SAFETY_START = 2.0;
    public static final double SAFETY_FULL = 8.0;
    public static final float FINISH_TARGET_HEALTH = 8.0f;
    public static final double FINISH_SAFETY_FLOOR = 0.35;
    public static final double FINISH_DISCOUNT = 0.60;
    public static final double CRITICAL_PUSH_START = 0.55;
    public static final double CRITICAL_PUSH_FULL = 0.85;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.SUSTAIN;
    }

    @Override
    public double evaluate(GoalContext context) {
        GoalContext.KitFacts kit = context.kit();
        double itemFactor = kit.hasHealItem()
            ? 1.0
            : (kit.hasBuffItem() ? 0.30 : 0.0);
        if (itemFactor <= 0.0) return 0.0;

        double missing = 1.0 - context.selfHealthFraction();
        double healthNeed = Math.max(
            com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve.ramp(missing, 0.20, 0.55),
            com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve.ramp(missing, 0.55, 0.85));
        double hungerNeed = com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve.ramp(
            14.0 - context.self().foodLevel(), 0.0, 14.0 - 6.0)
            * 0.80;

        double safety = 1.0;
        if (context.hasTarget()) {
            safety = com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve.ramp(
                context.target().distance(), 2.0, 8.0);
        }

        double need = Math.max(healthNeed, hungerNeed * safety);

        if (context.hasTarget()
                && context.target().health() <= 8.0f
                && context.selfHealthFraction() >= 0.35) {
            need *= 0.60;
        }

        return com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve.clamp01(need * itemFactor);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return com.frameflags.unstablesmppractice.primebot.decision.GoalType.SUSTAIN;
    }
}
