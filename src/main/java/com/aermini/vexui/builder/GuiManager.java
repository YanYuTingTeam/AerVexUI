package com.aermini.vexui.builder;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.ConfigLoader;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.DebugLog;
import com.aermini.vexui.engine.EventExecutor;
import com.aermini.vexui.engine.ImageSizes;
import com.aermini.vexui.engine.Layout;
import lk.vexview.api.VexViewAPI;
import lk.vexview.gui.VexGui;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;
import java.util.logging.Logger;

public class GuiManager {
    private final AerVexUI plugin;
    private ImageSizes imageSizes = new ImageSizes();
    private final Map<String, UiConfig> loadedConfigs = new LinkedHashMap<>();
    private final Map<UUID, UiSession> sessions = new HashMap<>();
    private final Map<UUID, Set<String>> deleted = new HashMap<>();

    public GuiManager(AerVexUI plugin) {
        this.plugin = plugin;
    }

    public void reloadConfigs() {
        DebugLog.init(plugin);
        imageSizes = ImageSizes.load(plugin.getDataFolder().toPath().resolve("assets"), plugin.getLogger());
        load(ConfigLoader.loadAllUiConfigs(new File(plugin.getDataFolder(), "ui")));
        plugin.getLogger().info("Loaded " + loadedConfigs.size() + " UI configs");
    }

    void load(Collection<UiConfig> templates) {
        loadedConfigs.clear();
        deleted.clear();
        for (UiConfig config : templates) loadedConfigs.put(config.getFileName(), config);
    }

    public UiConfig getConfig(String name) { return loadedConfigs.get(name); }
    public Collection<UiConfig> getAllConfigs() { return loadedConfigs.values(); }

    public boolean openGui(Player player, String uiName) {
        UiConfig template = loadedConfigs.get(uiName);
        if (template == null) {
            player.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7UI不存在");
            return false;
        }
        UUID uid = player.getUniqueId();
        UiConfig config = template.copyForOpen();
        Set<String> removed = deleted.getOrDefault(uid, Collections.emptySet());
        for (ComponentData c : config.components()) {
            if (removed.contains(uiName + "/" + c.key())) {
                c.setForeverDeleted(true);
                c.setVisible(false);
            }
        }
        UiSession session = new UiSession(player, config);
        try {
            Layout layout = new Layout(config, player, VexViewAPI.getPlayerClientWindowWidth(player),
                    VexViewAPI.getPlayerClientWindowHeight(player), imageSizes);
            UiSession previous = sessions.put(uid, session);
            try {
                session.render(layout);
            } catch (RuntimeException failure) {
                if (previous == null) sessions.remove(uid); else sessions.put(uid, previous);
                throw failure;
            }
            if (previous != null) {
                previous.hudIds.values().removeAll(session.hudIds.values());
                previous.close();
            }
            DebugLog.log("[Open] " + uiName + " " + player.getName() + " " + layout.screenW + "x" + layout.screenH);
            return true;
        } catch (IllegalArgumentException ex) {
            player.sendMessage("§c[AerVexUI] " + uiName + " 布局无效，请查看控制台");
            warn(uiName, ex);
            return false;
        }
    }

    /** Commit an edit only after the new layout (including dependants) has been validated. */
    public void update(Player player, UiConfig config, ComponentData replacement) {
        UUID uid = player.getUniqueId();
        UiSession session = sessions.get(uid);
        if (session == null || session.config != config) return;
        Map<String, ComponentData> group = config.getGroups().computeIfAbsent(replacement.getGroupId(), k -> new LinkedHashMap<>());
        String id = replacement.getReactId();
        ComponentData previous = group.put(id, replacement);
        try {
            Layout old = session.layout;
            session.render(new Layout(config, player, old.screenW, old.screenH, imageSizes));
        } catch (RuntimeException failure) {
            if (previous == null) group.remove(id); else group.put(id, previous);
            if (group.isEmpty()) config.getGroups().remove(replacement.getGroupId());
            throw failure;
        }
        String key = config.getFileName() + "/" + replacement.key();
        if (replacement.isForeverDeleted()) deleted.computeIfAbsent(uid, k -> new HashSet<>()).add(key);
        else if (deleted.containsKey(uid)) deleted.get(uid).remove(key);
    }

    public void resize(Player player, int width, int height) {
        UiSession session = sessions.get(player.getUniqueId());
        if (session == null || session.player != player || width <= 0 || height <= 0) return;
        if (session.layout.screenW == width && session.layout.screenH == height) return;
        if (session.opened && session.currentGui() == null) return;
        try {
            session.render(new Layout(session.config, player, width, height, imageSizes));
        } catch (IllegalArgumentException ex) {
            warn(session.config.getFileName(), ex);
        }
    }

    public void tick() {
        for (UiSession session : new ArrayList<>(sessions.values())) {
            Player player = session.player;
            try {
                if (!player.isOnline() || session.tick()) closeSmallWindow(player);
            } catch (RuntimeException ex) {
                warn(session.config.getFileName(), ex);
                closeSmallWindow(player);
            }
        }
    }

    private void warn(String ui, RuntimeException ex) {
        Logger logger = plugin == null ? Logger.getLogger("AerVexUI") : plugin.getLogger();
        logger.warning("[Layout] " + ui + " -> " + ex.getMessage());
    }

    public void openFromEvent(Player player, String uiName) {
        UiSession previous = sessions.get(player.getUniqueId());
        if (!openGui(player, uiName)) return;
        // Opening a HUD does not replace the old GUI on the client. Only dismiss our own window.
        UiConfig next = getPlayerOpenGui(player);
        if (next != null && next.isNoPointer() && previous != null && previous.gui != null && previous.currentGui() != null) {
            player.closeInventory();
        }
    }

    /** Only the named session owned by this player may be closed. */
    public void closeGui(Player player, String uiName) {
        UiSession session = sessions.get(player.getUniqueId());
        if (session == null || !session.config.getFileName().equals(uiName)) return;
        if (session.gui == null) {
            closeSmallWindow(player);
            return;
        }
        if (session.currentGui() == null) {
            // VexView opens asynchronously. Never close a different inventory while waiting for our GUI.
            if (!session.opened) session.closeOnOpen = true;
            return;
        }
        player.closeInventory();
        // Either the native callback or this call consumes the session, never both.
        EventExecutor.executeLifecycle(player, onGuiClose(player, session.gui), "onClose");
    }

    public UiConfig onGuiOpen(Player player, VexGui gui) {
        UiSession session = sessions.get(player.getUniqueId());
        if (session == null || gui == null || session.gui != gui || session.opened) return null;
        session.opened = true;
        if (session.closeOnOpen) {
            closeGui(player, session.config.getFileName());
            return null;
        }
        return session.config;
    }

    public UiConfig onGuiClose(Player player, VexGui gui) {
        UiSession session = sessions.get(player.getUniqueId());
        if (session == null || gui == null || session.gui != gui) return null;
        sessions.remove(player.getUniqueId());
        return session.config;
    }

    public UiConfig getPlayerOpenGui(Player player) {
        UiSession session = sessions.get(player.getUniqueId());
        return session == null ? null : session.config;
    }

    public List<String> getPermanentSmallWindow(Player player) {
        UiSession session = sessions.get(player.getUniqueId());
        return session == null || session.gui != null ? null : new ArrayList<>(session.hudIds.values());
    }

    public void closeSmallWindow(Player player) {
        UiSession session = sessions.remove(player.getUniqueId());
        if (session != null) session.close();
    }

    public void closeAllSmallWindows() {
        for (UiSession session : sessions.values()) session.close();
        sessions.clear();
        deleted.clear();
    }
}
