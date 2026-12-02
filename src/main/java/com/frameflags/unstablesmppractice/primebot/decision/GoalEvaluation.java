package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.Comparator;

public record GoalEvaluation(GoalType type, double score, double weightedScore) {
    public GoalEvaluation {
        score = UtilityCurve.clamp01(score);
        weightedScore = Double.isNaN(weightedScore) ? 0.0 : Math.max(0.0, weightedScore);
    }

    public static final Comparator<GoalEvaluation> BY_WEIGHTED_DESC =
        Comparator.comparingDouble(GoalEvaluation::weightedScore).reversed()
            .thenComparingInt(e -> e.type().ordinal());
}
