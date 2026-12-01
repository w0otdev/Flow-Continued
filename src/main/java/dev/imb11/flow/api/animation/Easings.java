package dev.imb11.flow.api.animation;

import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.pow;
import static java.lang.Math.sin;
import static java.lang.Math.sqrt;

// https://easings.net/
// https://gist.github.com/dev-hydrogen/21a66f83f0386123e0c0acf107254843
public enum Easings {
    easeInOutSine(x -> (float) (-(cos(PI * x) - 1.0) / 2.0)),
    easeInOutQuad(x -> {
        if (x < 0.5f) {
            return 2f * x * x;
        }
        double t = -2f * x + 2.0;
        return (float) (1.0 - (t * t) / 2.0);
    }),
    easeInOutCubic(x -> {
        if (x < 0.5f) {
            return 4f * x * x * x;
        }
        double t = -2f * x + 2.0;
        return (float) (1.0 - (t * t * t) / 2.0);
    }),
    easeInOutQuart(x -> {
        if (x < 0.5f) {
            return 8f * x * x * x * x;
        }
        double t = -2f * x + 2.0;
        double t2 = t * t;
        return (float) (1.0 - (t2 * t2) / 2.0);
    }),
    easeInOutQuint(x -> {
        if (x < 0.5f) {
            return 16f * x * x * x * x * x;
        }
        double t = -2f * x + 2.0;
        double t2 = t * t;
        return (float) (1.0 - (t2 * t2 * t) / 2.0);
    }),
    easeInOutExpo(x -> {
        if (x == 0f) {
            return 0f;
        }
        if (x == 1f) {
            return 1f;
        }
        return x < 0.5f
                ? (float) (pow(2.0, 20f * x - 10f) / 2.0)
                : (float) ((2.0 - pow(2.0, -20f * x + 10f)) / 2.0);
    }),
    easeInOutCirc(x -> {
        if (x < 0.5f) {
            double t = 2f * x;
            return (float) ((1.0 - sqrt(1.0 - t * t)) / 2.0);
        }
        double t = -2f * x + 2.0;
        return (float) ((sqrt(1.0 - t * t) + 1.0) / 2.0);
    }),
    easeInOutBack(x -> {
        if (x < 0.5f) {
            double t = 2f * x;
            return (float) (((t * t) * ((Easings.BACK_C2 + 1.0) * 2f * x - Easings.BACK_C2)) / 2.0);
        }
        double t = 2f * x - 2.0;
        return (float) (((t * t) * ((Easings.BACK_C2 + 1.0) * (x * 2f - 2.0) + Easings.BACK_C2) + 2.0) / 2.0);
    }),
    easeInOutElastic(x -> {
        if (x == 0f) {
            return 0f;
        }
        if (x == 1f) {
            return 1f;
        }
        double wave = sin((20f * x - 11.125) * Easings.ELASTIC_PERIOD);
        return x < 0.5f
                ? (float) (-(pow(2.0, 20f * x - 10f) * wave) / 2.0)
                : (float) ((pow(2.0, -20f * x + 10f) * wave) / 2.0 + 1.0);
    });

    private static final double BACK_C1 = 1.70158;
    private static final double BACK_C2 = BACK_C1 * 1.525;
    private static final double ELASTIC_PERIOD = (2.0 * PI) / 4.5;

    // Primitive functional interface avoids Float/Number boxing on the per-frame render hot path.
    @FunctionalInterface
    private interface FloatEasing {
        float eval(float x);
    }

    private final FloatEasing function;

    Easings(FloatEasing function) {
        this.function = function;
    }

    public float eval(float val) {
        return function.eval(val);
    }
}