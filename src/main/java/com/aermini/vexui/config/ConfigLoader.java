package com.aermini.vexui.config;

import com.aermini.vexui.engine.AnimationData;
import com.aermini.vexui.engine.DebugLog;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import java.io.File;
import java.util.*;

public class ConfigLoader {
    private static Plugin plugin;
    public static void init(Plugin p) {plugin = p;}

    public static List<UiConfig> loadAllUiConfigs(File uiDir) {
        List<UiConfig> configs = new ArrayList<>();
        if (!uiDir.exists()) {
            uiDir.mkdirs();
            return configs;
        }
        File[] files = uiDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return configs;
        for (File file : files) {
            try {
                UiConfig config = loadUiConfig(file);
                if (config != null) {
                    configs.add(config);
                }
            } catch (Exception e) {
                plugin.getLogger().warning("加载UI失败 -> " + file.getName());
                e.printStackTrace();
            }
        }
        return configs;
    }

    @SuppressWarnings("unchecked")
    public static UiConfig loadUiConfig(File file) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        UiConfig config = new UiConfig();
        config.setFileName(file.getName().replace(".yml", ""));

        config.setNoPointer(yaml.getBoolean("no-pointer", false));
        Object rtObj = yaml.get("render-time");
        if (rtObj instanceof String && "animtime".equalsIgnoreCase((String) rtObj)) {
            config.setAnimTimeMode(true);
            config.setRenderTime(Integer.MAX_VALUE);
            DebugLog.log("[ConfigLoad] " + config.getFileName() + ": render-time=animtime -> animTimeMode=true renderTime=MAX");
        } else {
            config.setRenderTime(yaml.getInt("render-time", Integer.MAX_VALUE));
            DebugLog.log("[ConfigLoad] " + config.getFileName() + ": render-time=" + config.getRenderTime());
        }
        config.setOrigin(yaml.getString("origin", "left-top"));
        DebugLog.log("[ConfigLoad] " + config.getFileName() + ": noPointer=" + config.isNoPointer() + " origin=" + config.getOrigin());

        ConfigurationSection windowSec = yaml.getConfigurationSection("window");
        if (windowSec != null) {
            Map<String, Object> window = new LinkedHashMap<>();
            for (String key : windowSec.getKeys(false)) {
                window.put(key, windowSec.get(key));
            }
            config.setWindow(window);
        }

        ConfigurationSection groupsSec = yaml.getConfigurationSection("groups");
        if (groupsSec != null) {
            Map<String, Map<String, ComponentData>> groups = new LinkedHashMap<>();
            for (String groupId : groupsSec.getKeys(false)) {
                ConfigurationSection groupSec = groupsSec.getConfigurationSection(groupId);
                if (groupSec == null) continue;
                Map<String, ComponentData> components = new LinkedHashMap<>();
                for (String reactId : groupSec.getKeys(false)) {
                    ConfigurationSection compSec = groupSec.getConfigurationSection(reactId);
                    if (compSec == null) continue;
                    ComponentData comp = parseComponent(compSec, groupId, reactId);
                    components.put(reactId, comp);
                }
                groups.put(groupId, components);
            }
            config.setGroups(groups);
        }

