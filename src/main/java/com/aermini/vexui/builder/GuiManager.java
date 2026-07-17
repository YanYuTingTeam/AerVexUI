package com.aermini.vexui.builder;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.ConfigLoader;
import com.aermini.vexui.config.UiConfig;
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
    private Map<UUID, UiConfig> permanentSmallWindows = new HashMap<>();
    public GuiManager(AerVexUI p) {
        this.plugin = p;
    }

    public void reloadConfigs() {
        loadedConfigs.clear();
        File uiDir = new File(plugin.getDataFolder(), "ui");
        List<UiConfig> configs = ConfigLoader.loadAllUiConfigs(uiDir);
        for (UiConfig config : configs) {
            loadedConfigs.put(config.getFileName(), config);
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

        closeSmallWindow(player);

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
            int idx = 0;
            for (VexComponents vc : components) {
                String id = "aervexui_hud_" + idx;
                if (vc instanceof VexImage) {
                    VexImageShow show = new VexImageShow(id, (VexImage) vc, renderTime);
                    VexViewAPI.sendHUD(player, show);
                } else if (vc instanceof VexButton) {
                    VexButtonShow show = new VexButtonShow(id, (VexButton) vc, renderTime);
                    VexViewAPI.sendHUD(player, show);
                } else if (vc instanceof VexText) {
                    VexTextShow show = new VexTextShow(id, (VexText) vc, renderTime);
                    VexViewAPI.sendHUD(player, show);
                }
                idx++;
            }
            permanentSmallWindows.put(player.getUniqueId(), config);
            openPlayerGuis.put(player.getUniqueId(), config);
            return;
        }

        VexGui gui = new VexGui(bgUrl, x, y, w, h, components);
        boolean closable = getBool(win, "closable", true);
        gui.setClosable(closable);

        VexViewAPI.openGui(player, gui);
        openPlayerGuis.put(player.getUniqueId(), config);
    }

    public void onGuiClose(Player player) {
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

    public UiConfig getPermanentSmallWindow(Player player) {
        return permanentSmallWindows.get(player.getUniqueId());
    }

    public void closeSmallWindow(Player player) {
        UUID uid = player.getUniqueId();
        if (!permanentSmallWindows.containsKey(uid)) return;
        for (int i = 0; i < 200; i++) {
            VexViewAPI.removeHUD(player, "aervexui_hud_" + i);
        }
        permanentSmallWindows.remove(uid);
    }

    public void closeAllSmallWindows() {
        for (UUID uid : permanentSmallWindows.keySet()) {
            Player p = plugin.getServer().getPlayer(uid);
            if (p != null && p.isOnline()) {
                for (int i = 0; i < 200; i++) {
                    VexViewAPI.removeHUD(p, "aervexui_hud_" + i);
                }
            }
        }
        permanentSmallWindows.clear();
    }
}
