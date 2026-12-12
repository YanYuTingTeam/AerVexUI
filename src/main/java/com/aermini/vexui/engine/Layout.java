package com.aermini.vexui.engine;

import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import org.bukkit.entity.Player;

import java.awt.Dimension;
import java.util.*;
import java.util.function.DoubleSupplier;

import static com.aermini.vexui.engine.UnitResolver.*;

/** One screen snapshot. References read logical offsets, never already anchored or animated positions. */
public final class Layout {
    public final int screenW, screenH, x, y, width, height;
    public final String background;
    public final Map<String, Box> boxes = new LinkedHashMap<>();
    private final UiConfig config;
    private final Map<String, Double> values = new HashMap<>();
    private final Set<String> resolving = new LinkedHashSet<>();
    private final Map<ComponentData, TextLayout> texts = new HashMap<>();
    private final Map<ComponentData, List<String>> textSources = new HashMap<>();
    private final Map<ComponentData, String> assets = new HashMap<>();
    private final Map<ComponentData, Dimension> originals = new HashMap<>();
    private final ImageSizes imageSizes;
    private final Player player;

    public Layout(UiConfig config, Player player, int screenW, int screenH) {
        this(config, player, screenW, screenH, new ImageSizes());
    }

    public Layout(UiConfig config, Player player, int screenW, int screenH, ImageSizes imageSizes) {
        if (screenW <= 0 || screenH <= 0) throw new IllegalArgumentException("客户端窗口尺寸不可用");
        this.config = config;
        this.player = player;
        this.imageSizes = imageSizes;
        this.background = config.isNoPointer() ? "" : PlaceholderEngine.replace(window("title", ""), player);
        this.screenW = screenW;
        this.screenH = screenH;
        String root = origin(config.getOrigin());
        if (config.isNoPointer()) {
            width = screenW;
            height = screenH;
            x = y = 0;
        } else {
            String anchor = origin(window("origin", root));
            width = parent(true);
            height = parent(false);
            x = windowPosition("x", anchor, true);
            y = windowPosition("y", anchor, false);
        }
        for (ComponentData component : config.components()) {
            if (config.isNoPointer() && "input".equalsIgnoreCase(component.getType())) continue;
            try {
                boxes.put(component.key(), new Box(component, root));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(component.key() + " -> " + ex.getMessage(), ex);
            }
        }
    }

    private String window(String key, String fallback) {
        return String.valueOf(config.getWindow().getOrDefault(key, fallback)).trim();
    }

    private int windowPosition(String key, String anchor, boolean horizontal) {
        String expr = window(key, "0");
        if (expr.equals("-1")) return -1; // VexView's per-axis auto-center sentinel
        int screen = horizontal ? screenW : screenH;
        double offset = evaluate(null, "window." + key, expr, () -> screen);
        return position(offset, horizontal ? width : height, anchor, screen, horizontal);
    }

    private int parent(boolean horizontal) {
        int screen = horizontal ? screenW : screenH;
        if (config.isNoPointer()) return screen;
        String field = horizontal ? "width" : "height";
        return size("window." + field, evaluate(null, "window." + field, window(field, horizontal ? "200" : "150"), () -> screen));
    }

    private static int size(String name, double value) {
        int n = pixels(value);
        if (n <= 0) throw new IllegalArgumentException(name + " 四舍五入后必须大于 0");
        return n;
    }

    private double evaluate(ComponentData owner, String key, String expr, DoubleSupplier base) {
        Double cached = values.get(key);
        if (cached != null) return cached;
        if (!resolving.add(key)) throw new IllegalArgumentException("布局循环引用 " + resolving + " -> " + key);
        if (resolving.size() > 128) throw new IllegalArgumentException("布局依赖过深 " + key);
        try {
            double result = new UnitResolver(screenW, screenH, base, name -> reference(owner, name), expr).evaluate();
            values.put(key, result);
            return result;
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(key + " -> " + ex.getMessage(), ex);
        } finally {
            resolving.remove(key);
        }
    }

    private double reference(ComponentData owner, String path) {
        if (path.equals("mw") || path.equals("mh")) return original(owner, path.equals("mw"));
        String[] parts = path.split("\\.");
        ComponentData c = config.findComponent(parts[0], parts[1]);
        if (c == null) throw new IllegalArgumentException("组件不存在 " + path);
        String prop = parts[2].toLowerCase(Locale.ROOT);
        return field(c, prop.equals("w") ? "width" : prop.equals("h") ? "height" : prop);
    }

