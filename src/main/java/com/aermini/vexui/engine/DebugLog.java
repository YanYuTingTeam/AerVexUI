package com.aermini.vexui.engine;

import com.aermini.vexui.AerVexUI;
import org.bukkit.Bukkit;

public class DebugLog {
    private static boolean enabled = false;

    public static void init(AerVexUI plugin) {
        enabled = plugin.getConfig().getBoolean("settings.debug", false);
    }

    public static boolean isEnabled() { return enabled; }

    public static void log(String msg) {
        if (!enabled) return;
        Bukkit.getLogger().info("[AerVexUI-DEBUG] " + msg);
    }

    public static void warn(String msg) {
        if (!enabled) return;
        Bukkit.getLogger().warning("[AerVexUI-DEBUG] " + msg);
    }
}
