package lk.vexview.api;

import lk.vexview.gui.OpenedVexGui;
import lk.vexview.gui.VexGui;
import lk.vexview.gui.components.DynamicComponent;
import lk.vexview.gui.components.VexComponents;
import lk.vexview.hud.VexShow;
import org.bukkit.entity.Player;

import java.util.*;

/** Test transport only. All GUI, component and HUD objects are from the real VexView jar. */
public final class VexViewAPI {
    public static int width, height, opens, sends;
    public static final Map<Player, VexGui> guis = new IdentityHashMap<>();
    public static final Map<String, VexShow> hud = new LinkedHashMap<>();
    public static void reset() {
        width = 640;
        height = 360;
        sends = opens = 0;
        guis.clear();
        hud.clear();
    }
    public static int getPlayerClientWindowWidth(Player p) { return width; }
    public static int getPlayerClientWindowHeight(Player p) { return height; }
    public static void openGui(Player p, VexGui gui) { guis.put(p, gui); opens++; }
    public static void sendHUD(Player p, VexShow show) { hud.put(show.getID(), show); sends++; }
    public static void removeHUD(Player p, Object id) { hud.remove(id); }
    public static OpenedVexGui getPlayerCurrentGui(Player p) {
        VexGui gui = guis.get(p);
        if (gui == null) return null;
        return new OpenedVexGui(gui, p) {
            @Override public void removeDynamicComponent(DynamicComponent c) {
                if (!gui.getComponents().remove(c)) throw new AssertionError("Removed object was not in this GUI");
            }
            @Override public void addDynamicComponent(DynamicComponent c) { gui.addComponent((VexComponents) c); }
        };
    }
}