        ConfigurationSection eventsSec = yaml.getConfigurationSection("events");
        if (eventsSec != null) {
            Map<String, Map<String, List<String>>> events = new LinkedHashMap<>();
            for (String eventId : eventsSec.getKeys(false)) {
                ConfigurationSection eventSec = eventsSec.getConfigurationSection(eventId);
                if (eventSec == null) continue;
                Map<String, List<String>> eventMap = new LinkedHashMap<>();
                for (String eventType : eventSec.getKeys(false)) {
                    List<String> commands = eventSec.getStringList(eventType);
                    eventMap.put(eventType, commands);
                }
                events.put(eventId, eventMap);
            }
            config.setEvents(events);
        }
        return config;
    }

    @SuppressWarnings("unchecked")
    private static ComponentData parseComponent(ConfigurationSection sec, String groupId, String reactId) {
        ComponentData comp = new ComponentData();
        comp.setGroupId(groupId);
        comp.setReactId(reactId);
        comp.setOrigin(sec.getString("origin"));
        comp.setXExpr(sec.getString("x", "0"));
        comp.setYExpr(sec.getString("y", "0"));
        comp.setWidthExpr(sec.getString("width"));
        comp.setHeightExpr(sec.getString("height"));
        comp.setType(sec.getString("type", "image"));
        comp.setAssets(sec.getString("assets", null));
        comp.setAssets2(sec.getString("assets2", null));
        comp.setScale(Double.parseDouble(sec.getString("scale", "1.0")));
        comp.setId(sec.getInt("id", 0));
        comp.setMaxString(sec.getInt("maxString", 50));
        comp.setName(sec.getString("name", null));
        comp.setColor(sec.getString("color", null));
        comp.setOpacity(sec.getDouble("opacity", 1.0));

        List<String> textList = sec.getStringList("text");
        if (textList == null || textList.isEmpty()) {
            String singleText = sec.getString("text");
            if (singleText != null) {
                textList = Collections.singletonList(singleText);
            }
        }
        comp.setText(textList != null ? textList : new ArrayList<>());

        ConfigurationSection animSec = sec.getConfigurationSection("animation");
        if (animSec != null) {
            comp.setAnimation(parseAnimation(animSec));
            DebugLog.log("[ConfigLoad] comp=" + groupId + "." + reactId + ": animation parsed, steps=" + comp.getAnimation().getOnOpenSteps().size());
        }

        ConfigurationSection eventSec = sec.getConfigurationSection("event");
        if (eventSec != null) {
            Map<String, List<String>> eventMap = new LinkedHashMap<>();
            for (String eventType : eventSec.getKeys(false)) {
                List<String> cmds = eventSec.getStringList(eventType);
                if (cmds == null || cmds.isEmpty()) {
                    String ref = eventSec.getString(eventType);
                    if (ref != null) {
                        eventMap.put(eventType, Collections.singletonList("@ref:" + ref));
                    }
                } else {
                    eventMap.put(eventType, cmds);
                }
            }
            comp.setEvent(eventMap);
        }

        Set<String> standardKeys = new HashSet<>(Arrays.asList(
            "x", "y", "width", "height", "origin", "type", "assets", "assets2",
            "text", "scale", "id", "maxString", "name", "event", "color", "opacity", "animation"
        ));
        for (String key : sec.getKeys(false)) {
            if (!standardKeys.contains(key)) {
                comp.getExtraProps().put(key, sec.getString(key, ""));
            }
        }
        return comp;
    }

    private static AnimationData parseAnimation(ConfigurationSection animSec) {
        AnimationData animData = new AnimationData();
        List<Map<?, ?>> stepMaps = animSec.getMapList("onOpen");
        if (stepMaps != null && !stepMaps.isEmpty()) {
            List<AnimationData.AnimStep> steps = new ArrayList<>();
            int stepIdx = 0;
            for (Map<?, ?> map : stepMaps) {
                AnimationData.AnimStep step = new AnimationData.AnimStep();
                step.setType(getStringFromMap(map, "type", "slide"));
                step.setFromX(getStringFromMap(map, "from-x", null));
                step.setFromY(getStringFromMap(map, "from-y", null));
                step.setToX(getStringFromMap(map, "to-x", null));
                step.setToY(getStringFromMap(map, "to-y", null));
                step.setDuration(getIntFromMap(map, "duration", 20));
                step.setEasing(getStringFromMap(map, "easing", "linear"));
                step.setDelay(getIntFromMap(map, "delay", 0));
                DebugLog.log("[ConfigLoad] animStep[" + stepIdx + "]: type=" + step.getType()
                    + " fromX=" + step.getFromX() + " fromY=" + step.getFromY()
                    + " toX=" + step.getToX() + " toY=" + step.getToY()
                    + " dur=" + step.getDuration() + " easing=" + step.getEasing() + " delay=" + step.getDelay());
                stepIdx++;
                Object argsObj = map.get("easing-args");
                if (argsObj instanceof List) {
                    List<?> argsList = (List<?>) argsObj;
                    double[] args = new double[argsList.size()];
                    for (int i = 0; i < argsList.size(); i++) {
                        Object item = argsList.get(i);
                        if (item instanceof Number) {
                            args[i] = ((Number) item).doubleValue();
                        }
                    }
                    step.setEasingArgs(args);
                }
                steps.add(step);
            }
            animData.setOnOpenSteps(steps);
        }
        return animData;
    }

    private static String getStringFromMap(Map<?, ?> map, String key, String def) {
        Object val = map.get(key);
        return val != null ? val.toString() : def;
    }

    private static int getIntFromMap(Map<?, ?> map, String key, int def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        if (val != null) {
            try { return Integer.parseInt(val.toString()); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }
}
