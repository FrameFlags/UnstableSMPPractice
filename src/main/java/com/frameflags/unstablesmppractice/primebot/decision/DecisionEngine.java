package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.List;

public final class DecisionEngine {

    private final UtilityEngine utility;
    private final GoalSelector selector;
    private final PlaystyleProfile profile;
    private final long jitterSeed;

    private volatile DecisionSnapshot snapshot = DecisionSnapshot.empty();
    private GoalType currentGoal = GoalType.IDLE;
    private long lastDecisionNanos;
    private long totalDecisionNanos;
    private long decisionTicks;

    public DecisionEngine() {
        this(UtilityEngine.defaults(), new GoalSelector(), PlaystyleProfile.defaults());
    }

    public DecisionEngine(UtilityEngine utility, GoalSelector selector, PlaystyleProfile profile) {
        this(utility, selector, profile, 0L);
    }

    public DecisionEngine(UtilityEngine utility,
                          GoalSelector selector,
                          PlaystyleProfile profile,
                          long jitterSeed) {
        this.utility = utility;
        this.selector = selector;
        this.profile = profile;
        this.jitterSeed = jitterSeed;
    }

    public DecisionSnapshot tick(GoalContext context) {
        long start = System.nanoTime();

        List<GoalEvaluation> evaluations = utility.evaluate(context, profile, jitterSeed);
        GoalSelection selection = selector.select(
                ExecutionCoverage.executableOnly(evaluations), currentGoal, profile);
        currentGoal = selection.goal();
        ActionPlan plan = ActionPlanner.plan(selection.goal(), context);

        long nanos = System.nanoTime() - start;
        DecisionSnapshot next = new DecisionSnapshot(
            context.tick(), selection.goal(), plan, evaluations, selection.switched(), nanos);
        this.snapshot = next;
        this.lastDecisionNanos = nanos;
        this.totalDecisionNanos += nanos;
        this.decisionTicks++;
        return next;
    }

    public DecisionSnapshot getSnapshot() {
        return snapshot;
    }

    public GoalType getCurrentGoal() {
        return currentGoal;
    }

    public long getLastDecisionNanos() {
        return lastDecisionNanos;
    }

    public double getAverageDecisionMicros() {
        return decisionTicks == 0 ? 0.0 : (totalDecisionNanos / (double) decisionTicks) / 1000.0;
    }

    public long getTotalDecisionNanos() {
        return totalDecisionNanos;
    }

    public long getDecisionTicks() {
        return decisionTicks;
    }

    public void clear() {
        this.currentGoal = GoalType.IDLE;
        this.snapshot = DecisionSnapshot.empty();
    }
}
