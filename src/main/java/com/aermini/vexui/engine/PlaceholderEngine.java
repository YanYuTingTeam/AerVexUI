package com.aermini.vexui.engine;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PlaceholderEngine {
    private static final Pattern TOKEN = Pattern.compile("%player%|\\{player\\}|%[^%_\\s]+_[^%\\r\\n]*%");
    private static boolean papiEnabled = false;

    public static void reload() {
        setPapiEnabled(Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI"));
    }

    public static void setPapiEnabled(boolean enabled) {
        papiEnabled = enabled;
    }
    public static boolean isPapiEnabled() {
        return papiEnabled;
    }

    public static String replace(String text, Player player) {
        if (text == null || player == null) return text;
        Matcher matcher = TOKEN.matcher(text);
        if (!matcher.find()) return text;
        StringBuffer result = new StringBuffer();
        do {
            String value = resolve(matcher.group(), player);
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        } while (matcher.find());
        return matcher.appendTail(result).toString();
    }

    private static String resolve(String token, Player player) {
        if (token.equals("%player%") || token.equals("{player}")) return player.getName();
        if (papiEnabled) {
            try {
                String value = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, token);
                if (value != null && !value.equals(token)) return value;
            } catch (RuntimeException | LinkageError ignored) {
                // An unavailable expansion must not break the rest of the line.
            }
        }
        switch (token) {
            case "%player_name%": return player.getName();
            case "%player_displayname%": return player.getDisplayName();
            case "%player_health%": return String.valueOf((int) player.getHealth());
            case "%player_level%": return String.valueOf(player.getLevel());
            case "%player_x%": return String.valueOf((int) player.getLocation().getX());
            case "%player_y%": return String.valueOf((int) player.getLocation().getY());
            case "%player_z%": return String.valueOf((int) player.getLocation().getZ());
            case "%player_world%": return player.getWorld().getName();
            default: return token;
        }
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
