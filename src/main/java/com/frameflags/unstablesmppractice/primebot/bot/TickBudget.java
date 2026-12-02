package com.frameflags.unstablesmppractice.primebot.bot;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public final class TickBudget {

    public enum Stage {
        PERCEPTION, DECISION, DEFENSE, COMBAT, NAVIGATION, ACTUATION
    }

    private static final Stage[] STAGES = Stage.values();

    private final long[] totalNanos = new long[STAGES.length];
    private final long[] maxNanos = new long[STAGES.length];
    private long ticks;

    public void record(Stage stage, long nanos) {
        if (nanos < 0L) {
            throw new IllegalArgumentException("negative duration: " + nanos);
        }
        int index = stage.ordinal();
        totalNanos[index] += nanos;
        if (nanos > maxNanos[index]) {
            maxNanos[index] = nanos;
        }
    }

    public void tick() {
        ticks++;
    }

    public long ticks() {
        return ticks;
    }

    public long totalNanos() {
        long sum = 0L;
        for (long nanos : totalNanos) {
            sum += nanos;
        }
        return sum;
    }

    public double totalAverageMillis() {
        return ticks == 0L ? 0.0 : totalNanos() / (double) ticks / 1.0e6;
    }

    public double averageMillis(Stage stage) {
        return ticks == 0L ? 0.0 : totalNanos[stage.ordinal()] / (double) ticks / 1.0e6;
    }

    public double maxMillis(Stage stage) {
        return maxNanos[stage.ordinal()] / 1.0e6;
    }

    public void reset() {
        Arrays.fill(totalNanos, 0L);
        Arrays.fill(maxNanos, 0L);
        ticks = 0L;
    }

    public String format() {
        StringBuilder line = new StringBuilder(128);
        line.append("passes=").append(ticks)
                .append(" total=").append(fixed(totalAverageMillis())).append("ms");
        for (Stage stage : Stage.values()) {
            line.append(' ').append(stage.name().toLowerCase(Locale.ROOT))
                    .append('=').append(fixed(averageMillis(stage))).append("ms");
        }
        return line.toString();
    }

    private static String fixed(double millis) {
        return String.format(Locale.ROOT, "%.3f", millis);
    }
}
