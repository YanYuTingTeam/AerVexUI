package com.aermini.vexui.builder;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.AnimationManager;
import com.aermini.vexui.engine.Layout;
import com.aermini.vexui.engine.PlaceholderEngine;
import lk.vexview.api.VexViewAPI;
import lk.vexview.gui.OpenedVexGui;
import lk.vexview.gui.VexGui;
import lk.vexview.gui.components.*;
import lk.vexview.hud.VexShow;
import org.bukkit.entity.Player;

import java.util.*;

/** Owns the rendered objects, playback clock and HUD IDs for exactly one opening. */
final class UiSession {
    final Player player;
    final UiConfig config;
    final Map<String, String> hudIds = new LinkedHashMap<>();
    private final List<Layout.Box> moving = new ArrayList<>();
    Layout layout;
    VexGui gui;
    boolean opened;
    private long elapsed;
    private long lastAnimation = -1;

    UiSession(Player player, UiConfig config) {
        this.player = player;
        this.config = config;
    }

    void render(Layout next) {
        boolean hud = config.isNoPointer();
        boolean reopen = !hud && (layout == null || layout.width != next.width || layout.height != next.height
                || layout.x != next.x || layout.y != next.y);
        List<Layout.Box> changed = new ArrayList<>();
        Map<String, VexComponents> prior = new HashMap<>();
        for (Layout.Box box : next.boxes.values()) {
            String key = box.component.key();
            Layout.Box old = layout == null ? null : layout.boxes.get(key);
            if (old != null) prior.put(key, old.component.getBuiltComponent());
            if (old == null || old.component != box.component || old.x != box.x || old.y != box.y
                    || old.w != box.w || old.h != box.h || old.textX != box.textX || old.textY != box.textY
                    || !old.lines.equals(box.lines) || box.animation != null) {
                changed.add(box);
                // VexTextField cannot be removed or added through the dynamic component API.
                if (!hud && (prior.get(key) instanceof VexTextField || "input".equalsIgnoreCase(box.component.getType())))
                    reopen = true;
            }
        }
        OpenedVexGui current = null;
        if (!hud && !reopen && !changed.isEmpty()) {
            current = currentGui();
            if (current == null) reopen = true;
        }
        Collection<Layout.Box> redraw = reopen ? next.boxes.values() : changed;
        Map<String, VexComponents> built = new LinkedHashMap<>();
        for (Layout.Box box : redraw) {
            String key = box.component.key();
            VexComponents vc = ComponentBuilder.build(box, player, elapsed, prior.get(key));
            if (vc == null && box.component.isVisible() && !box.component.isForeverDeleted())
                throw new IllegalArgumentException(key + " 组件类型或资源无效");
            built.put(key, vc);
        }
        layout = next;
        moving.clear();
        lastAnimation = -1;
        for (Layout.Box box : next.boxes.values()) {
            ComponentData c = box.component;
            c.setX(box.x);
            c.setY(box.y);
            c.setWidth(box.w);
            c.setHeight(box.h);
            if (built.containsKey(c.key())) c.setBuiltComponent(built.get(c.key()));
            if (box.animation != null && c.getBuiltComponent() instanceof DynamicComponent) {
                lastAnimation = Math.max(lastAnimation, box.animation.duration());
                if (elapsed < box.animation.duration()) moving.add(box);
            }
        }
        if (reopen) {
            List<VexComponents> visible = new ArrayList<>();
            for (VexComponents vc : built.values()) if (vc != null) visible.add(vc);
            Map<String, Object> window = config.getWindow();
            String url = PlaceholderEngine.replace(String.valueOf(window.getOrDefault("title", "")), player);
            gui = new VexGui(url, next.x, next.y, next.width, next.height, visible);
            gui.setClosable(Boolean.parseBoolean(String.valueOf(window.getOrDefault("closable", true))));
            VexViewAPI.openGui(player, gui);
        } else {
            for (Layout.Box box : changed) replace(box.component, prior.get(box.component.key()), current);
        }
    }

    OpenedVexGui currentGui() {
        OpenedVexGui current = VexViewAPI.getPlayerCurrentGui(player);
        return current != null && current.getVexGui() == gui ? current : null;
    }

    private void replace(ComponentData c, VexComponents old, OpenedVexGui current) {
        VexComponents vc = c.getBuiltComponent();
        if (config.isNoPointer()) {
            String id = "aervexui_hud_" + player.getUniqueId() + "_" + c.key();
            int lifetime = config.getRenderTime();
            if (lifetime != Integer.MAX_VALUE && lifetime > 0) lifetime = (int) Math.max(1, lifetime - elapsed);
            VexShow show = ComponentBuilder.hud(id, vc, lifetime);
            if (show != null) {
                hudIds.put(c.key(), id);
                VexViewAPI.sendHUD(player, show);
            } else if (hudIds.remove(c.key()) != null) {
                VexViewAPI.removeHUD(player, id);
            }
        } else if (current != null) {
            if (old instanceof DynamicComponent) current.removeDynamicComponent((DynamicComponent) old);
            if (vc instanceof DynamicComponent) current.addDynamicComponent((DynamicComponent) vc);
        }
    }

    /** A GUI frame must not overtake the asynchronous initial open packet. */
    boolean tick() {
        boolean hud = config.isNoPointer();
        if (!hud && moving.isEmpty()) return false;
        OpenedVexGui current = hud ? null : currentGui();
        if (!hud && current == null) return false;
        elapsed++;
        int lifetime = config.getRenderTime();
        if (hud && lifetime > 0 && lifetime != Integer.MAX_VALUE && elapsed >= lifetime) return true;
        for (Iterator<Layout.Box> it = moving.iterator(); it.hasNext();) {
            Layout.Box box = it.next();
            ComponentData c = box.component;
            VexComponents previous = c.getBuiltComponent();
            AnimationManager.Point point = box.animation.at(elapsed);
            if (previous.getX() != point.x + box.textX || previous.getY() != point.y + box.textY) {
                c.setBuiltComponent(ComponentBuilder.move(previous, point.x + box.textX, point.y + box.textY));
                replace(c, previous, current);
            }
            if (elapsed >= box.animation.duration()) it.remove();
        }
        return hud && config.isAnimTimeMode() && lastAnimation >= 0 && elapsed >= lastAnimation;
    }

    void close() {
        for (String id : hudIds.values()) VexViewAPI.removeHUD(player, id);
        hudIds.clear();
    }
}
