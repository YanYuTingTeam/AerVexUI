package com.aermini.vexui.engine;

import com.aermini.vexui.AerVexUI;
import com.aermini.vexui.config.ComponentData;
import com.aermini.vexui.config.UiConfig;
import lk.vexview.api.VexViewAPI;
import lk.vexview.gui.OpenedVexGui;
import lk.vexview.gui.components.DynamicComponent;
import lk.vexview.gui.components.VexButton;
import lk.vexview.gui.components.VexComponents;
import lk.vexview.gui.components.VexImage;
import lk.vexview.gui.components.VexText;
import lk.vexview.hud.VexButtonShow;
import lk.vexview.hud.VexImageShow;
import lk.vexview.hud.VexTextShow;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AnimationManager {
    private static AerVexUI plugin;
    private static Map<UUID, List<RunAnim>> activeAnims = new ConcurrentHashMap<>();
    private static Map<UUID, UiConfig> playerAnimCfg = new ConcurrentHashMap<>();
    private static BukkitRunnable ticker;

    public static void init(AerVexUI p) {
        plugin = p;
        ticker = new BukkitRunnable() {
            @Override
            public void run() { doTick(); }
        };
        ticker.runTaskTimer(plugin, 1, 1);
        DebugLog.log("[AnimManager] init done, ticker started");
    }

    public static void shutdown() {
        if (ticker != null) ticker.cancel();
        ticker = null;
        activeAnims.clear();
        playerAnimCfg.clear();
        DebugLog.log("[AnimManager] shutdown");
    }

    public static void startAnimation(Player player, ComponentData comp, UiConfig config, int screenW, int screenH, boolean isHud, String hudId) {
        AnimationData anim = comp.getAnimation();
        if (anim == null || anim.getOnOpenSteps().isEmpty()) return;

        RunAnim ra = new RunAnim();
        ra.player = player;
        ra.comp = comp;
        ra.config = config;
        ra.screenW = screenW;
        ra.screenH = screenH;
        ra.isHud = isHud;
        ra.hudId = hudId;
        ra.currentStep = 0;
        ra.tickCount = 0;
        ra.totalTicks = 0;
        ra.origTargetX = comp.getX();
        ra.origTargetY = comp.getY();
        ra.prevToX = comp.getX();
        ra.prevToY = comp.getY();
        resolveStep(ra);
        ra.pendingFirstSend = true;

        DebugLog.log("[AnimStart] player=" + player.getName()
            + " comp=" + comp.getGroupId() + "." + comp.getReactId()
            + " type=" + comp.getType()
            + " hudId=" + hudId + " isHud=" + isHud
            + " screenW=" + screenW + " screenH=" + screenH
            + " compX=" + comp.getX() + " compY=" + comp.getY()
            + " compW=" + comp.getWidth() + " compH=" + comp.getHeight()
            + " totalSteps=" + anim.getOnOpenSteps().size()
            + " fromX=" + ra.resolvedFromX + " fromY=" + ra.resolvedFromY
            + " toX=" + ra.resolvedToX + " toY=" + ra.resolvedToY
            + " animTimeMode=" + config.isAnimTimeMode()
            + " renderTime=" + config.getRenderTime()
            + " pendingFirstSend=true");

        activeAnims.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(ra);
        if (isHud) {
            playerAnimCfg.put(player.getUniqueId(), config);
        }
    }

    public static void stopAll(Player player) {
        List<RunAnim> removed = activeAnims.remove(player.getUniqueId());
        playerAnimCfg.remove(player.getUniqueId());
        DebugLog.log("[AnimStop] player=" + player.getName() + " removedAnims=" + (removed != null ? removed.size() : 0));
    }

    public static void stopAll() {
        DebugLog.log("[AnimStop] stopAll global, clearing " + activeAnims.size() + " players");
        activeAnims.clear();
        playerAnimCfg.clear();
    }

    private static void doTick() {
        if (activeAnims.isEmpty()) return;

        List<UUID> toCleanup = new ArrayList<>();

        for (Map.Entry<UUID, List<RunAnim>> entry : new ArrayList<>(activeAnims.entrySet())) {
            UUID uid = entry.getKey();
            Player player = Bukkit.getPlayer(uid);
            if (player == null || !player.isOnline()) {
                activeAnims.remove(uid);
                playerAnimCfg.remove(uid);
                continue;
            }

            List<RunAnim> anims = new ArrayList<>(entry.getValue());
            for (RunAnim ra : anims) {
                if (tickOneAnim(ra)) {
                    DebugLog.log("[AnimDone] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                        + " totalTicks=" + ra.totalTicks + " finalX=" + ra.comp.getX() + " finalY=" + ra.comp.getY());
                    List<RunAnim> live = activeAnims.get(uid);
                    if (live != null) live.remove(ra);
                }
            }

            List<RunAnim> liveAfter = activeAnims.get(uid);
            if (liveAfter == null || liveAfter.isEmpty()) {
                activeAnims.remove(uid);
                UiConfig cfg = playerAnimCfg.remove(uid);
                DebugLog.log("[AnimAllDone] player=" + player.getName() + " animTimeMode=" + (cfg != null && cfg.isAnimTimeMode()));
                if (cfg != null && cfg.isAnimTimeMode()) {
                    toCleanup.add(uid);
                }
            }
        }

        for (UUID uid : toCleanup) {
            Player p = Bukkit.getPlayer(uid);
            if (p != null && p.isOnline()) {
                DebugLog.log("[AnimCleanup] closing HUD for " + p.getName() + " (animtime mode)");
                plugin.getGuiManager().closeSmallWindow(p);
                plugin.getGuiManager().onGuiClose(p);
            }
        }
    }

    private static boolean tickOneAnim(RunAnim ra) {
        if (ra.comp.isForeverDeleted() || !ra.comp.isVisible()) {
            DebugLog.log("[AnimTick] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId() + " SKIP deleted/invisible");
            return true;
        }

        List<AnimationData.AnimStep> steps = ra.comp.getAnimation().getOnOpenSteps();
        if (ra.currentStep >= steps.size()) return true;

        if (ra.pendingFirstSend) {
            ra.pendingFirstSend = false;
            ra.lastSentX = ra.resolvedFromX;
            ra.lastSentY = ra.resolvedFromY;
            DebugLog.log("[AnimTick] FIRST-SEND comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " hudId=" + ra.hudId
                + " pos=(" + ra.resolvedFromX + "," + ra.resolvedFromY + ")");
            updatePosition(ra, ra.resolvedFromX, ra.resolvedFromY);
            return false;
        }

        AnimationData.AnimStep step = steps.get(ra.currentStep);
        ra.tickCount++;
        ra.totalTicks++;

        // wait/delay阶段: 位置没变就不发包, 避免每tick removeHUD+sendHUD刷屏
        if (ra.tickCount <= step.getDelay()) {
            DebugLog.log("[AnimTick] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " step=" + ra.currentStep + " WAITING delay tick=" + ra.tickCount + "/" + step.getDelay());
            return false;
        }

        int elapsed = ra.tickCount - step.getDelay();
        double progress = step.getDuration() <= 0 ? 1.0 : Math.min((double) elapsed / step.getDuration(), 1.0);
        double eased = EasingFunc.apply(progress, step.getEasing(), step.getEasingArgs());

        int curX = ra.resolvedFromX + (int) Math.round((ra.resolvedToX - ra.resolvedFromX) * eased);
        int curY = ra.resolvedFromY + (int) Math.round((ra.resolvedToY - ra.resolvedFromY) * eased);

        // 位置没变就不发包(wait阶段from==to所以curX==lastSentX, 自然跳过)
        boolean posChanged = (curX != ra.lastSentX || curY != ra.lastSentY);

        if (DebugLog.isEnabled() && (ra.totalTicks <= 3 || ra.totalTicks % 10 == 0 || progress >= 1.0)) {
            DebugLog.log("[AnimTick] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " step=" + ra.currentStep + "/" + steps.size()
                + " type=" + step.getType()
                + " tick=" + ra.tickCount + " totalTick=" + ra.totalTicks
                + " elapsed=" + elapsed + " dur=" + step.getDuration()
                + " prog=" + String.format("%.3f", progress)
                + " eased=" + String.format("%.3f", eased)
                + " pos=(" + curX + "," + curY + ")"
                + " from=(" + ra.resolvedFromX + "," + ra.resolvedFromY + ")"
                + " to=(" + ra.resolvedToX + "," + ra.resolvedToY + ")");
        }

        if (posChanged) {
            ra.lastSentX = curX;
            ra.lastSentY = curY;
            updatePosition(ra, curX, curY);
        } else if (DebugLog.isEnabled() && ra.totalTicks % 20 == 0) {
            DebugLog.log("[AnimTick] pos unchanged, skip send. comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " step=" + ra.currentStep + " tick=" + ra.tickCount + " pos=(" + curX + "," + curY + ")");
        }

        if (progress >= 1.0) {
            ra.currentStep++;
            if (ra.currentStep >= steps.size()) return true;
            resolveStep(ra);
            ra.lastSentX = ra.resolvedFromX;
            ra.lastSentY = ra.resolvedFromY;
            DebugLog.log("[AnimStep] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " -> step " + ra.currentStep
                + " from=(" + ra.resolvedFromX + "," + ra.resolvedFromY + ")"
                + " to=(" + ra.resolvedToX + "," + ra.resolvedToY + ")"
                + " dur=" + steps.get(ra.currentStep).getDuration());
            updatePosition(ra, ra.resolvedFromX, ra.resolvedFromY);
        }

        return false;
    }

    private static void resolveStep(RunAnim ra) {
        AnimationData.AnimStep step = ra.comp.getAnimation().getOnOpenSteps().get(ra.currentStep);
        int targetX = ra.origTargetX;
        int targetY = ra.origTargetY;
        int compW = ra.comp.getWidth();
        int compH = ra.comp.getHeight();

        int prevToX = ra.prevToX;
        int prevToY = ra.prevToY;

        if (step.getType().equalsIgnoreCase("wait")) {
            ra.resolvedFromX = prevToX;
            ra.resolvedFromY = prevToY;
            ra.resolvedToX = prevToX;
            ra.resolvedToY = prevToY;
        } else {
            ra.resolvedFromX = resolvePos(step.getFromX(), prevToX, targetX, compW, compH, ra.screenW, ra.screenH, true);
            ra.resolvedFromY = resolvePos(step.getFromY(), prevToY, targetY, compW, compH, ra.screenW, ra.screenH, false);
            ra.resolvedToX = resolvePos(step.getToX(), targetX, targetX, compW, compH, ra.screenW, ra.screenH, true);
            ra.resolvedToY = resolvePos(step.getToY(), targetY, targetY, compW, compH, ra.screenW, ra.screenH, false);
        }

        DebugLog.log("[ResolveStep] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
            + " step=" + ra.currentStep + " type=" + step.getType()
            + " stepFromX=" + step.getFromX() + " stepFromY=" + step.getFromY()
            + " stepToX=" + step.getToX() + " stepToY=" + step.getToY()
            + " -> resolvedFrom=(" + ra.resolvedFromX + "," + ra.resolvedFromY + ")"
            + " resolvedTo=(" + ra.resolvedToX + "," + ra.resolvedToY + ")"
            + " targetX=" + targetX + " targetY=" + targetY
            + " compW=" + compW + " compH=" + compH);

        ra.prevToX = ra.resolvedToX;
        ra.prevToY = ra.resolvedToY;
        ra.tickCount = 0;
    }

    private static int resolvePos(String val, int nullDefault, int targetVal, int compW, int compH, int screenW, int screenH, boolean isX) {
        if (val == null || val.isEmpty()) return nullDefault;
        val = val.trim();
        if (val.equalsIgnoreCase("target")) return targetVal;
        if (val.equalsIgnoreCase("left")) return -compW;
        if (val.equalsIgnoreCase("right")) return screenW + 1;
        if (val.equalsIgnoreCase("top")) return -compH;
        if (val.equalsIgnoreCase("bottom")) return screenH + 1;
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return nullDefault; }
    }

    private static void updatePosition(RunAnim ra, int x, int y) {
        VexComponents vc = ra.comp.getBuiltComponent();
        if (vc == null) {
            DebugLog.warn("[UpdatePos] builtComponent is NULL! comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId());
            return;
        }

        ra.comp.setX(x);
        ra.comp.setY(y);

        if (ra.isHud) {
            int renderTime = ra.config.getRenderTime();
            if (renderTime < 0 || renderTime > 20 * 60 * 10) renderTime = 20 * 60 * 10;
            int remaining = renderTime - ra.totalTicks;
            if (remaining < 1) remaining = 1;
            // NOTE: 不调removeHUD! 同ID的sendHUD会覆盖, removeHUD+sendHUD每tick执行会导致客户端闪烁
            if (vc instanceof VexImage) {
                VexImage img = (VexImage) vc;
                img.setX(x);
                img.setY(y);
                VexViewAPI.sendHUD(ra.player, new VexImageShow(ra.hudId, img, remaining));
            } else if (vc instanceof VexButton) {
                VexButton btn = (VexButton) vc;
                btn.setX(x);
                btn.setY(y);
                VexViewAPI.sendHUD(ra.player, new VexButtonShow(ra.hudId, btn, remaining));
            } else if (vc instanceof VexText) {
                VexText txt = (VexText) vc;
                VexViewAPI.sendHUD(ra.player, new VexTextShow(ra.hudId, x, y, PlaceholderEngine.replaceList(txt.getText(), ra.player), remaining, txt.getScale()));
            } else {
                DebugLog.warn("[UpdatePos-HUD] unsupported vc type: " + vc.getClass().getSimpleName() + " for animation");
            }
        } else {
            if (vc instanceof VexImage) {
                ((VexImage) vc).setX(x);
                ((VexImage) vc).setY(y);
            } else if (vc instanceof VexButton) {
                ((VexButton) vc).setX(x);
                ((VexButton) vc).setY(y);
            }
            OpenedVexGui opened = VexViewAPI.getPlayerCurrentGui(ra.player);
            if (opened != null && vc instanceof DynamicComponent) {
                opened.removeDynamicComponent((DynamicComponent) vc);
                opened.addDynamicComponent((DynamicComponent) vc);
            }
            DebugLog.log("[UpdatePos-GUI] comp=" + ra.comp.getGroupId() + "." + ra.comp.getReactId()
                + " pos=(" + x + "," + y + ") vcClass=" + vc.getClass().getSimpleName());
        }
    }

    static class RunAnim {
        Player player;
        ComponentData comp;
        UiConfig config;
        int screenW;
        int screenH;
        boolean isHud;
        String hudId;
        int currentStep;
        int tickCount;
        int totalTicks;
        int origTargetX;
        int origTargetY;
        int prevToX;
        int prevToY;
        int resolvedFromX;
        int resolvedFromY;
        int resolvedToX;
        int resolvedToY;
        int lastSentX;
        int lastSentY;
        boolean pendingFirstSend;
    }
}
