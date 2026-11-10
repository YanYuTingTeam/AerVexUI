package com.aermini.vexui.engine;

public class EasingFunc {

    public static double apply(double progress, String easing, double[] args) {
        if (progress <= 0.0) return 0.0;
        if (progress >= 1.0) return 1.0;
        if (easing == null || easing.isEmpty() || easing.equalsIgnoreCase("linear")) {
            return progress;
        }
        switch (easing.toLowerCase()) {
            case "ease-in":
                return progress * progress * progress;
            case "ease-out":
                return 1.0 - Math.pow(1.0 - progress, 3);
            case "ease-in-out":
                if (progress < 0.5) {
                    return 4.0 * progress * progress * progress;
                } else {
                    return 1.0 - Math.pow(-2.0 * progress + 2.0, 3) / 2.0;
                }
            case "cubic-bezier":
                if (args != null && args.length >= 4) {
                    return evalCubicBezier(progress, args[0], args[1], args[2], args[3]);
                }
                return progress;
            default:
                return progress;
        }
    }

    private static double evalCubicBezier(double t, double x1, double y1, double x2, double y2) {
        double s = t;
        for (int i = 0; i < 8; i++) {
            double sx = bezierX(s, x1, x2) - t;
            if (Math.abs(sx) < 1e-7) break;
            double dx = bezierDX(s, x1, x2);
            if (Math.abs(dx) < 1e-7) break;
            s -= sx / dx;
        }
        s = Math.max(0.0, Math.min(1.0, s));
        return bezierY(s, y1, y2);
    }

    private static double bezierX(double s, double x1, double x2) {
        double inv = 1.0 - s;
        return 3.0 * inv * inv * s * x1 + 3.0 * inv * s * s * x2 + s * s * s;
    }

    private static double bezierY(double s, double y1, double y2) {
        double inv = 1.0 - s;
        return 3.0 * inv * inv * s * y1 + 3.0 * inv * s * s * y2 + s * s * s;
    }

    private static double bezierDX(double s, double x1, double x2) {
        double inv = 1.0 - s;
        return 3.0 * inv * inv * x1 + 6.0 * inv * s * (x2 - x1) + 3.0 * s * s * (1.0 - x2);
    }
}
