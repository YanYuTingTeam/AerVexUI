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
import java.util.Map;

public class ButtonClickListener implements Listener {
    private final GuiManager guiManager;
    public ButtonClickListener(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onButtonClick(ButtonClickEvent event) {
        Player player = event.getPlayer();
        UiConfig config = guiManager.getPlayerOpenGui(player);
        if (config == null) return;
        VexButton button = event.getButton();
        if (button == null) return;
        String buttonId = button.getId() != null ? button.getId().toString() : null;
        if (buttonId == null) return;
        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                if (comp.getReactId().equals(buttonId) && comp.getType().equalsIgnoreCase("button")) {
                    List<String> cmds = comp.getEvent().get("onClick");
                    if (cmds != null && !cmds.isEmpty()) EventExecutor.execute(player, cmds, config);
                    return;
                }
            }
        }
    }
}
