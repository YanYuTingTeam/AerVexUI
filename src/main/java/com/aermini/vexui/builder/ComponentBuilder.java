package com.aermini.vexui.builder;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.engine.AnimationManager;
import com.aermini.vexui.engine.ColorBlockCache;
import com.aermini.vexui.engine.Layout;
import com.aermini.vexui.engine.PlaceholderEngine;
import lk.vexview.gui.components.*;
import lk.vexview.hud.VexButtonShow;
import lk.vexview.hud.VexImageShow;
import lk.vexview.hud.VexShow;
import lk.vexview.hud.VexTextShow;
import org.bukkit.entity.Player;

import java.util.Locale;

final class ComponentBuilder {
    private ComponentBuilder() {}

    static VexComponents build(Layout.Box box, Player player, long elapsed, VexComponents old) {
        ComponentData c = box.component;
        if (c.isForeverDeleted() || !c.isVisible()) return null;
        AnimationManager.Point point = box.animation == null ? null : box.animation.at(elapsed);
        int x = (point == null ? box.x : point.x) + box.textX;
        int y = (point == null ? box.y : point.y) + box.textY;
        String assets = c.getAssets();
        switch (c.getType().toLowerCase(Locale.ROOT)) {
            case "color":
                if (c.getColor() == null) return null;
                return new VexImage(ColorBlockCache.getUrl(c.getColor(), c.getOpacity()), x, y, box.w, box.h);
            case "image":
                if (assets == null) return null;
                return new VexImage(PlaceholderEngine.replace(assets, player), x, y, box.w, box.h);
            case "button":
                if (assets == null) return null;
                String normal = PlaceholderEngine.replace(assets, player);
                String hover = c.getAssets2() == null ? normal : PlaceholderEngine.replace(c.getAssets2(), player);
                String name = c.getName() == null ? "" : PlaceholderEngine.replace(c.getName(), player);
                return new VexButton(c.getReactId(), name, normal, hover, x, y, box.w, box.h);
            case "text":
                return new VexText(x, y, box.lines, c.getScale());
            case "input":
                String initial = c.getText().isEmpty() ? "" : PlaceholderEngine.replace(c.getText().get(0), player);
                if (old instanceof VexTextField && ((VexTextField) old).getTypedText() != null)
                    initial = ((VexTextField) old).getTypedText();
                return new VexTextField(x, y, box.w, box.h, c.getMaxString(), c.getId(), initial);
            default:
                return null;
        }
    }

    /** Build the next frame from the resolved visual, without re-running placeholders every tick. */
    static VexComponents move(VexComponents visual, int x, int y) {
        if (visual instanceof VexImage) {
            VexImage image = (VexImage) visual;
            return new VexImage(image.getUrl(), x, y, image.getXs(), image.getYs());
        }
        if (visual instanceof VexButton) {
            VexButton button = (VexButton) visual;
            return new VexButton(button.getId(), button.getName(), button.getUrl(), button.getUrl2(),
                    x, y, button.getW(), button.getH());
        }
        VexText text = (VexText) visual;
        return new VexText(x, y, text.getText(), text.getScale());
    }

    static VexShow hud(String id, VexComponents vc, int lifetime) {
        if (vc instanceof VexImage) return new VexImageShow(id, (VexImage) vc, lifetime);
        if (vc instanceof VexButton) return new VexButtonShow(id, (VexButton) vc, lifetime);
        if (vc instanceof VexText) {
            VexText t = (VexText) vc;
            return new VexTextShow(id, t.getX(), t.getY(), t.getText(), lifetime, t.getScale());
        }
        return null;
    }
}
