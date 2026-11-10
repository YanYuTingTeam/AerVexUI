package com.aermini.vexui.builder;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.ConfigLoader;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.AnimationManager;
import com.aermini.vexui.engine.DebugLog;
import com.aermini.vexui.engine.PlaceholderEngine;
import com.aermini.vexui.engine.UnitResolver;
import lk.vexview.api.VexViewAPI;
import lk.vexview.gui.VexGui;
import lk.vexview.hud.VexButtonShow;
import lk.vexview.hud.VexImageShow;
import lk.vexview.hud.VexTextShow;
import lk.vexview.gui.components.VexButton;
import lk.vexview.gui.components.VexComponents;
import lk.vexview.gui.components.VexImage;
import lk.vexview.gui.components.VexText;
import org.bukkit.entity.Player;
import java.io.File;
import java.util.*;

public class GuiManager {
    private final AerVexUI plugin;
    private Map<String, UiConfig> loadedConfigs = new LinkedHashMap<>();
    private Map<UUID, UiConfig> openPlayerGuis = new HashMap<>();
    private Map<UUID, List<String>> permanentSmallWindows = new HashMap<>();
    public GuiManager(AerVexUI p) {
        this.plugin = p;
    }

    public void reloadConfigs() {
        DebugLog.init(plugin);
        DebugLog.log("[Reload] debug=" + DebugLog.isEnabled());
        loadedConfigs.clear();
        File uiDir = new File(plugin.getDataFolder(), "ui");
        List<UiConfig> configs = ConfigLoader.loadAllUiConfigs(uiDir);
        for (UiConfig config : configs) {
            loadedConfigs.put(config.getFileName(), config);
            DebugLog.log("[Reload] loaded config: " + config.getFileName()
                + " noPointer=" + config.isNoPointer()
                + " animTimeMode=" + config.isAnimTimeMode()
                + " renderTime=" + config.getRenderTime()
                + " groups=" + config.getGroups().size());
        }
        plugin.getLogger().info("Loaded " + loadedConfigs.size() + " UI configs");
    }

    public UiConfig getConfig(String name) {
        return loadedConfigs.get(name);
    }

    public Collection<UiConfig> getAllConfigs() {
        return loadedConfigs.values();
    }

