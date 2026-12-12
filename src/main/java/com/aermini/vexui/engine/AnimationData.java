package com.aermini.vexui.engine;

import java.util.ArrayList;
import java.util.List;

public class AnimationData {
    private List<AnimStep> onOpenSteps = new ArrayList<>();

    public List<AnimStep> getOnOpenSteps() { return onOpenSteps; }
    public void setOnOpenSteps(List<AnimStep> onOpenSteps) { this.onOpenSteps = onOpenSteps; }

    public AnimationData copy() {
        AnimationData copy = new AnimationData();
        for (AnimStep step : onOpenSteps) {
            AnimStep s = new AnimStep();
            s.type = step.type;
            s.fromX = step.fromX;
            s.fromY = step.fromY;
            s.toX = step.toX;
            s.toY = step.toY;
            s.duration = step.duration;
            s.easing = step.easing;
            s.delay = step.delay;
            s.easingArgs = step.easingArgs == null ? null : step.easingArgs.clone();
            copy.onOpenSteps.add(s);
        }
        return copy;
    }

    public static class AnimStep {
        private String type = "slide";
        private String fromX;
        private String fromY;
        private String toX;
        private String toY;
        private int duration = 20;
        private String easing = "linear";
        private double[] easingArgs;
        private int delay = 0;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getFromX() { return fromX; }
        public void setFromX(String fromX) { this.fromX = fromX; }
        public String getFromY() { return fromY; }
        public void setFromY(String fromY) { this.fromY = fromY; }
        public String getToX() { return toX; }
        public void setToX(String toX) { this.toX = toX; }
        public String getToY() { return toY; }
        public void setToY(String toY) { this.toY = toY; }
        public int getDuration() { return duration; }
        public void setDuration(int duration) { this.duration = duration; }
        public String getEasing() { return easing; }
        public void setEasing(String easing) { this.easing = easing; }
        public double[] getEasingArgs() { return easingArgs; }
        public void setEasingArgs(double[] easingArgs) { this.easingArgs = easingArgs; }
        public int getDelay() { return delay; }
        public void setDelay(int delay) { this.delay = delay; }
    }
}
