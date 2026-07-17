package com.aermini.vexui.event;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import lk.vexview.event.gui.VexGuiCloseEvent;
import lk.vexview.event.gui.VexGuiOpenEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.List;
import java.util.Map;

public class GuiLifecycleListener implements Listener {
    private final GuiManager guiManager;
    public GuiLifecycleListener(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onGuiOpen(VexGuiOpenEvent event) {
        Player player = event.getPlayer();
        UiConfig config = guiManager.getPlayerOpenGui(player);
        if (config == null) return;
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                List<String> cmds = comp.getEvent().get("onOpen");
                if (cmds != null && !cmds.isEmpty()) EventExecutor.execute(player, cmds, config);
            }
        }
        guiManager.onGuiClose(player);
    }

    @EventHandler
    public void onGuiClose(VexGuiCloseEvent event) {
        Player player = event.getPlayer();
        UiConfig config = guiManager.getPlayerOpenGui(player);
        if (config == null) return;
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                List<String> cmds = comp.getEvent().get("onClose");
                if (cmds != null && !cmds.isEmpty()) EventExecutor.execute(player, cmds, config);
            }
        }
        guiManager.onGuiClose(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        guiManager.closeSmallWindow(event.getPlayer());
    }
}