    public void openGui(Player player, String uiName) {
        UiConfig config = loadedConfigs.get(uiName);
        if (config == null) {
            player.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7UI不存在");
            return;
        }

        DebugLog.log("[OpenGui] player=" + player.getName() + " ui=" + uiName
            + " noPointer=" + config.isNoPointer()
            + " animTimeMode=" + config.isAnimTimeMode()
            + " renderTime=" + config.getRenderTime());

        List<String> hadHudIds = permanentSmallWindows.get(player.getUniqueId());
        boolean sameHud = config.isNoPointer() && hadHudIds != null && openPlayerGuis.get(player.getUniqueId()) == config;
        if (!sameHud) {
            closeSmallWindow(player);
        }

        UnitResolver.resolveUnits(config, player);
        ComponentBuilder.evaluateAllExpressions(config);
        ComponentBuilder.buildAllComponents(config, player);
        Map<String, Object> win = config.getWindow();
        String bgUrl = getString(win, "title", "");
        bgUrl = PlaceholderEngine.replace(bgUrl, player);
        int x = getInt(win, "x", -1);
        int y = getInt(win, "y", -1);
        int w = getInt(win, "width", 200);
        int h = getInt(win, "height", 150);

        List<VexComponents> components = new ArrayList<>();
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                if (comp.isForeverDeleted() || !comp.isVisible()) continue;
                VexComponents vc = comp.getBuiltComponent();
                if (vc != null) {
                    components.add(vc);
                }
            }
        }

        if (config.isNoPointer()) {
            int renderTime = config.getRenderTime();
            int screenW = VexViewAPI.getPlayerClientWindowWidth(player);
            int screenH = VexViewAPI.getPlayerClientWindowHeight(player);
            DebugLog.log("[OpenGui] HUD mode: screenW=" + screenW + " screenH=" + screenH + " renderTime=" + renderTime);
            int idx = 0;
            List<String> hudIds = new ArrayList<>();
            for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
                for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                    ComponentData comp = compEntry.getValue();
                    if (comp.isForeverDeleted() || !comp.isVisible() || comp.getBuiltComponent() == null) {
                        DebugLog.log("[OpenGui] SKIP idx=" + idx + " " + comp.getGroupId() + "." + comp.getReactId()
                            + " deleted=" + comp.isForeverDeleted() + " visible=" + comp.isVisible()
                            + " built=" + (comp.getBuiltComponent() != null));
                        idx++;
                        continue;
                    }
                    String hudId = "aervexui_hud_" + idx;
                    hudIds.add(hudId);
                    boolean hasAnim = comp.getAnimation() != null && !comp.getAnimation().getOnOpenSteps().isEmpty();
                    DebugLog.log("[OpenGui] idx=" + idx + " hudId=" + hudId
                        + " comp=" + comp.getGroupId() + "." + comp.getReactId()
                        + " type=" + comp.getType()
                        + " x=" + comp.getX() + " y=" + comp.getY()
                        + " w=" + comp.getWidth() + " h=" + comp.getHeight()
                        + " hasAnim=" + hasAnim
                        + " vcClass=" + (comp.getBuiltComponent() != null ? comp.getBuiltComponent().getClass().getSimpleName() : "null"));
                    if (!hasAnim) {
                        VexComponents vc = comp.getBuiltComponent();
                        if (vc instanceof VexImage) {
                            VexViewAPI.sendHUD(player, new VexImageShow(hudId, (VexImage) vc, renderTime));
                            DebugLog.log("[OpenGui] >> sendHUD VexImage id=" + hudId + " renderTime=" + renderTime);
                        } else if (vc instanceof VexButton) {
                            VexViewAPI.sendHUD(player, new VexButtonShow(hudId, (VexButton) vc, renderTime));
                            DebugLog.log("[OpenGui] >> sendHUD VexButton id=" + hudId + " renderTime=" + renderTime);
                        } else if (vc instanceof VexText) {
                            VexViewAPI.sendHUD(player, new VexTextShow(hudId, (VexText) vc, renderTime));
                            DebugLog.log("[OpenGui] >> sendHUD VexText id=" + hudId + " renderTime=" + renderTime);
                        }
                    } else {
                        DebugLog.log("[OpenGui] >> defer to AnimationManager id=" + hudId + " animSteps=" + comp.getAnimation().getOnOpenSteps().size());
                        AnimationManager.startAnimation(player, comp, config, screenW, screenH, true, hudId);
                    }
                    idx++;
                }
            }
            permanentSmallWindows.put(player.getUniqueId(), hudIds);
            openPlayerGuis.put(player.getUniqueId(), config);
            DebugLog.log("[OpenGui] HUD open done. totalCompIdx=" + idx);
            return;
        }

        VexGui gui = new VexGui(bgUrl, x, y, w, h, components);
        boolean closable = getBool(win, "closable", true);
        gui.setClosable(closable);

        VexViewAPI.openGui(player, gui);
        openPlayerGuis.put(player.getUniqueId(), config);
        DebugLog.log("[OpenGui] GUI mode opened. compCount=" + components.size());

        int screenW = VexViewAPI.getPlayerClientWindowWidth(player);
        int screenH = VexViewAPI.getPlayerClientWindowHeight(player);
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                if (comp.isForeverDeleted() || !comp.isVisible() || comp.getBuiltComponent() == null) continue;
                if (comp.getAnimation() != null && !comp.getAnimation().getOnOpenSteps().isEmpty()) {
                    AnimationManager.startAnimation(player, comp, config, screenW, screenH, false, null);
                }
            }
        }
    }

    public void onGuiClose(Player player) {
        DebugLog.log("[Close] player=" + player.getName() + " removing from openPlayerGuis");
        openPlayerGuis.remove(player.getUniqueId());
    }

    public UiConfig getPlayerOpenGui(Player player) {
        return openPlayerGuis.get(player.getUniqueId());
    }

    private static String getString(Map<String, Object> map, String key, String def) {
        Object val = map.get(key);
        return val != null ? val.toString() : def;
    }

    private static int getInt(Map<String, Object> map, String key, int def) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); } catch (Exception e) { return def; }
    }

    private static boolean getBool(Map<String, Object> map, String key, boolean def) {
        Object val = map.get(key);
        if (val instanceof Boolean) return (Boolean) val;
        if (val != null) return Boolean.parseBoolean(val.toString());
        return def;
    }

    public List<String> getPermanentSmallWindow(Player player) {
        return permanentSmallWindows.get(player.getUniqueId());
    }

    public void closeSmallWindow(Player player) {
        DebugLog.log("[CloseSmallWindow] player=" + player.getName() + " hadWindow=" + permanentSmallWindows.containsKey(player.getUniqueId()));
        AnimationManager.stopAll(player);
        UUID uid = player.getUniqueId();
        List<String> hudIds = permanentSmallWindows.remove(uid);
        if (hudIds == null) return;
        for (String hudId : hudIds) {
            VexViewAPI.removeHUD(player, hudId);
        }
    }

    public void closeAllSmallWindows() {
        for (Map.Entry<UUID, List<String>> entry : permanentSmallWindows.entrySet()) {
            Player p = plugin.getServer().getPlayer(entry.getKey());
            if (p != null && p.isOnline()) {
                for (String hudId : entry.getValue()) {
                    VexViewAPI.removeHUD(p, hudId);
                }
            }
        }
        permanentSmallWindows.clear();
        for (UUID uid : openPlayerGuis.keySet()) {
            Player p = plugin.getServer().getPlayer(uid);
            if (p != null && p.isOnline()) {
                AnimationManager.stopAll(p);
            }
        }
    }
}
