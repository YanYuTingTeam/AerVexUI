package com.aermini.vexui.event;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import lk.vexview.event.PlayerClientWindowSizeEvent;
import lk.vexview.event.gui.VexGuiCloseEvent;
import lk.vexview.event.gui.VexGuiOpenEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;

public class GuiLifecycleListener implements Listener {
    private final Plugin plugin;
    private final GuiManager guiManager;

    public GuiLifecycleListener(Plugin plugin, GuiManager guiManager) {
        this.plugin = plugin;
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onGuiOpen(VexGuiOpenEvent event) {
        Player player = event.getPlayer();
        dispatch(player, guiManager.onGuiOpen(player, event.getGui()), "onOpen");
    }

    @EventHandler
    public void onGuiClose(VexGuiCloseEvent event) {
        Player player = event.getPlayer();
        dispatch(player, guiManager.onGuiClose(player, event.getGui()), "onClose");
    }

    private void dispatch(Player player, UiConfig config, String type) {
        if (config == null) return;
        for (ComponentData comp : config.components()) {
            if (comp.isForeverDeleted()) continue;
            List<String> cmds = comp.getEvent().get(type);
            if (cmds != null) EventExecutor.execute(player, EventExecutor.resolveEventCommands(cmds, config), config);
        }
    }

    @EventHandler
    public void onResize(PlayerClientWindowSizeEvent event) {
        Player player = event.getPlayer();
        int width = event.getClientWindowWidth();
        int height = event.getClientWindowHeight();
        Runnable resize = () -> guiManager.resize(player, width, height);
        if (Bukkit.isPrimaryThread()) resize.run();
        else Bukkit.getScheduler().runTask(plugin, resize);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        guiManager.closeSmallWindow(event.getPlayer());
    }
}
