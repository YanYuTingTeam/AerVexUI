package com.aermini.vexui.command;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import com.aermini.vexui.engine.DebugLog;
import com.aermini.vexui.engine.PlaceholderEngine;
import lk.vexview.api.VexViewAPI;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.*;
import java.util.stream.Collectors;

public class AerVexUICommand implements CommandExecutor, TabCompleter {
    private static final int PAGE_SIZE = 10;
    private final GuiManager guiManager;
    public AerVexUICommand(GuiManager guiManager) {
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§4§m=============§r§6 §lAerVexUI §r§4§m=============");
            sender.sendMessage("        §6§lAerVexUI §r§fv1.0 §8| §b§lYanYuTing");
            sender.sendMessage(" §7Project:");
            sender.sendMessage("    §ahttps://github.com/YanYuTingTeam/AerVexUI");
            sender.sendMessage(" §7Authors:");
            sender.sendMessage("    §eAerMini §8| §dhttps://github.com/AerMini2024");
            sender.sendMessage(" §7Usage:");
            sender.sendMessage("    §f/aervexui §bhelp");
            sender.sendMessage("§4§m=====================================");
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "open":
                handleOpen(sender, args);
                break;
            case "reload":
                handleReload(sender);
                break;
            case "list":
                handleList(sender, args);
                break;
            case "help":
                sender.sendMessage("§4§m=============§r§6 §lAerVexUI §r§4§m=============");
                sender.sendMessage("§f/aervexui §bopen §7<ui> [player]  §f(为玩家)打开UI");
                sender.sendMessage("§f/aervexui §blist §7[页码]  §f列出已加载的UI (每页10条)");
                sender.sendMessage("§f/aervexui §breload  §f重载插件");
                sender.sendMessage("§4§m=====================================");
                break;
            default:
                sender.sendMessage("§7§l▎ §6§lAerVexUI §r§e● §7命令未知. Usage: §f/aervexui §bhelp");
                break;
        }

