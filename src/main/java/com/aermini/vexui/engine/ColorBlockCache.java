package com.aermini.vexui.engine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ColorBlockCache {
    private static Map<String, String> cacheMap = new ConcurrentHashMap<>();

    public static String getUrl(String color, double opacity) {
        String key = String.format(Locale.ROOT, "%s_%.2f", color == null ? null : color.toLowerCase(), opacity);
        if (cacheMap.containsKey(key)) {
            DebugLog.log("[ColorBlock] cache HIT key=" + key);
            return cacheMap.get(key);
        }
        String url = generate(color, opacity);
        if (cacheMap.size() > 200) cacheMap.clear();
        cacheMap.put(key, url);
        DebugLog.log("[ColorBlock] cache MISS key=" + key + " urlLen=" + url.length());
        return url;
    }

    private static String generate(String color, double opacity) {
        if (color == null || !color.matches("#[0-9A-Fa-f]{6}")) {
            DebugLog.warn("[ColorBlock] generate FAILED: invalid color=" + color);
            return "[local]color_error.png";
        }
        try {
        DebugLog.log("[ColorBlock] generate color=" + color + " opacity=" + opacity);
        int r = Integer.parseInt(color.substring(1, 3), 16);
        int g = Integer.parseInt(color.substring(3, 5), 16);
        int b = Integer.parseInt(color.substring(5, 7), 16);
        int a = (int) Math.round(opacity * 255);
        if (a < 0) a = 0;
        if (a > 255) a = 255;
        DebugLog.log("[ColorBlock] RGBA=" + r + "," + g + "," + b + "," + a);

        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        img.setRGB(0, 0, new java.awt.Color(r, g, b, a).getRGB());

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", baos);
            String base64 = Base64.getEncoder().encodeToString(baos.toByteArray());
            DebugLog.log("[ColorBlock] generated base64 len=" + base64.length());
            return "[base64]" + base64;
        } catch (Exception e) {
            DebugLog.warn("[ColorBlock] generate FAILED: " + e.getMessage());
            return "[local]color_error.png";
        }
        } catch (Exception e) {
            DebugLog.warn("[ColorBlock] generate FAILED: " + e.getMessage());
            return "[local]color_error.png";
        }
    }
}
