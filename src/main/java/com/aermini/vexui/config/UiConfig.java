package com.aermini.vexui.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class UiConfig {
    private String fileName;
    private Map<String, Object> window = new LinkedHashMap<>();
    private Map<String, Map<String, ComponentData>> groups = new LinkedHashMap<>();
    private Map<String, Map<String, List<String>>> events = new LinkedHashMap<>();
    private boolean noPointer = false;
    private int renderTime = Integer.MAX_VALUE;
    private String origin = "left-top";
    private boolean animTimeMode = false;
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Map<String, Object> getWindow() { return window; }
    public void setWindow(Map<String, Object> window) { this.window = window; }
    public Map<String, Map<String, ComponentData>> getGroups() { return groups; }
    public void setGroups(Map<String, Map<String, ComponentData>> groups) { this.groups = groups; }
    public Map<String, Map<String, List<String>>> getEvents() { return events; }
    public void setEvents(Map<String, Map<String, List<String>>> events) { this.events = events; }
    public boolean isNoPointer() { return noPointer; }
    public void setNoPointer(boolean noPointer) { this.noPointer = noPointer; }
    public int getRenderTime() { return renderTime; }
    public void setRenderTime(int renderTime) { this.renderTime = renderTime; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public boolean isAnimTimeMode() { return animTimeMode; }
    public void setAnimTimeMode(boolean animTimeMode) { this.animTimeMode = animTimeMode; }
    public List<ComponentData> components() {
        List<ComponentData> result = new ArrayList<>();
        groups.values().forEach(group -> result.addAll(group.values()));
        return result;
    }

    public UiConfig copyForOpen() {
        UiConfig copy = new UiConfig();
        copy.fileName = fileName;
        copy.noPointer = noPointer;
        copy.renderTime = renderTime;
        copy.origin = origin;
        copy.animTimeMode = animTimeMode;
        copy.window.putAll(window);
        groups.forEach((groupId, group) -> {
            Map<String, ComponentData> components = new LinkedHashMap<>();
            group.forEach((id, component) -> components.put(id, component.copy()));
            copy.groups.put(groupId, components);
        });
        events.forEach((id, event) -> {
            Map<String, List<String>> commands = new LinkedHashMap<>();
            event.forEach((type, list) -> commands.put(type, new ArrayList<>(list)));
            copy.events.put(id, commands);
        });
        return copy;
    }

    public ComponentData findComponent(String groupId, String reactId) {
        Map<String, ComponentData> group = groups.get(groupId);
        if (group == null) return null;
        return group.get(reactId);
    }
}
