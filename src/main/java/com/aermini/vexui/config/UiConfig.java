package com.aermini.vexui.config;

import java.util.LinkedHashMap;
import java.util.Map;

public class UiConfig {
    private String fileName;
    private Map<String, Object> window = new LinkedHashMap<>();
    private Map<String, Map<String, ComponentData>> groups = new LinkedHashMap<>();
    private Map<String, Map<String, java.util.List<String>>> events = new LinkedHashMap<>();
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
    public Map<String, Map<String, java.util.List<String>>> getEvents() { return events; }
    public void setEvents(Map<String, Map<String, java.util.List<String>>> events) { this.events = events; }
    public boolean isNoPointer() { return noPointer; }
    public void setNoPointer(boolean noPointer) { this.noPointer = noPointer; }
    public int getRenderTime() { return renderTime; }
    public void setRenderTime(int renderTime) { this.renderTime = renderTime; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public boolean isAnimTimeMode() { return animTimeMode; }
    public void setAnimTimeMode(boolean animTimeMode) { this.animTimeMode = animTimeMode; }
    public ComponentData findComponent(String groupId, String reactId) {
        Map<String, ComponentData> group = groups.get(groupId);
        if (group == null) return null;
        return group.get(reactId);
    }
}
