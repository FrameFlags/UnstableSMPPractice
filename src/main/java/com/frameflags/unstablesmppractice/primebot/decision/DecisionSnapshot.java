package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.List;
import java.util.Locale;

public record DecisionSnapshot(
    long tick,
    GoalType winner,
    ActionPlan plan,
    List<GoalEvaluation> evaluations,
    boolean switched,
    long computationNanos
) {

    public DecisionSnapshot {
        winner = winner == null ? GoalType.IDLE : winner;
        plan = plan == null ? ActionPlan.IDLE : plan;
        evaluations = evaluations == null ? List.of() : List.copyOf(evaluations);
        computationNanos = Math.max(0L, computationNanos);
    }

    public static DecisionSnapshot empty() {
        return new DecisionSnapshot(0L, GoalType.IDLE, ActionPlan.IDLE, List.of(), false, 0L);
    }

    public boolean isEmpty() {
        return tick == 0L && evaluations.isEmpty();
    }

    public GoalEvaluation winnerEvaluation() {
        for (GoalEvaluation evaluation : evaluations) {
            if (evaluation.type() == winner) return evaluation;
        }
        return null;
    }

    public String describe() {
        if (isEmpty()) {
            return "DECISION: no decision published yet";
        }
        StringBuilder sb = new StringBuilder(256);
        sb.append(String.format(Locale.ROOT,
            "DECISION tick=%d winner=%s switched=%s took=%.1fµs",
            tick, winner.name(), switched, computationNanos / 1000.0));
        sb.append('\n').append("plan: ").append(plan.describe());
        sb.append('\n').append("scores:");
        for (GoalEvaluation evaluation : evaluations) {
            if (evaluation.weightedScore() <= 0.0) continue;
            sb.append(String.format(Locale.ROOT, "%n  %-20s %.3f  (raw %.3f)",
                evaluation.type().name(), evaluation.weightedScore(), evaluation.score()));
        }
        return sb.toString();
    }
}
