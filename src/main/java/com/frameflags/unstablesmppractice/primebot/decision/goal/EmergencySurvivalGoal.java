package com.frameflags.unstablesmppractice.primebot.decision.goal;

import com.frameflags.unstablesmppractice.primebot.decision.GoalContext;
import com.frameflags.unstablesmppractice.primebot.decision.GoalType;
import com.frameflags.unstablesmppractice.primebot.decision.TacticalGoal;
import com.frameflags.unstablesmppractice.primebot.decision.UtilityCurve;

public final class EmergencySurvivalGoal implements TacticalGoal {

    public static final double FALL_RAMP_START = 3.0;
    public static final double FALL_RAMP_END = 10.0;
    public static final double FIRE_RISK = 0.95;
    public static final double FIRE_HEALTH_RAMP = 0.70;
    public static final double THREAT_RAMP_START = 0.55;
    public static final double THREAT_RAMP_END = 0.95;
    public static final double NO_CLUTCH_FACTOR = 0.40;
    public static final double NO_TELEPORT_FACTOR = 0.55;
    public static final double TRADE_FULL_HP = 7.0;
    public static final double TRADE_ZERO_HP = 13.0;

    @Override
    public GoalType type() {
        return GoalType.EMERGENCY_SURVIVAL;
    }

    @Override
    public double evaluate(GoalContext context) {
        GoalContext.SelfFacts self = context.self();
        GoalContext.KitFacts kit = context.kit();
        GoalContext.ThreatFacts threat = context.threat();

        double fallRisk = UtilityCurve.ramp(self.fallDistance(), FALL_RAMP_START, FALL_RAMP_END)
            * (kit.hasClutch() ? 1.0 : NO_CLUTCH_FACTOR);
        double fireRisk = fireRisk(self);
        if (finishWindow(context)) {
            return UtilityCurve.clamp01(Math.max(fallRisk, fireRisk));
        }
        double severity = Math.max(threat.highestSeverity(), threat.projectileSeverity());
        double trade = kit.hasMeleeWeapon()
            ? UtilityCurve.inverseRamp(self.health(), TRADE_FULL_HP, TRADE_ZERO_HP)
            : 1.0;
        double threatRisk = UtilityCurve.ramp(severity, THREAT_RAMP_START, THREAT_RAMP_END)
            * (kit.hasTeleport() ? 1.0 : NO_TELEPORT_FACTOR) * trade;

        return UtilityCurve.clamp01(Math.max(Math.max(fallRisk, fireRisk), threatRisk));
    }

    private static boolean finishWindow(GoalContext context) {
        GoalContext.TargetFacts target = context.target();
        return target != null
            && target.health() <= SustainGoal.FINISH_TARGET_HEALTH
            && context.selfHealthFraction() >= SustainGoal.FINISH_SAFETY_FLOOR;
    }

    private static double fireRisk(GoalContext.SelfFacts self) {
        if (self.inLava()) return 0.95;
        if (!self.onFire() || self.inWater()) return 0.0;
        return 0.95 * UtilityCurve.ramp(1.0 - self.healthFraction(), 0.0, 0.70);
    }

    @Override
    public com.frameflags.unstablesmppractice.primebot.decision.GoalType type() {
        return GoalType.EMERGENCY_SURVIVAL;
    }
}
