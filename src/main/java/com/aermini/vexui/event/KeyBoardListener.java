package com.aermini.vexui.event;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.EventExecutor;
import lk.vexview.event.KeyBoardPressEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import java.util.List;
import java.util.Map;

public class KeyBoardListener implements Listener {
    private final GuiManager guiManager;
    public KeyBoardListener(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onKeyPress(KeyBoardPressEvent event) {
        Player player = event.getPlayer();
        UiConfig config = guiManager.getPlayerOpenGui(player);
        if (config == null) return;

        int keyId = event.getKey();
        String keyName = mapKeyIdToName(keyId);
        if (keyName == null) return;

        for (Map.Entry<String, Map<String, ComponentData>> groupEntry : config.getGroups().entrySet()) {
            for (Map.Entry<String, ComponentData> compEntry : groupEntry.getValue().entrySet()) {
                ComponentData comp = compEntry.getValue();
                List<String> cmds = comp.getEvent().get("onType_" + keyName);
                if (cmds != null && !cmds.isEmpty()) {
                    EventExecutor.execute(player, cmds, config);
                }
                List<String> onTypeCmds = comp.getEvent().get("onType");
                if (onTypeCmds != null && !onTypeCmds.isEmpty()) {
                    EventExecutor.execute(player, onTypeCmds, config);
                }
            }
        }
    }

    private String mapKeyIdToName(int keyId) {
        switch (keyId) {
            case 1: return "escape";
            case 2: return "1";
            case 3: return "2";
            case 4: return "3";
            case 5: return "4";
            case 6: return "5";
            case 7: return "6";
            case 8: return "7";
            case 9: return "8";
            case 10: return "9";
            case 11: return "0";
            case 14: return "backspace";
            case 15: return "tab";
            case 28: return "enter";
            case 42: return "lshift";
            case 54: return "rshift";
            case 56: return "lalt";
            case 57: return "space";
            case 59: return "f1";
            case 60: return "f2";
            case 61: return "f3";
            case 62: return "f4";
            case 63: return "f5";
            case 64: return "f6";
            case 65: return "f7";
            case 66: return "f8";
            case 67: return "f9";
            case 68: return "f10";
            case 87: return "f11";
            case 88: return "f12";
            case 200: return "up";
            case 203: return "left";
            case 205: return "right";
            case 208: return "down";
            default: return "key_" + keyId;
        }
    }
}
