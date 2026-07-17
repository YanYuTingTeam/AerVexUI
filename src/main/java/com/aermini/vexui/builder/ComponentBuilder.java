package com.aermini.vexui.builder;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import com.aermini.vexui.engine.ExprEngine;
import com.aermini.vexui.engine.UnitResolver;
import lk.vexview.api.VexViewAPI;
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
        applyUnitResolution(config, player);
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                if (comp.isForeverDeleted()) continue;
                VexComponents vc = EventExecutor.buildComponent(comp, player, config);
                comp.setBuiltComponent(vc);
            }
        }
    }

    public static void applyUnitResolution(UiConfig config, Player player) {
        String origin = config.getOrigin();
        int containerW = VexViewAPI.getPlayerClientWindowWidth(player);
        int containerH = VexViewAPI.getPlayerClientWindowHeight(player);

        java.util.Map<String, Object> win = config.getWindow();
        int winW = UnitResolver.toPixels(String.valueOf(win.getOrDefault("width", "200")), config, containerW, containerH);
        int winH = UnitResolver.toPixels(String.valueOf(win.getOrDefault("height", "150")), config, containerW, containerH);

        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                int newX = UnitResolver.toPixels(comp.getXExpr(), config, winW, winH);
                int newY = UnitResolver.toPixels(comp.getYExpr(), config, winW, winH);
                int newW = UnitResolver.toPixels(comp.getWidthExpr(), config, winW, winH);
                int newH = UnitResolver.toPixels(comp.getHeightExpr(), config, winW, winH);
                comp.setWidth(newW);
                comp.setHeight(newH);
                if (origin != null && !origin.equals("left-top")) {
                    newX = UnitResolver.resolveX(newX, newW, origin, containerW);
                    newY = UnitResolver.resolveY(newY, newH, origin, containerH);
                }
                comp.setX(newX);
                comp.setY(newY);
            }
        }
    }
}
