package com.frameflags.unstablesmppractice.primebot.decision;

public final class ActionPlanner {

    private ActionPlanner() {}

    public static final double MAX_ESCAPE_THREAT_RANGE = 10.0;

    public static ActionPlan plan(GoalType goal, GoalContext context) {
        if (goal == null) return ActionPlan.IDLE;
        return switch (goal) {
            case IDLE -> ActionPlan.IDLE;
            case EMERGENCY_SURVIVAL -> new ActionPlan(goal, emergencyIntent(context), 0.0);
            case SUSTAIN -> new ActionPlan(goal, ActionIntent.CONSUME, 8.0);
            case MELEE_ENGAGE -> new ActionPlan(goal, ActionIntent.MELEE_APPROACH, 2.5);
            case PURSUIT -> new ActionPlan(goal, ActionIntent.MELEE_APPROACH, 2.5);
            case SHIELD_BREAK -> new ActionPlan(goal, ActionIntent.SHIELD_BREAK, 3.0);
            case RANGED_SUPPRESSION -> new ActionPlan(goal, ActionIntent.RANGED_POSITION, 12.0);
            case MACE_DIVE -> new ActionPlan(goal, ActionIntent.MACE_SETUP, 8.0);
            case EXPLOSIVE_ASSAULT -> new ActionPlan(goal, ActionIntent.EXPLOSIVE_SETUP, 4.0);
            case LOOT_ECONOMY -> new ActionPlan(goal, ActionIntent.LOOT, 0.0);
        };
    }

    private static ActionIntent emergencyIntent(GoalContext context) {
        if (context == null) return ActionIntent.CLUTCH;
        GoalContext.SelfFacts self = context.self();
        GoalContext.KitFacts kit = context.kit();
        boolean physicalDanger = self.inLava() || self.onFire() || self.fallDistance() > 3.0;
        if (kit.hasClutch() && physicalDanger) return ActionIntent.CLUTCH;
        boolean escapeFromDanger = physicalDanger && context.hasTarget();
        GoalContext.TargetFacts target = context.target();
        boolean threatClose = target != null && target.distance() <= 10.0;
        if (kit.hasTeleport() && (escapeFromDanger || threatClose)) return ActionIntent.ESCAPE_TELEPORT;
        return ActionIntent.CLUTCH;
    }
}
