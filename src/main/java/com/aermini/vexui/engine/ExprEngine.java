package com.aermini.vexui.engine;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import org.bukkit.plugin.Plugin;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.util.Map;

public class ExprEngine {
    private static Plugin plugin;
    private static ScriptEngine engine;
    private static boolean engineInitialized = false;
    public static void init(Plugin p) {
        plugin = p;
    }

    private static void ensureEngine() {
        if (engineInitialized) return;
        engineInitialized = true;
        try {
            engine = new ScriptEngineManager().getEngineByName("nashorn");
            if (engine == null) {
                engine = new ScriptEngineManager().getEngineByName("js");
            }
        } catch (Exception e) {
            if (plugin != null) {
                plugin.getLogger().warning("Nashorn加载失败 -> " + e.getMessage());
            }
        }
    }

    public static int evaluate(String expr, UiConfig config) {
        if (expr == null || expr.trim().isEmpty()) return 0;
        expr = expr.trim();

        try {
            return Integer.parseInt(expr);
        } catch (NumberFormatException ignored) {}

        ensureEngine();
        if (engine == null) {
            if (plugin != null) {
                plugin.getLogger().warning("ScriptEngine not available");
            }
            return 0;
        }

        try {
            String jsExpr = resolveRefs(expr, config);
            Object result = engine.eval(jsExpr);
            if (result instanceof Number) {
                return ((Number) result).intValue();
            }
            return Integer.parseInt(result.toString());
        } catch (Exception e) {
            if (plugin != null) {
                plugin.getLogger().warning("Eval failed: " + expr + " -> " + e.getMessage());
            }
            return 0;
        }
    }

    public static boolean evaluateCondition(String javaExpr, Map<String, Object> bindings) {
        ensureEngine();
        if (engine == null) return false;
        try {
            for (Map.Entry<String, Object> entry : bindings.entrySet()) {
                engine.put(entry.getKey(), entry.getValue());
            }
            Object result = engine.eval(javaExpr);
            if (result instanceof Boolean) return (Boolean) result;
            if (result instanceof Number) return ((Number) result).doubleValue() != 0;
            return result != null;
        } catch (Exception e) {
            if (plugin != null) {
                plugin.getLogger().warning("Eval failed: " + javaExpr + " -> " + e.getMessage());
            }
            return false;
        }
    }

    private static String resolveRefs(String expr, UiConfig config) {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < expr.length()) {
            char c = expr.charAt(i);
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < expr.length() && (Character.isLetterOrDigit(expr.charAt(i)) || expr.charAt(i) == '_' || expr.charAt(i) == '.')) {
                    i++;
                }
                String token = expr.substring(start, i);
                int lastDot = token.lastIndexOf('.');
                if (lastDot > 0) {
                    String refPath = token.substring(0, lastDot);
                    String prop = token.substring(lastDot + 1);
                    int midDot = refPath.indexOf('.');
                    if (midDot > 0) {
                        String groupId = refPath.substring(0, midDot);
                        String reactId = refPath.substring(midDot + 1);
                        ComponentData comp = config.findComponent(groupId, reactId);
                        if (comp != null) {
                            int val = getPropValue(comp, prop);
                            sb.append(val);
                            continue;
                        }
                    }
                }
                if (token.equals("Math")) {
                    sb.append(token);
                } else {
                    sb.append("0");
                }
            } else {
                sb.append(c);
                i++;
            }
        }
        return sb.toString();
    }

    private static int getPropValue(ComponentData comp, String prop) {
        switch (prop.toLowerCase()) {
            case "x": return comp.getX();
            case "y": return comp.getY();
            case "width":
            case "w": return comp.getWidth();
            case "height":
            case "h": return comp.getHeight();
            default: return 0;
        }
    }
}