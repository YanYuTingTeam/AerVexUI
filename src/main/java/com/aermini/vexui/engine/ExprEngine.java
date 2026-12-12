package com.aermini.vexui.engine;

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
}
