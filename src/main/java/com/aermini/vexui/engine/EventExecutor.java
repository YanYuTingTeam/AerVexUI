package com.aermini.vexui.engine;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.ColorBlockCache;
import lk.vexview.api.VexViewAPI;
import lk.vexview.gui.OpenedVexGui;
import lk.vexview.gui.components.*;
import lk.vexview.gui.components.DynamicComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;

public class EventExecutor {
    private static AerVexUI plugin;
    public EventExecutor() {}
    public static void setPlugin(AerVexUI p) {
        plugin = p;
    }
    public static void execute(Player player, List<String> commands, UiConfig config) {
        if (commands == null || commands.isEmpty()) return;

        List<EventParser.CommandEntry> entries = EventParser.parse(commands);
        Deque<IfContext> ifStack = new ArrayDeque<>();

        for (EventParser.CommandEntry entry : entries) {
            String type = entry.getType();
            if (type.equals("--if")) {
                String javaExpr = entry.getParts().isEmpty() ? "" : entry.getParts().get(0);
                Map<String, Object> bindings = new HashMap<>();
                bindings.put("player", player);
                bindings.put("Bukkit", Bukkit.class);
                bindings.put("plugin", plugin);
                boolean result = ExprEngine.evaluateCondition(javaExpr, bindings);
                ifStack.push(new IfContext(result, false));
                continue;
            }
            if (type.equals("--else")) {
                if (!ifStack.isEmpty()) {
                    IfContext ctx = ifStack.peek();
                    if (!ctx.conditionMet && !ctx.elseMatched) {
                        ctx.elseMatched = true;
                    }
                }
                continue;
            }
            if (type.equals("--exitif")) {
                if (!ifStack.isEmpty()) {
                    ifStack.pop();
                }
                continue;
            }
            boolean shouldExec = true;
            for (IfContext ctx : ifStack) {
                if (!ctx.shouldExecute()) {
                    shouldExec = false;
                    break;
                }
            }
            if (!shouldExec) continue;
            executeCommand(player, entry, config);
        }
    }

