package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ExecutionCoverage {

    private static final Set<GoalType> WITHOUT_EXECUTOR = Set.of();

    private ExecutionCoverage() {}

    public static boolean hasExecutor(GoalType goal) {
        return goal != null && !WITHOUT_EXECUTOR.contains(goal);
    }

    public static List<GoalEvaluation> executableOnly(List<GoalEvaluation> ranked) {
        if (ranked == null || ranked.isEmpty()) {
            return List.of();
        }
        List<GoalEvaluation> executable = new ArrayList<>(ranked.size());
        for (GoalEvaluation evaluation : ranked) {
            if (hasExecutor(evaluation.type())) {
                executable.add(evaluation);
            }
        }
        return executable;
    }
}
