package com.aermini.vexui.engine;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.DoubleSupplier;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Arithmetic for a single field. A percent uses this field's axis, even in a mixed expression. */
public final class UnitResolver {
    public static final String[] ORIGIN_OPTIONS = {"left-top", "left-bottom", "right-top", "right-bottom",
            "center-center", "left-center", "right-center", "center-top", "center-bottom"};
    private static final Pattern REFERENCE = Pattern.compile("(?:[\\p{L}_][\\p{L}\\p{N}_-]*|[0-9]+)\\.[\\p{L}\\p{N}_-]+\\.[a-zA-Z]+");
    private static final Pattern NUMBER = Pattern.compile("(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
    private final int screenW, screenH;
    private final DoubleSupplier parent;
    private final ToDoubleFunction<String> references;
    private final String expression;
    private int pos;

    public UnitResolver(int screenW, int screenH, DoubleSupplier parent,
                        ToDoubleFunction<String> references, String expression) {
        this.screenW = screenW;
        this.screenH = screenH;
        this.parent = parent;
        this.references = references;
        this.expression = expression == null ? "" : expression.trim();
    }

    public double evaluate() {
        double value = sum(0);
        if (pos != expression.length() || !Double.isFinite(value)) throw invalid();
        return value;
    }

    private double sum(int depth) {
        double value = product(depth);
        while (true) {
            if (take("+")) value += product(depth);
            else if (take("-")) value -= product(depth);
            else return value;
        }
    }

    private double product(int depth) {
        double value = factor(depth);
        while (true) {
            if (take("*")) value *= factor(depth);
            else if (take("/")) {
                double divisor = factor(depth);
                if (divisor == 0) throw new IllegalArgumentException("除数为零 " + expression);
                value /= divisor;
            } else return value;
        }
    }

    private double factor(int depth) {
        if (depth > 64) throw invalid();
        if (take("-")) return -factor(depth + 1);
        if (take("+")) return factor(depth + 1);
        double value;
        if (take("(")) {
            value = sum(depth + 1);
            if (!take(")")) throw invalid();
        } else {
            Matcher ref = REFERENCE.matcher(expression).region(pos, expression.length());
            if (ref.lookingAt()) {
                value = references.applyAsDouble(ref.group());
                pos = ref.end();
            } else if (take("mw")) {
                return references.applyAsDouble("mw");
            } else if (take("mh")) {
                return references.applyAsDouble("mh");
            } else {
                Matcher number = NUMBER.matcher(expression).region(pos, expression.length());
                if (!number.lookingAt()) throw invalid();
                value = Double.parseDouble(number.group());
                pos = number.end();
            }
        }
        if (take("%")) return value * parent.getAsDouble() / 100.0;
        if (take("vw")) return value * screenW / 100.0;
        if (take("vh")) return value * screenH / 100.0;
        if (take("mw")) return value * references.applyAsDouble("mw") / 100.0;
        if (take("mh")) return value * references.applyAsDouble("mh") / 100.0;
        take("px");
        return value;
    }

    private boolean take(String token) {
        while (pos < expression.length() && Character.isWhitespace(expression.charAt(pos))) pos++;
        if (!expression.startsWith(token, pos)) return false;
        pos += token.length();
        return true;
    }

    private IllegalArgumentException invalid() {
        return new IllegalArgumentException("无效的布局表达式或单位 '" + expression + "' (位置 " + pos + ")");
    }

    public static String origin(String value) {
        String name = value.trim().toLowerCase(Locale.ROOT);
        if (!Arrays.asList(ORIGIN_OPTIONS).contains(name)) throw new IllegalArgumentException("无效的 origin " + value);
        return name;
    }

    public static int pixels(double value) {
        long rounded = Math.round(value);
        if (!Double.isFinite(value) || rounded > Integer.MAX_VALUE || rounded < Integer.MIN_VALUE)
            throw new IllegalArgumentException("坐标或尺寸超出范围 " + value);
        return (int) rounded;
    }

    public static int position(double offset, int size, String origin, int parent, boolean horizontal) {
        if (horizontal ? origin.startsWith("right-") : origin.endsWith("-bottom"))
            return pixels((double) parent - size - offset);
        if (horizontal ? origin.startsWith("center-") : origin.endsWith("-center"))
            return pixels((parent - size) / 2.0 + offset);
        return pixels(offset);
    }
}