    private static void executeCommand(Player player, EventParser.CommandEntry entry, UiConfig config) {
        String type = entry.getType();
        List<String> parts = entry.getParts();
        try {
            switch (type) {
                case "-set":
                    executeSet(player, parts, config);
                    break;
                case "-create":
                    executeCreate(player, parts, config);
                    break;
                case "-delete":
                    executeDelete(player, parts, config);
                    break;
                case "-refresh":
                    executeRefresh(player, parts, config);
                    break;
                case "-vis":
                    executeVis(player, parts, config);
                    break;
                case "-console":
                    executeConsole(player, parts);
                    break;
                case "-cmd":
                    executeCmd(player, parts);
                    break;
                case "-msg":
                    executeMsg(player, parts);
                    break;
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Error executing command: " + entry.getRawLine());
            e.printStackTrace();
        }
    }

    private static void executeSet(Player player, List<String> parts, UiConfig config) {
        String groupId = EventParser.getFlag(parts, "-g");
        String reactId = EventParser.getFlag(parts, "-r");
        if (groupId == null || reactId == null) return;

        ComponentData comp = config.findComponent(groupId, reactId);
        if (comp == null) return;

        Map<String, String> flags = EventParser.extractFlags(parts);
        VexComponents vc = comp.getBuiltComponent();

        for (Map.Entry<String, String> f : flags.entrySet()) {
            String key = f.getKey();
            String val = PlaceholderEngine.replace(f.getValue(), player);
            if (vc instanceof VexImage && key.equals("--url")) {
                ((VexImage) vc).setUrl(val);
                comp.setAssets(val);
            } else if (vc instanceof VexImage && key.equals("--width")) {
                ((VexImage) vc).setXs(parseInt(val));
                comp.setWidth(parseInt(val));
            } else if (vc instanceof VexImage && key.equals("--height")) {
                ((VexImage) vc).setYs(parseInt(val));
                comp.setHeight(parseInt(val));
            } else if (vc instanceof VexButton && key.equals("--url")) {
                ((VexButton) vc).setUrl(val);
                comp.setAssets(val);
            } else if (vc instanceof VexButton && key.equals("--url2")) {
                ((VexButton) vc).setUrl2(val);
                comp.setAssets2(val);
            } else if (vc instanceof VexButton && key.equals("--name")) {
                ((VexButton) vc).setName(val);
            } else if (key.equals("--x")) {
                if (vc instanceof VexImage) ((VexImage) vc).setX(parseInt(val));
                else if (vc instanceof VexButton) ((VexButton) vc).setX(parseInt(val));
                comp.setX(parseInt(val));
            } else if (key.equals("--y")) {
                if (vc instanceof VexImage) ((VexImage) vc).setY(parseInt(val));
                else if (vc instanceof VexButton) ((VexButton) vc).setY(parseInt(val));
                comp.setY(parseInt(val));
            }
        }
    }

    private static void executeCreate(Player player, List<String> parts, UiConfig config) {
        String groupId = EventParser.getFlag(parts, "-g");
        String reactId = EventParser.getFlag(parts, "-r");
        if (groupId == null || reactId == null) return;

        ComponentData existing = config.findComponent(groupId, reactId);
        if (existing != null && existing.getBuiltComponent() != null) {
            executeDelete(player, Arrays.asList("-g", groupId, "-r", reactId, "forever"), config);
        }

        Map<String, String> flags = EventParser.extractFlags(parts);
        ComponentData comp = new ComponentData();
        comp.setGroupId(groupId);
        comp.setReactId(reactId);
        comp.setType(flags.getOrDefault("--type", "image"));
        comp.setAssets(flags.get("--assets"));
        comp.setAssets2(flags.get("--assets2"));
        comp.setName(flags.get("--name"));
        comp.setXExpr(flags.getOrDefault("--x", "0"));
        comp.setYExpr(flags.getOrDefault("--y", "0"));
        comp.setWidthExpr(flags.getOrDefault("--width", "50"));
        comp.setHeightExpr(flags.getOrDefault("--height", "50"));
        comp.setX(ExprEngine.evaluate(comp.getXExpr(), config));
        comp.setY(ExprEngine.evaluate(comp.getYExpr(), config));
        comp.setWidth(ExprEngine.evaluate(comp.getWidthExpr(), config));
        comp.setHeight(ExprEngine.evaluate(comp.getHeightExpr(), config));

        String textVal = flags.get("--text");
        if (textVal != null) {
            comp.setText(Collections.singletonList(textVal));
        }
        String eventRef = flags.get("--event");
        if (eventRef != null) {
            resolveEventRef(eventRef, comp, config);
        }

        VexComponents vc = buildComponent(comp, player, config);
        if (vc == null) return;
        comp.setBuiltComponent(vc);
        comp.setVisible(true);
        config.getGroups().computeIfAbsent(groupId, k -> new LinkedHashMap<>()).put(reactId, comp);
        OpenedVexGui opened = VexViewAPI.getPlayerCurrentGui(player);
        if (opened != null) {
            addToOpenedGui(opened, vc);
        }
    }

    private static void executeDelete(Player player, List<String> parts, UiConfig config) {
        String groupId = EventParser.getFlag(parts, "-g");
        String reactId = EventParser.getFlag(parts, "-r");
        if (groupId == null || reactId == null) return;

        ComponentData comp = config.findComponent(groupId, reactId);
        if (comp == null || comp.getBuiltComponent() == null) return;

        boolean forever = parts.contains("forever");

        OpenedVexGui opened = VexViewAPI.getPlayerCurrentGui(player);
        if (opened != null) {
            removeFromOpenedGui(opened, comp.getBuiltComponent());
        }

        comp.setVisible(false);
        if (forever) {
            comp.setForeverDeleted(true);
        }
    }

    private static void executeRefresh(Player player, List<String> parts, UiConfig config) {
        String groupId = EventParser.getFlag(parts, "-g");
        String reactId = EventParser.getFlag(parts, "-r");
        if (groupId == null || reactId == null) return;

        ComponentData comp = config.findComponent(groupId, reactId);
        if (comp == null || !comp.isVisible()) return;

        OpenedVexGui opened = VexViewAPI.getPlayerCurrentGui(player);
        if (opened != null) {
            if (comp.getBuiltComponent() != null) {
                removeFromOpenedGui(opened, comp.getBuiltComponent());
            }
            VexComponents vc = buildComponent(comp, player, config);
            if (vc != null) {
                comp.setBuiltComponent(vc);
                addToOpenedGui(opened, vc);
            }
        }
    }

    private static void executeVis(Player player, List<String> parts, UiConfig config) {
        String groupId = EventParser.getFlag(parts, "-g");
        String reactId = EventParser.getFlag(parts, "-r");
        if (groupId == null || reactId == null) return;

        ComponentData comp = config.findComponent(groupId, reactId);
        if (comp == null) return;

        String visStr = parts.isEmpty() ? "true" : parts.get(parts.size() - 1);
        boolean show = visStr.equalsIgnoreCase("true") || visStr.equalsIgnoreCase("show");

        if (show == comp.isVisible()) return;

        OpenedVexGui opened = VexViewAPI.getPlayerCurrentGui(player);
        if (opened == null) return;

        if (show) {
            VexComponents vc = buildComponent(comp, player, config);
            if (vc != null) {
                comp.setBuiltComponent(vc);
                comp.setVisible(true);
                addToOpenedGui(opened, vc);
            }
        } else {
            if (comp.getBuiltComponent() != null) {
                removeFromOpenedGui(opened, comp.getBuiltComponent());
            }
            comp.setVisible(false);
        }
    }

    private static void executeConsole(Player player, List<String> parts) {
        if (parts.isEmpty()) return;
        String cmd = PlaceholderEngine.replace(parts.get(0), player);
        try {
            Bukkit.getScheduler().callSyncMethod(plugin, () -> {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
                return null;
            });
        } catch (Exception e) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }
    }