    private double field(ComponentData c, String prop) {
        String expr;
        switch (prop) {
            case "mw": return original(c, true);
            case "mh": return original(c, false);
            case "x": expr = c.getXExpr(); break;
            case "y": expr = c.getYExpr(); break;
            case "width": expr = c.getWidthExpr(); break;
            case "height": expr = c.getHeightExpr(); break;
            default: throw new IllegalArgumentException("无效的布局属性 " + prop);
        }
        boolean horizontal = prop.equals("x") || prop.equals("width");
        boolean dimension = prop.equals("width") || prop.equals("height");
        if (dimension && "text".equalsIgnoreCase(c.getType()) && (expr == null || "auto".equalsIgnoreCase(expr))) {
            TextLayout text = text(c);
            return horizontal ? text.width : text.height;
        }
        String key = c.key() + "." + prop;
        return evaluate(c, key, expr == null ? "0" : expr, () -> parent(horizontal));
    }

    private String asset(ComponentData c) {
        return assets.computeIfAbsent(c, key -> PlaceholderEngine.replace(key.getAssets(), player));
    }

    private List<String> lines(ComponentData c) {
        return textSources.computeIfAbsent(c, key -> PlaceholderEngine.replaceList(key.getText(), player));
    }

    // A null owner means the window background. Original sizes never depend on the displayed box.
    private int original(ComponentData c, boolean horizontal) {
        String key = horizontal ? "original-width" : "original-height";
        String explicit = c == null ? window(key, "auto") : c.getExtraProps().getOrDefault(key, "auto").trim();
        if (!"auto".equalsIgnoreCase(explicit)) {
            try {
                int value = Integer.parseInt(explicit);
                if (value > 0) return value;
            } catch (NumberFormatException ignored) { }
            throw new IllegalArgumentException(key + " 必须为正整数或 auto");
        }
        Dimension size = originals.computeIfAbsent(c, this::measureOriginal);
        return horizontal ? size.width : size.height;
    }

    private Dimension measureOriginal(ComponentData c) {
        if (c == null) return imageSizes.lookup(background);
        switch (c.getType().toLowerCase(Locale.ROOT)) {
            case "image": case "button":
                if (asset(c) == null) throw new IllegalArgumentException(c.key() + " 缺少 assets");
                return imageSizes.lookup(asset(c));
            case "text":
                TextLayout natural = new TextLayout(lines(c), c.getScale(), 0);
                return new Dimension(natural.width, natural.height);
            case "color": return new Dimension(1, 1);
            default: throw new IllegalArgumentException(c.key() + " 没有固有尺寸，请配置 original-width、original-height");
        }
    }

    private TextLayout text(ComponentData c) {
        TextLayout result = texts.get(c);
        if (result != null) return result;
        boolean wrap = Boolean.parseBoolean(c.getExtraProps().get("wrap"));
        boolean fixed = c.getWidthExpr() != null && !"auto".equalsIgnoreCase(c.getWidthExpr());
        int limit = wrap && fixed ? size(c.key() + ".width", field(c, "width")) : 0;
        result = new TextLayout(lines(c), c.getScale(), limit);
        texts.put(c, result);
        return result;
    }

    public final class Box {
        public final ComponentData component;
        public final int x, y, w, h, textX, textY;
        public final List<String> lines;
        public final String anchor, asset;
        public final AnimationManager animation;

        private Box(ComponentData c, String root) {
            component = c;
            asset = asset(c);
            anchor = c.getOrigin() == null ? root : origin(c.getOrigin());
            w = size(c.key() + ".width", field(c, "width"));
            h = size(c.key() + ".height", field(c, "height"));
            x = position(field(c, "x"), w, anchor, width, true);
            y = position(field(c, "y"), h, anchor, height, false);
            if ("text".equalsIgnoreCase(c.getType())) {
                TextLayout text = text(c);
                String[] axes = anchor.split("-");
                textX = TextLayout.align(c.getExtraProps().getOrDefault("text-align", axes[0]), w - text.width, true);
                textY = TextLayout.align(c.getExtraProps().getOrDefault("vertical-align", axes[1]), h - text.height, false);
                lines = text.lines;
            } else {
                textX = textY = 0;
                lines = Collections.emptyList();
            }
            animation = "input".equalsIgnoreCase(c.getType()) || c.getAnimation() == null
                    || c.getAnimation().getOnOpenSteps().isEmpty()
                    ? null : new AnimationManager(this, c.getAnimation());
        }

        int animationPosition(String expr, int fallback, boolean horizontal) {
            if (expr == null || expr.trim().isEmpty()) return fallback;
            String value = expr.trim();
            switch (value.toLowerCase(Locale.ROOT)) {
                case "target": return horizontal ? x : y;
                case "left": if (horizontal) return -w; break;
                case "right": if (horizontal) return pixels(width + 1.0); break;
                case "top": if (!horizontal) return -h; break;
                case "bottom": if (!horizontal) return pixels(height + 1.0); break;
                default:
                    int base = horizontal ? width : height;
                    double offset = new UnitResolver(screenW, screenH, () -> base, name -> reference(component, name), value).evaluate();
                    return position(offset, horizontal ? w : h, anchor, base, horizontal);
            }
            throw new IllegalArgumentException("动画方向与坐标轴不符 " + value);
        }
    }
}
