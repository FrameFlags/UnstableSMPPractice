package com.frameflags.unstablesmppractice.primebot.decision;

public interface TacticalGoal {

    GoalType type();

    double evaluate(GoalContext context);
}