    private static void executeCmd(Player player, List<String> parts) {
        if (parts.size() < 2) return;
        String mode = parts.get(0);
        String cmd = PlaceholderEngine.replace(parts.get(1), player);

        if (mode.equalsIgnoreCase("op")) {
            boolean wasOp = player.isOp();
            try {
                player.setOp(true);
                player.performCommand(cmd);
            } finally {
                player.setOp(wasOp);
            }
        } else {
            player.performCommand(cmd);
        }
    }

    private static void executeMsg(Player player, List<String> parts) {
        if (parts.isEmpty()) return;
        String msg = PlaceholderEngine.replace(parts.get(0), player);
        player.sendMessage(msg.replace("&", "\u00A7"));
    }

    private static void resolveEventRef(String ref, ComponentData comp, UiConfig config) {
        if (ref.contains(".")) {
            String[] parts = ref.split("\\.");
            if (parts.length >= 3) {
                String gId = parts[0];
                String rId = parts[1];
                String eType = parts[2];
                ComponentData other = config.findComponent(gId, rId);
                if (other != null && other.getEvent().containsKey(eType)) {
                    comp.getEvent().put(eType, other.getEvent().get(eType));
                }
            }
        } else {
            Map<String, List<String>> eventDef = config.getEvents().get(ref);
            if (eventDef != null) {
                comp.getEvent().putAll(eventDef);
            }
        }
    }

