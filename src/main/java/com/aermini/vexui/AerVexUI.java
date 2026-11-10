package com.aermini.vexui;

import com.aermini.vexui.builder.GuiManager;
import com.aermini.vexui.command.AerVexUICommand;
import com.aermini.vexui.config.ConfigLoader;
import com.aermini.vexui.engine.AnimationManager;
import com.aermini.vexui.engine.DebugLog;
import com.aermini.vexui.engine.EventExecutor;
import com.aermini.vexui.engine.ExprEngine;
import com.aermini.vexui.engine.EventParser;
import com.aermini.vexui.engine.PlaceholderEngine;
import com.aermini.vexui.event.ButtonClickListener;
import com.aermini.vexui.event.GuiLifecycleListener;
import com.aermini.vexui.event.KeyBoardListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public class AerVexUI extends JavaPlugin {
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        DebugLog.init(this);
        DebugLog.log("Debug mode ON");
        if (Bukkit.getPluginManager().getPlugin("VexView") == null) {
            getLogger().severe("你还未装载 VexView. 这是一个必要的前置!");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            PlaceholderEngine.setPapiEnabled(true);
            getLogger().info("你已装载 PlaceholderAPI");
        }
        ConfigLoader.init(this);
        ExprEngine.init(this);
        EventParser.init(this);
        EventExecutor.setPlugin(this);
        AnimationManager.init(this);
        guiManager = new GuiManager(this);
        guiManager.reloadConfigs();
        AerVexUICommand cmdHandler = new AerVexUICommand(guiManager);
        getCommand("aervexui").setExecutor(cmdHandler);
        getCommand("aervexui").setTabCompleter(cmdHandler);
        Bukkit.getPluginManager().registerEvents(new ButtonClickListener(guiManager), this);
        Bukkit.getPluginManager().registerEvents(new KeyBoardListener(guiManager), this);
        Bukkit.getPluginManager().registerEvents(new GuiLifecycleListener(guiManager), this);
        getLogger().info("============== AerVexUI ==============");
        getLogger().info(" ");
        getLogger().info(" 当你看到这条消息时，说明插件已经成功被启用.");
        getLogger().info(" 已加载 " + guiManager.getAllConfigs().size() + " 个UI");
        getLogger().info(" ");
        getLogger().info(" Project:");
        getLogger().info("    https://github.com/YanYuTingTeam/AerVexUI");
        getLogger().info(" Authors:");
        getLogger().info("    AerMini | https://github.com/AerMini2024");
        getLogger().info(" ");
        getLogger().info("============== 看我的是给 ==============");
    }

    @Override
    public void onDisable() {
        AnimationManager.stopAll();
        AnimationManager.shutdown();
        if (guiManager != null) {
            guiManager.closeAllSmallWindows();
        }
        getLogger().info("AerVexUI 已禁用");
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }
}
