package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.List;

public final class GoalSelector {

    public GoalSelection select(List<GoalEvaluation> evaluations,
                                GoalType currentGoal,
                                PlaystyleProfile profile) {

        GoalType previous = currentGoal == null ? GoalType.IDLE : currentGoal;

        if (evaluations == null || evaluations.isEmpty()) {
            return new GoalSelection(GoalType.IDLE, 0.0, 0.0, previous != GoalType.IDLE);
        }

        GoalEvaluation best = evaluations.get(0);
        if (best.weightedScore() < profile.activityThreshold()) {
            return new GoalSelection(GoalType.IDLE, 0.0, 0.0, previous != GoalType.IDLE);
        }

        if (best.type() == GoalType.EMERGENCY_SURVIVAL) {
            return new GoalSelection(
                best.type(), best.score(), best.weightedScore(), previous != best.type());
        }

        if (previous != GoalType.IDLE && previous != best.type()) {
            for (GoalEvaluation evaluation : evaluations) {
                if (evaluation.type() != previous) continue;
                if (evaluation.weightedScore() >= best.weightedScore() - profile.commitMargin()) {
                    return new GoalSelection(
                        previous, evaluation.score(), evaluation.weightedScore(), false);
                }
                break;
            }
        }

        return new GoalSelection(
            best.type(), best.score(), best.weightedScore(), previous != best.type());
    }
}
