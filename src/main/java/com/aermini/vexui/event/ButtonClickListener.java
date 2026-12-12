package com.aermini.vexui.event;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import lk.vexview.event.ButtonClickEvent;
import lk.vexview.gui.components.VexButton;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import java.util.List;

public class ButtonClickListener implements Listener {
    private final GuiManager guiManager;
    public ButtonClickListener(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onButtonClick(ButtonClickEvent event) {
        Player player = event.getPlayer();
        UiConfig config = guiManager.getPlayerOpenGui(player);
        if (config == null) return;
        VexButton button = event.getButton();
        if (button == null) return;
        for (ComponentData comp : config.components()) {
            if (comp.getBuiltComponent() != button || !comp.isVisible() || comp.isForeverDeleted()) continue;
            List<String> cmds = comp.getEvent().get("onClick");
            if (cmds != null) EventExecutor.execute(player, EventExecutor.resolveEventCommands(cmds, config), config);
            return;
        }
    }
}
