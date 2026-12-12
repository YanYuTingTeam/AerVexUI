package com.aermini.vexui.engine;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.logging.Logger;

public class EventExecutor {
    private static AerVexUI plugin;
    private static GuiManager manager;
    public static void init(AerVexUI p, GuiManager guiManager) {
        plugin = p;
        manager = guiManager;
    }

    public static void executeLifecycle(Player player, UiConfig config, String event) {
        if (config == null) return;
        boolean opening = event.equals("onOpen");
        for (ComponentData comp : config.components()) {
            if (opening && manager.getPlayerOpenGui(player) != config) break;
            if (comp.isForeverDeleted()) continue;
            List<String> commands = comp.getEvent().get(event);
            if (commands != null) execute(player, resolveEventCommands(commands, config), config, opening);
        }
    }

    public static void execute(Player player, List<String> commands, UiConfig config) {
        execute(player, commands, config, false);
    }

    private static void execute(Player player, List<String> commands, UiConfig config, boolean opening) {
        if (commands == null || commands.isEmpty()) return;

        List<EventParser.CommandEntry> entries;
        try {
            entries = EventParser.parse(commands);
        } catch (IllegalArgumentException ex) {
            warn(config, ex);
            return;
        }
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
            executeCommand(player, entry, config, opening);
        }
    }

    private static void executeCommand(Player player, EventParser.CommandEntry entry, UiConfig config, boolean opening) {
        String type = entry.getType();
        List<String> parts = entry.getParts();
        try {
            switch (type) {
                case "-open":
                case "-close": {
                    String id = String.join(" ", parts).trim();
                    if (id.contains("%")) id = PlaceholderEngine.replace(id, player).trim();
                    if (id.isEmpty()) id = config.getFileName();
                    if (type.equals("-close")) {
                        manager.closeGui(player, id);
                    } else if (!opening || !id.equals(config.getFileName())) {
                        // Opening the same UI from its own onOpen would repeat on every client acknowledgement.
                        manager.openFromEvent(player, id);
                    }
                    break;
                }
                case "-set":
                case "-create":
                case "-delete":
                case "-refresh":
                case "-vis":
                    componentCommand(player, type, parts, config);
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
            warn(config, e);
        }
    }

    private static void warn(UiConfig config, Exception failure) {
        Logger logger = plugin == null ? Logger.getLogger("AerVexUI") : plugin.getLogger();
        logger.warning("[Event] " + config.getFileName() + " -> " + failure.getMessage());
    }

    private static void componentCommand(Player player, String command, List<String> parts, UiConfig config) {
        String group = EventParser.getFlag(parts, "-g");
        String id = EventParser.getFlag(parts, "-r");
        if (group == null || id == null) return;
        Map<String, String> flags = EventParser.extractFlags(parts);
        ComponentData current = config.findComponent(group, id);
        ComponentData c;
        if (command.equals("-create")) {
            c = new ComponentData();
            c.setGroupId(group);
            c.setReactId(id);
            c.setType(flags.getOrDefault("--type", "image"));
            if (config.isNoPointer() && "input".equalsIgnoreCase(c.getType()))
                throw new IllegalArgumentException("HUD 不支持输入框");
            c.setXExpr("0");
            c.setYExpr("0");
            if (!"text".equalsIgnoreCase(c.getType())) {
                c.setWidthExpr("50");
                c.setHeightExpr("50");
            }
        } else {
            if (current == null || current.isForeverDeleted()) return;
            c = current.copy();
        }
        switch (command) {
            case "-delete":
                c.setVisible(false);
                c.setForeverDeleted(parts.contains("forever"));
                break;
            case "-vis":
                String value = parts.get(parts.size() - 1);
                c.setVisible("true".equalsIgnoreCase(value) || "show".equalsIgnoreCase(value));
                break;
            case "-set":
            case "-create":
                for (Map.Entry<String, String> flag : flags.entrySet()) {
                    String raw = flag.getValue();
                    switch (flag.getKey()) {
                        case "--x": c.setXExpr(PlaceholderEngine.replace(raw, player)); break;
                        case "--y": c.setYExpr(PlaceholderEngine.replace(raw, player)); break;
                        case "--width": c.setWidthExpr(PlaceholderEngine.replace(raw, player)); break;
                        case "--height": c.setHeightExpr(PlaceholderEngine.replace(raw, player)); break;
                        case "--origin": c.setOrigin(raw); break;
                        case "--url": case "--assets": c.setAssets(raw); break;
                        case "--url2": case "--assets2": c.setAssets2(raw); break;
                        case "--name": c.setName(raw); break;
                        case "--text": c.setText(Collections.singletonList(raw)); break;
                        case "--scale": c.setScale(Double.parseDouble(raw)); break;
                        case "--color": c.setColor(raw); break;
                        case "--opacity": c.setOpacity(Double.parseDouble(raw)); break;
                        case "--id": c.setId(Integer.parseInt(raw)); break;
                        case "--maxString": c.setMaxString(Integer.parseInt(raw)); break;
                        case "--original-width": case "--original-height":
                        case "--wrap": case "--text-align": case "--vertical-align":
                            c.getExtraProps().put(flag.getKey().substring(2), raw);
                            break;
                        case "--event": resolveEventRef(raw, c, config); break;
                    }
                }
                break;
        }
        manager.update(player, config, c);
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
        if (ref.startsWith("events.")) ref = ref.substring(7);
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

    public static List<String> resolveEventCommands(List<String> cmds, UiConfig config) {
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
