package com.frameflags.unstablesmppractice.primebot.decision;

public final class UtilityCurve {

    private UtilityCurve() {}

    public static double clamp01(double value) {
        if (Double.isNaN(value)) return 0.0;
        if (value <= 0.0) return 0.0;
        if (value >= 1.0) return 1.0;
        return value;
    }

    public static double linear(double x) {
        return clamp01(x);
    }

    public static double inverseLinear(double x) {
        return 1.0 - clamp01(x);
    }

    public static double quadratic(double x) {
        double c = clamp01(x);
        return c * c;
    }

    public static double smoothstep(double x) {
        double c = clamp01(x);
        return c * c * (3.0 - 2.0 * c);
    }

    public static double ramp(double x, double start, double end) {
        if (Double.isNaN(x)) return 0.0;
        if (end <= start) return x >= end ? 1.0 : 0.0;
        return smoothstep((x - start) / (end - start));
    }

    public static double inverseRamp(double x, double start, double end) {
        return 1.0 - ramp(x, start, end);
    }

    public static double trapezoid(double x, double a, double b, double c, double d) {
        if (Double.isNaN(x)) return 0.0;
        double rising = ramp(x, a, b);
        double falling = inverseRamp(x, c, d);
        return clamp01(Math.min(rising, falling));
    }

    public static double logistic(double x, double midpoint, double steepness) {
        if (Double.isNaN(x)) return 0.0;
        double s = Math.max(1e-6, Math.abs(steepness));
        return clamp01(1.0 / (1.0 + Math.exp(-(x - midpoint) / s)));
    }

    public static double product(double... factors) {
        if (factors == null || factors.length == 0) return 0.0;
        double result = 1.0;
        for (double factor : factors) {
            result *= clamp01(factor);
            if (result <= 0.0) return 0.0;
        }
        return clamp01(result);
    }
}
