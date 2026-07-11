package com.aermini.vexui.engine;

import org.bukkit.plugin.Plugin;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EventParser {
    private static Plugin plugin;
    public static void init(Plugin p) {plugin = p;}

    public static class CommandEntry {
        private String type;
        private List<String> parts = new ArrayList<>();
        private String rawLine;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public List<String> getParts() { return parts; }
        public String getRawLine() { return rawLine; }
        public void setRawLine(String rawLine) { this.rawLine = rawLine; }
    }

    public static List<CommandEntry> parse(List<String> commands) {
        List<CommandEntry> entries = new ArrayList<>();
        if (commands == null) return entries;
        for (String line : commands) {
            if (line == null || line.trim().isEmpty()) continue;
            line = line.trim();
            CommandEntry entry = parseLine(line);
            if (entry != null) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private static CommandEntry parseLine(String line) {
        CommandEntry entry = new CommandEntry();
        entry.setRawLine(line);
        if (line.startsWith("--if ")) {
            entry.setType("--if");
            String expr = line.substring(5).trim();
            if (expr.toLowerCase().startsWith("java:")) {
                expr = expr.substring(5).trim();
            }
            entry.getParts().add(expr);
            return entry;
        }
        if (line.equals("--else")) {
            entry.setType("--else");
            return entry;
        }
        if (line.equals("--exitif")) {
            entry.setType("--exitif");
            return entry;
        }
        if (line.startsWith("-set ")) {
            entry.setType("-set");
            parseFlagArgs(line.substring(5), entry);
            return entry;
        }
        if (line.startsWith("-create ")) {
            entry.setType("-create");
            parseFlagArgs(line.substring(8), entry);
            return entry;
        }
        if (line.startsWith("-delete ")) {
            entry.setType("-delete");
            parseDeleteArgs(line.substring(8), entry);
            return entry;
        }
        if (line.startsWith("-refresh ")) {
            entry.setType("-refresh");
            parseFlagArgs(line.substring(9), entry);
            return entry;
        }
        if (line.startsWith("-vis ")) {
            entry.setType("-vis");
            parseVisArgs(line.substring(5), entry);
            return entry;
        }
        if (line.startsWith("-console ")) {
            entry.setType("-console");
            entry.getParts().add(line.substring(9));
            return entry;
        }
        if (line.startsWith("-cmd ")) {
            entry.setType("-cmd");
            parseCmdArgs(line.substring(5), entry);
            return entry;
        }
        if (line.startsWith("-msg ")) {
            entry.setType("-msg");
            entry.getParts().add(line.substring(5));
            return entry;
        }
        plugin.getLogger().warning("未知操作 -> " + line);
        return null;
    }

    private static void parseFlagArgs(String args, CommandEntry entry) {
        String[] tokens = args.split("\\s+");
        int i = 0;
        while (i < tokens.length) {
            String t = tokens[i];
            if (t.equals("-g") && i + 1 < tokens.length) {
                entry.getParts().add("-g");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else if (t.equals("-r") && i + 1 < tokens.length) {
                entry.getParts().add("-r");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else if (t.startsWith("--") && i + 1 < tokens.length) {
                entry.getParts().add(t);
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else {
                entry.getParts().add(t);
                i++;
            }
        }
    }

    private static void parseDeleteArgs(String args, CommandEntry entry) {
        String[] tokens = args.split("\\s+");
        int i = 0;
        while (i < tokens.length) {
            String t = tokens[i];
            if (t.equals("-g") && i + 1 < tokens.length) {
                entry.getParts().add("-g");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else if (t.equals("-r") && i + 1 < tokens.length) {
                entry.getParts().add("-r");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else {
                entry.getParts().add(t);
                i++;
            }
        }
    }

    private static void parseVisArgs(String args, CommandEntry entry) {
        String[] tokens = args.split("\\s+");
        int i = 0;
        while (i < tokens.length) {
            String t = tokens[i];
            if (t.equals("-g") && i + 1 < tokens.length) {
                entry.getParts().add("-g");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else if (t.equals("-r") && i + 1 < tokens.length) {
                entry.getParts().add("-r");
                entry.getParts().add(tokens[i + 1]);
                i += 2;
            } else {
                entry.getParts().add(t);
                i++;
            }
        }
    }

    private static void parseCmdArgs(String args, CommandEntry entry) {
        int spaceIdx = args.indexOf(' ');
        if (spaceIdx > 0) {
            entry.getParts().add(args.substring(0, spaceIdx)); // default/op
            entry.getParts().add(args.substring(spaceIdx + 1)); // command
        } else {
            entry.getParts().add(args);
        }
    }

    public static Map<String, String> extractFlags(List<String> parts) {
        Map<String, String> flags = new LinkedHashMap<>();
        for (int i = 0; i < parts.size() - 1; i++) {
            String p = parts.get(i);
            if (p.startsWith("--")) {
                flags.put(p, parts.get(i + 1));
                i++;
            }
        }
        return flags;
    }

    public static String getFlag(List<String> parts, String flag) {
        for (int i = 0; i < parts.size() - 1; i++) {
            if (parts.get(i).equals(flag)) {
                return parts.get(i + 1);
            }
        }
        return null;
    }
}
