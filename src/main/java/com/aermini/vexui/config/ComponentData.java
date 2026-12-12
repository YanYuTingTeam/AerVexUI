package com.aermini.vexui.config;

import com.aermini.vexui.engine.AnimationData;
import lk.vexview.gui.components.VexComponents;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ComponentData {
    private String groupId;
    private String reactId;
    private String origin;
    private String xExpr;
    private String yExpr;
    private String widthExpr;
    private String heightExpr;
    private int x;
    private int y;
    private int width;
    private int height;
    private String type;
    private String assets;
    private String assets2;
    private List<String> text = new ArrayList<>();
    private double scale = 1.0;
    private int id;
    private int maxString = 50;
    private String name;
    private Map<String, List<String>> event = new LinkedHashMap<>();
    private Map<String, String> extraProps = new LinkedHashMap<>();
    private boolean visible = true;
    private boolean foreverDeleted = false;
    private transient VexComponents builtComponent;
    private String color;
    private double opacity = 1.0;
    private AnimationData animation;

    public String key() { return groupId + "." + reactId; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }

    /** Copy declarations only. Coordinates and VexView objects belong to one rendering. */
    public ComponentData copy() {
        ComponentData c = new ComponentData();
        c.groupId = groupId;
        c.reactId = reactId;
        c.origin = origin;
        c.xExpr = xExpr;
        c.yExpr = yExpr;
        c.widthExpr = widthExpr;
        c.heightExpr = heightExpr;
        c.type = type;
        c.assets = assets;
        c.assets2 = assets2;
        c.text = new ArrayList<>(text);
        c.scale = scale;
        c.id = id;
        c.maxString = maxString;
        c.name = name;
        event.forEach((key, commands) -> c.event.put(key, new ArrayList<>(commands)));
        c.extraProps.putAll(extraProps);
        c.color = color;
        c.opacity = opacity;
        c.animation = animation == null ? null : animation.copy();
        c.visible = visible;
        c.foreverDeleted = foreverDeleted;
        return c;
    }

    public String getGroupId() { return groupId; }
    public void setGroupId(String groupId) { this.groupId = groupId; }

    public String getReactId() { return reactId; }
    public void setReactId(String reactId) { this.reactId = reactId; }

    public String getXExpr() { return xExpr; }
    public void setXExpr(String xExpr) { this.xExpr = xExpr; }

    public String getYExpr() { return yExpr; }
    public void setYExpr(String yExpr) { this.yExpr = yExpr; }

    public String getWidthExpr() { return widthExpr; }
    public void setWidthExpr(String widthExpr) { this.widthExpr = widthExpr; }

    public String getHeightExpr() { return heightExpr; }
    public void setHeightExpr(String heightExpr) { this.heightExpr = heightExpr; }

    public int getX() { return x; }
    public void setX(int x) { this.x = x; }

    public int getY() { return y; }
    public void setY(int y) { this.y = y; }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getAssets() { return assets; }
    public void setAssets(String assets) { this.assets = assets; }

    public String getAssets2() { return assets2; }
    public void setAssets2(String assets2) { this.assets2 = assets2; }

    public List<String> getText() { return text; }
    public void setText(List<String> text) { this.text = text; }

    public double getScale() { return scale; }
    public void setScale(double scale) { this.scale = scale; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getMaxString() { return maxString; }
    public void setMaxString(int maxString) { this.maxString = maxString; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Map<String, List<String>> getEvent() { return event; }
    public void setEvent(Map<String, List<String>> event) { this.event = event; }

    public Map<String, String> getExtraProps() { return extraProps; }
    public void setExtraProps(Map<String, String> extraProps) { this.extraProps = extraProps; }

    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public boolean isForeverDeleted() { return foreverDeleted; }
    public void setForeverDeleted(boolean foreverDeleted) { this.foreverDeleted = foreverDeleted; }

    public VexComponents getBuiltComponent() { return builtComponent; }
    public void setBuiltComponent(VexComponents builtComponent) { this.builtComponent = builtComponent; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public double getOpacity() { return opacity; }
    public void setOpacity(double opacity) { this.opacity = opacity; }

    public AnimationData getAnimation() { return animation; }
    public void setAnimation(AnimationData animation) { this.animation = animation; }
}
