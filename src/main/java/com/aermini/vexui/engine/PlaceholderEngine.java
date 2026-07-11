package com.aermini.vexui.engine;

import org.bukkit.entity.Player;

public class PlaceholderEngine {
    private static boolean papiEnabled = false;
    public static void setPapiEnabled(boolean enabled) {
        papiEnabled = enabled;
    }
    public static boolean isPapiEnabled() {
        return papiEnabled;
    }

    public static String replace(String text, Player player) {
        if (text == null || player == null) return text;
        if (papiEnabled) {
            try {
                text = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
            } catch (Exception ignored) {}
        } else {
            text = text.replace("%player_name%", player.getName());
            text = text.replace("%player_displayname%", player.getDisplayName());
            text = text.replace("%player_health%", String.valueOf((int) player.getHealth()));
            text = text.replace("%player_level%", String.valueOf(player.getLevel()));
            text = text.replace("%player_x%", String.valueOf((int) player.getLocation().getX()));
            text = text.replace("%player_y%", String.valueOf((int) player.getLocation().getY()));
            text = text.replace("%player_z%", String.valueOf((int) player.getLocation().getZ()));
            text = text.replace("%player_world%", player.getWorld().getName());
        }
        return text;
    }

    public static java.util.List<String> replaceList(java.util.List<String> lines, Player player) {
        if (lines == null) return null;
        java.util.List<String> result = new java.util.ArrayList<>();
        for (String line : lines) {
            result.add(replace(line, player));
        }
        return result;
    }
}
