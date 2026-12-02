package com.frameflags.unstablesmppractice.primebot.decision;

import java.util.EnumMap;
import java.util.Map;

/**
 * Playstyle tuning for the decision engine: per-goal weights plus selector
 * hysteresis.
 */
public final class PlaystyleProfile {

    public static final double DEFAULT_COMMIT_MARGIN = 0.15;
    public static final double DEFAULT_ACTIVITY_THRESHOLD = 0.05;
    public static final double MAX_SCORE_JITTER = 0.5;

    private static final Map<GoalType, Double> DEFAULT_WEIGHTS = defaultWeights();

    private final EnumMap<GoalType, Double> weights;
    private final double commitMargin;
    private final double activityThreshold;
    private final double scoreJitter;

    private PlaystyleProfile(EnumMap<GoalType, Double> weights,
                             double commitMargin,
                             double activityThreshold,
                             double scoreJitter) {
        this.weights = weights;
        this.commitMargin = commitMargin;
        this.activityThreshold = activityThreshold;
        this.scoreJitter = scoreJitter;
    }

    public static PlaystyleProfile defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public double weight(GoalType type) {
        Double w = weights.get(type);
        return w == null ? 1.0 : w;
    }

    public double commitMargin() {
        return commitMargin;
    }

    public double activityThreshold() {
        return activityThreshold;
    }

    public double scoreJitter() {
        return scoreJitter;
    }

    private static Map<GoalType, Double> defaultWeights() {
        EnumMap<GoalType, Double> map = new EnumMap<>(GoalType.class);
        map.put(GoalType.EMERGENCY_SURVIVAL, 1.00);
        map.put(GoalType.SUSTAIN, 1.35);
        map.put(GoalType.MELEE_ENGAGE, 1.00);
        map.put(GoalType.PURSUIT, 0.60);
        map.put(GoalType.SHIELD_BREAK, 1.00);
        map.put(GoalType.RANGED_SUPPRESSION, 0.80);
        map.put(GoalType.MACE_DIVE, 0.80);
        map.put(GoalType.EXPLOSIVE_ASSAULT, 1.25);
        map.put(GoalType.LOOT_ECONOMY, 0.35);
        map.put(GoalType.IDLE, 1.00);
        return map;
    }

    public static final class Builder {

        private final EnumMap<GoalType, Double> weights = new EnumMap<>(GoalType.class);
        private double commitMargin = DEFAULT_COMMIT_MARGIN;
        private double activityThreshold = DEFAULT_ACTIVITY_THRESHOLD;
        private double scoreJitter = 0.0;

        private Builder() {
            weights.putAll(DEFAULT_WEIGHTS);
        }

        public Builder weight(GoalType type, double weight) {
            if (type == null) throw new IllegalArgumentException("type must not be null");
            if (!Double.isFinite(weight) || weight < 0.0) {
                throw new IllegalArgumentException("weight must be finite and >= 0: " + weight);
            }
            weights.put(type, weight);
            return this;
        }

        public Builder commitMargin(double margin) {
            if (!Double.isFinite(margin) || margin < 0.0 || margin > 1.0) {
                throw new IllegalArgumentException("commitMargin must be within [0,1]: " + margin);
            }
            this.commitMargin = margin;
            return this;
        }

        public Builder activityThreshold(double threshold) {
            if (!Double.isFinite(threshold) || threshold < 0.0 || threshold > 1.0) {
                throw new IllegalArgumentException("activityThreshold must be within [0,1]: " + threshold);
            }
            this.activityThreshold = threshold;
            return this;
        }

        public Builder scoreJitter(double jitter) {
            if (!Double.isFinite(jitter) || jitter < 0.0 || jitter > MAX_SCORE_JITTER) {
                throw new IllegalArgumentException(
                        "scoreJitter must be within [0," + MAX_SCORE_JITTER + "]: " + jitter);
            }
            this.scoreJitter = jitter;
            return this;
        }

        public PlaystyleProfile build() {
            return new PlaystyleProfile(
                    new EnumMap<>(weights), commitMargin, activityThreshold, scoreJitter);
        }
    }

    @Override
    public String toString() {
        return "PlaystyleProfile{commitMargin=" + commitMargin
            + ", activityThreshold=" + activityThreshold
            + ", scoreJitter=" + scoreJitter
            + ", weights=" + weights + '}';
    }
}
