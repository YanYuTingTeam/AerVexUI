package com.aermini.vexui.engine;

import java.util.ArrayList;
import java.util.List;

/** A resolved timeline. Re-evaluating at the same tick after resize preserves animation progress. */
public final class AnimationManager {
    private final List<Segment> segments = new ArrayList<>();
    private long duration;

    AnimationManager(Layout.Box box, AnimationData animation) {
        Point last = new Point(box.x, box.y);
        for (AnimationData.AnimStep step : animation.getOnOpenSteps()) {
            if (step.getDelay() < 0 || step.getDuration() < 0) throw new IllegalArgumentException("动画时间不能为负");
            Point from = last;
            if ("slide".equalsIgnoreCase(step.getType())) {
                from = new Point(box.animationPosition(step.getFromX(), last.x, true),
                        box.animationPosition(step.getFromY(), last.y, false));
                last = new Point(box.animationPosition(step.getToX(), box.x, true),
                        box.animationPosition(step.getToY(), box.y, false));
            } else if (!"wait".equalsIgnoreCase(step.getType())) {
                throw new IllegalArgumentException("无效的动画类型 " + step.getType());
            }
            duration += step.getDelay();
            segments.add(new Segment(from, last, duration, step));
            duration += step.getDuration();
        }
    }

    public long duration() { return duration; }

    public Point at(long tick) {
        for (Segment s : segments) {
            if (tick < s.start) return s.from;
            if (tick >= s.start + s.step.getDuration()) continue;
            double t = (tick - s.start) / (double) s.step.getDuration();
            double eased = EasingFunc.apply(t, s.step.getEasing(), s.step.getEasingArgs());
            return new Point(interpolate(s.from.x, s.to.x, eased), interpolate(s.from.y, s.to.y, eased));
        }
        return segments.get(segments.size() - 1).to;
    }

    private static int interpolate(int from, int to, double t) {
        return UnitResolver.pixels(from + ((double) to - from) * t);
    }

    public static final class Point {
        public final int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }
    }

    private static final class Segment {
        final Point from, to;
        final long start;
        final AnimationData.AnimStep step;
        Segment(Point from, Point to, long start, AnimationData.AnimStep step) {
            this.from = from;
            this.to = to;
            this.start = start;
            this.step = step;
        }
    }
}
