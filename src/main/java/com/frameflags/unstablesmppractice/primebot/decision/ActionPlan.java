package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.Locale;

public record ActionPlan(GoalType goal, ActionIntent intent, double desiredRange) {

    public static final ActionPlan IDLE = new ActionPlan(GoalType.IDLE, ActionIntent.IDLE, 0.0);

    public ActionPlan {
        goal = goal == null ? GoalType.IDLE : goal;
        intent = intent == null ? ActionIntent.IDLE : intent;
        desiredRange = Double.isFinite(desiredRange) && desiredRange > 0.0 ? desiredRange : 0.0;
    }

    public boolean isIdle() {
        return goal == GoalType.IDLE;
    }

    public String describe() {
        return goal.name() + " -> " + intent.name()
            + (desiredRange > 0.0 ? String.format(Locale.ROOT, " @%.1f", desiredRange) : "");
    }
}
