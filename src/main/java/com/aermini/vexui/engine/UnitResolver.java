package com.aermini.vexui.engine;

import com.aermini.vexui.config.UiConfig;
import lk.vexview.api.VexViewAPI;
import org.bukkit.entity.Player;

public class UnitResolver {
    public static final String[] ORIGIN_OPTIONS = {"left-top", "left-bottom", "right-top", "right-bottom", "center-center", "left-center", "right-center", "center-top", "center-bottom"};

    public static int toPixels(String expr, UiConfig config, int containerW, int containerH) {
        if (expr == null || expr.trim().isEmpty()) return 0;
        expr = expr.trim();
        String unit = "px";
        String numPart = expr;
        if (expr.endsWith("vw")) { unit = "vw"; numPart = expr.substring(0, expr.length() - 2); }
        else if (expr.endsWith("vh")) { unit = "vh"; numPart = expr.substring(0, expr.length() - 2); }
        else if (expr.endsWith("%")) { unit = "%"; numPart = expr.substring(0, expr.length() - 1); }
        else if (expr.endsWith("px")) { unit = "px"; numPart = expr.substring(0, expr.length() - 2); }
        int raw = ExprEngine.evaluate(numPart, config);
        return convertUnit(raw, unit, containerW, containerH);
    }

    private static int convertUnit(int value, String unit, int containerW, int containerH) {
        switch (unit) {
            case "px": return value;
            case "%": return Math.round(value * containerW / 100f);
            case "vw": return Math.round(value * containerW / 100f);
            case "vh": return Math.round(value * containerH / 100f);
            default: return value;
        }
    }

    public static int resolveX(int x, int compW, String origin, int containerW) {
        if (origin == null) return x;
        switch (origin) {
            case "right-top":
            case "right-bottom":
            case "right-center":
                return containerW - compW - x;
            case "center-center":
            case "center-top":
            case "center-bottom":
                return (containerW - compW) / 2 + x;
            default:
                return x;
        }
    }

    public static int resolveY(int y, int compH, String origin, int containerH) {
        if (origin == null) return y;
        switch (origin) {
            case "left-bottom":
            case "right-bottom":
            case "center-bottom":
                return containerH - compH - y;
            case "left-center":
            case "right-center":
            case "center-center":
                return (containerH - compH) / 2 + y;
            default:
                return y;
        }
    }

    public static void resolveWindowPosition(UiConfig config, Player player) {
        String origin = config.getOrigin();
        if (origin == null || origin.equals("left-top")) return;
        int screenW = VexViewAPI.getPlayerClientWindowWidth(player);
        int screenH = VexViewAPI.getPlayerClientWindowHeight(player);
        java.util.Map<String, Object> win = config.getWindow();
        int x = getInt(win, "x", -1);
        int y = getInt(win, "y", -1);
        int w = getInt(win, "width", 200);
        int h = getInt(win, "height", 150);
        int newX = resolveX(x, w, origin, screenW);
        int newY = resolveY(y, h, origin, screenH);
        win.put("x", newX);
        win.put("y", newY);
    }

    public static void resolveUnits(UiConfig config, Player player) {
        int screenW = VexViewAPI.getPlayerClientWindowWidth(player);
        int screenH = VexViewAPI.getPlayerClientWindowHeight(player);
        String origin = config.getOrigin();
        java.util.Map<String, Object> win = config.getWindow();
        win.put("x", toPixels(String.valueOf(win.getOrDefault("x", "0")), config, screenW, screenH));
        win.put("y", toPixels(String.valueOf(win.getOrDefault("y", "0")), config, screenW, screenH));
        win.put("width", toPixels(String.valueOf(win.getOrDefault("width", "200")), config, screenW, screenH));
        win.put("height", toPixels(String.valueOf(win.getOrDefault("height", "150")), config, screenW, screenH));
        resolveWindowPosition(config, player);
    }

    private static int getInt(java.util.Map<String, Object> map, String key, int def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); } catch (Exception e) { return def; }
    }
}