    public static VexComponents buildComponent(ComponentData comp, Player player, UiConfig config) {
        String type = comp.getType() != null ? comp.getType().toLowerCase() : "image";
        String assets = comp.getAssets();

        DebugLog.log("[BuildComp] comp=" + comp.getGroupId() + "." + comp.getReactId()
            + " type=" + type + " x=" + comp.getX() + " y=" + comp.getY()
            + " w=" + comp.getWidth() + " h=" + comp.getHeight());

        switch (type) {
            case "color": {
                String color = comp.getColor();
                if (color == null) {
                    DebugLog.warn("[BuildComp] color component has no color! comp=" + comp.getGroupId() + "." + comp.getReactId());
                    return null;
                }
                String url = ColorBlockCache.getUrl(color, comp.getOpacity());
                DebugLog.log("[BuildComp] color block: color=" + color + " opacity=" + comp.getOpacity() + " urlLen=" + url.length());
                return new VexImage(url, comp.getX(), comp.getY(), comp.getWidth(), comp.getHeight());
            }
            case "image": {
                if (assets == null) return null;
                assets = PlaceholderEngine.replace(assets, player);
                return new VexImage(assets, comp.getX(), comp.getY(), comp.getWidth(), comp.getHeight());
            }
            case "button": {
                if (assets == null) return null;
                assets = PlaceholderEngine.replace(assets, player);
                String assets2 = comp.getAssets2() != null ? PlaceholderEngine.replace(comp.getAssets2(), player) : assets;
                String btnName = comp.getName() != null ? PlaceholderEngine.replace(comp.getName(), player) : "";
                VexButton btn = new VexButton(comp.getReactId(), btnName, assets, assets2,
                        comp.getX(), comp.getY(), comp.getWidth(), comp.getHeight());
                List<String> onClickCmds = comp.getEvent().get("onClick");
                if (onClickCmds != null) {
                    btn.setFunction(p -> {
                        List<String> resolved = resolveEventCommands(onClickCmds, config);
                        EventExecutor.execute(p, resolved, config);
                    });
                }
                return btn;
            }
            case "text": {
                List<String> textLines = PlaceholderEngine.replaceList(comp.getText(), player);
                return new VexText(comp.getX(), comp.getY(), textLines, comp.getScale());
            }
            case "input": {
                String preText = comp.getText().isEmpty() ? "" : PlaceholderEngine.replace(comp.getText().get(0), player);
                return new VexTextField(comp.getX(), comp.getY(), comp.getWidth(), comp.getHeight(),
                        comp.getMaxString(), comp.getId(), preText);
            }
            default:
                return null;
        }
    }

    private static List<String> resolveEventCommands(List<String> cmds, UiConfig config) {
        List<String> resolved = new ArrayList<>();
        for (String cmd : cmds) {
            if (cmd.startsWith("@ref:")) {
                String ref = cmd.substring(5);
                if (ref.contains(".")) {
                    String[] parts = ref.split("\\.");
                    if (parts.length >= 3) {
                        ComponentData other = config.findComponent(parts[0], parts[1]);
                        if (other != null) {
                            List<String> refCmds = other.getEvent().get(parts[2]);
                            if (refCmds != null) resolved.addAll(refCmds);
                        }
                    }
                } else {
                    Map<String, List<String>> eventDef = config.getEvents().get(ref);
                    if (eventDef != null) {
                        for (List<String> v : eventDef.values()) {
                            resolved.addAll(v);
                        }
                    }
                }
            } else {
                resolved.add(cmd);
            }
        }
        return resolved;
    }

    private static void addToOpenedGui(OpenedVexGui opened, VexComponents vc) {
        if (vc instanceof DynamicComponent) {
            opened.addDynamicComponent((DynamicComponent) vc);
        }
    }

    private static void removeFromOpenedGui(OpenedVexGui opened, VexComponents vc) {
        if (vc instanceof DynamicComponent) {
            opened.removeDynamicComponent((DynamicComponent) vc);
        }
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }

    private static class IfContext {
        boolean conditionMet;
        boolean elseMatched;

        IfContext(boolean conditionMet, boolean elseMatched) {
            this.conditionMet = conditionMet;
            this.elseMatched = elseMatched;
        }

        boolean shouldExecute() {
            if (conditionMet) return !elseMatched;
            return elseMatched;
        }
    }
}
