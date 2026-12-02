package com.frameflags.unstablesmppractice.primebot.decision;

public record GoalSelection(GoalType goal, double score, double weightedScore, boolean switched) {

    public GoalSelection {
        goal = goal == null ? GoalType.IDLE : goal;
        score = UtilityCurve.clamp01(score);
        weightedScore = Double.isNaN(weightedScore) ? 0.0 : Math.max(0.0, weightedScore);
    }
}