        return true;
    }

    private void handleOpen(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7Usage: §f/aervexui §bopen §f<ui> [player]");
            return;
        }

        String uiName = args[1];
        Player target;

        if (args.length >= 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7玩家不在线");
                return;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7控制台执行时必须提供player参数");
                return;
            }
            target = (Player) sender;
        }
        if (!hasVexView(target)) {
            sender.sendMessage("§7§l▎ §6§lAerVexUI §r§e● §7玩家 §f" + target.getName() + " §7未装载 VexView, 虽然命令成功执行, 但它无法看见UI");
            return;
        }

        if (!guiManager.openGui(target, uiName)) return;
        sender.sendMessage("§7§l▎ §6§lAerVexUI §r§a● §7已为玩家 §f" + target.getName() + " §7打开UI §e§l" + uiName);
    }

    public static boolean hasVexView(Player player) {
        try {
            return VexViewAPI.getPlayerClientWindowWidth(player) > 0 && VexViewAPI.getPlayerClientWindowHeight(player) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private void handleReload(CommandSender sender) {
        PlaceholderEngine.reload();
        guiManager.reloadConfigs();
        sender.sendMessage("§7§l▎ §6§lAerVexUI §r§a● §7成功加载 §b§l" + guiManager.getAllConfigs().size() + " §r§7个UI" + (DebugLog.isEnabled() ? " §c[DEBUG ON]" : ""));
    }

    private void handleList(CommandSender sender, String[] args) {
        List<UiConfig> configs = new ArrayList<>(guiManager.getAllConfigs());

        sender.sendMessage("§4§m=============§r§6 §lAerVexUI §r§4§m=============");

        if (configs.isEmpty()) {
            sender.sendMessage("                    §7这里是空的 ...");
            sender.sendMessage("      §7在 AerVexUI/ui/ 下创建你的第一个UI!");
        } else {
            int page = 1;
            if (args.length >= 2) {
                try {
                    page = Integer.parseInt(args[1]);
                } catch (NumberFormatException ignored) {
                    sender.sendMessage("§7§l▎ §6§lAerVexUI §r§c● §7页码错误");
                    return;
                }
            }

            int total = configs.size();
            int totalPages = (int) Math.ceil((double) total / PAGE_SIZE);
            if (totalPages < 1) totalPages = 1;
            if (page < 1) page = 1;
            if (page > totalPages) page = totalPages;
            int fromIndex = (page - 1) * PAGE_SIZE;
            int toIndex = Math.min(fromIndex + PAGE_SIZE, total);
            sender.sendMessage("                   §7已加载 §b§l" + configs.size() + "§r §7个UI");
            sender.sendMessage("§r ");
            for (int i = fromIndex; i < toIndex; i++) {
                UiConfig config = configs.get(i);
                int groupCount = config.getGroups().size();
                int componentCount = 0;
                int eventCount = config.getEvents().size();
                for (Map<String, ComponentData> group : config.getGroups().values()) {
                    for (ComponentData comp : group.values()) {
                        componentCount++;
                        eventCount += comp.getEvent().size();
                    }
                }
                sender.sendMessage(String.format(" §7§l▪ §e§l%s §8│ §a%d §fGROUPS §8· §b%d §fREACTS §8· §d%d §fEVENTS",
                        config.getFileName(), groupCount, componentCount, eventCount));
            }

            sender.sendMessage("");
            if (sender instanceof Player) {
                sendPagedFooter((Player) sender, page, totalPages);
            } else {
                String pageInfo = String.format("    §7§m---§r  §f§l%d§7/§f§l%d§7  §7§m---", page, totalPages);
                sender.sendMessage(pageInfo);
            }
        }

        sender.sendMessage("§4§m=====================================");
    }

    private void sendPagedFooter(Player player, int currentPage, int totalPages) {
        TextComponent footer = new TextComponent("    ");
        TextComponent spacerLeft = new TextComponent("§7§m   ");
        footer.addExtra(spacerLeft);
        if (currentPage > 1) {
            TextComponent prev = new TextComponent("§f[§b<- 上一页§f]");
            prev.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                    "/aervexui list " + (currentPage - 1)));
            prev.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new Text("点击翻至上一页")));
            footer.addExtra(prev);
        } else {
            TextComponent prev = new TextComponent("§7[<- 上一页]");
            footer.addExtra(prev);
        }

        TextComponent sep1 = new TextComponent("   §f§l" + currentPage + " §7/ §f§l" + totalPages + "   ");
        footer.addExtra(sep1);

        if (currentPage < totalPages) {
            TextComponent next = new TextComponent("§f[§b下一页 ->§f]");
            next.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                    "/aervexui list " + (currentPage + 1)));
            next.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new Text("点击翻至下一页")));
            footer.addExtra(next);
        } else {
            TextComponent next = new TextComponent("§7[下一页 ->]");
            footer.addExtra(next);
        }

        TextComponent spacerRight = new TextComponent("§7§m   ");
        footer.addExtra(spacerRight);

        player.spigot().sendMessage(footer);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filterStartsWith(Arrays.asList("open", "reload", "list", "help"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("open")) {
            return filterStartsWith(guiManager.getAllConfigs().stream()
                    .map(c -> c.getFileName())
                    .collect(Collectors.toList()), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("list")) {
            List<UiConfig> configs = new ArrayList<>(guiManager.getAllConfigs());
            int totalPages = (int) Math.ceil((double) configs.size() / PAGE_SIZE);
            if (totalPages < 1) totalPages = 1;
            List<String> pages = new ArrayList<>();
            for (int i = 1; i <= totalPages; i++) {
                pages.add(String.valueOf(i));
            }
            return filterStartsWith(pages, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("open")) {
            return null;
        }
        return Collections.emptyList();
    }

    private List<String> filterStartsWith(List<String> options, String prefix) {
        return options.stream()
                .filter(s -> s.toLowerCase().startsWith(prefix.toLowerCase()))
                .collect(Collectors.toList());
    }

}