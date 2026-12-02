package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class MaceDiveGoal implements TacticalGoal {

    public static final double BAND_A = 6.0;
    public static final double BAND_B = 10.0;
    public static final double BAND_C = 28.0;
    public static final double BAND_D = 40.0;
    public static final double GROUND_LIFT_RANGE = 7.0;
    public static final double GROUND_LIFT_FLOOR = 1.0;
    public static final double GROUND_LIFT_FULL = 3.0;
    public static final double NO_LIFT_FACTOR = 0.20;
    public static final double UNSEEN_FACTOR = 0.30;
    public static final double MID_USE_PENALTY = 0.70;
    public static final double BLOCKING_FACTOR = 0.35;

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.MACE_DIVE;
    }

    @Override
    public double evaluate(GoalContext context) {
        if (!context.hasTarget() || !context.kit().hasSmashWeapon()) return 0.0;
        GoalContext.TargetFacts target = context.target();

        boolean elytraLift = context.kit().hasElytra() && context.kit().hasFirework();
        boolean groundLift = context.kit().hasPropulsion()
                && context.self().onGround()
                && target.distance() <= GROUND_LIFT_RANGE;
        boolean canLift = context.self().gliding() || elytraLift || groundLift;
        double band = groundLift
                ? UtilityCurve.ramp(target.distance(), 1.0, 3.0)
                : UtilityCurve.trapezoid(target.distance(), 6.0, 10.0, 28.0, 40.0);
        double setup = canLift ? 1.0 : 0.20;
        double awareness = target.visible() ? 1.0 : 0.30;
        double midUse = target.usingItem() ? 0.70 : 1.0;
        double blocking = target.blocking() ? 0.35 : 1.0;

        return UtilityCurve.clamp01(band * setup * awareness * midUse * blocking);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.MACE_DIVE;
    }
}
