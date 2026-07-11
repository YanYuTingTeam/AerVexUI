package com.aermini.vexui.builder;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import com.aermini.vexui.engine.ExprEngine;
import lk.vexview.gui.components.VexComponents;
import org.bukkit.entity.Player;
import java.util.Map;

public class ComponentBuilder {
    public static void evaluateAllExpressions(UiConfig config) {
        for (int pass = 0; pass < 5; pass++) {
            boolean changed = false;
            for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
                for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                    ComponentData comp = compEntry.getValue();
                    int newX = ExprEngine.evaluate(comp.getXExpr(), config);
                    int newY = ExprEngine.evaluate(comp.getYExpr(), config);
                    int newW = ExprEngine.evaluate(comp.getWidthExpr(), config);
                    int newH = ExprEngine.evaluate(comp.getHeightExpr(), config);
                    if (newX != comp.getX() || newY != comp.getY() || newW != comp.getWidth() || newH != comp.getHeight()) changed = true;
                    comp.setX(newX);
                    comp.setY(newY);
                    comp.setWidth(newW);
                    comp.setHeight(newH);
                }
            }
            if (!changed) break;
        }
    }

    public static void buildAllComponents(UiConfig config, Player player) {
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                if (comp.isForeverDeleted()) continue;
                VexComponents vc = EventExecutor.buildComponent(comp, player, config);
                comp.setBuiltComponent(vc);
            }
        }
    }
}
