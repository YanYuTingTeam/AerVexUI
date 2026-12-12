package com.aermini.vexui.engine;

import org.bukkit.ChatColor;
import org.bukkit.map.MapFont;
import org.bukkit.map.MinecraftFont;

import java.util.ArrayList;
import java.util.List;

/** VexText has no bounds. Estimate the block using vanilla glyphs after resolving placeholders. */
final class TextLayout {
    final List<String> lines = new ArrayList<>();
    final int width, height;

    TextLayout(List<String> source, double scale, int wrapWidth) {
        if (!Double.isFinite(scale) || scale <= 0) throw new IllegalArgumentException("scale 必须为正数");
        int widest = 0;
        for (String line : source) {
            for (String part : line.split("\\r?\\n", -1)) {
                StringBuilder row = new StringBuilder();
                int length = 0;
                boolean bold = false;
                for (int i = 0; i < part.length();) {
                    int cp = part.codePointAt(i);
                    i += Character.charCount(cp);
                    if (cp == '§' && i < part.length()) {
                        char code = part.charAt(i++);
                        row.append('§').append(code);
                        ChatColor color = ChatColor.getByChar(Character.toLowerCase(code));
                        if (color == ChatColor.BOLD) bold = true;
                        else if (color != null && (color.isColor() || color == ChatColor.RESET)) bold = false;
                        continue;
                    }
                    int advance = advance(cp) + (bold ? 1 : 0);
                    if (wrapWidth > 0 && length > 0 && (length + advance) * scale > wrapWidth) {
                        lines.add(row.toString());
                        widest = Math.max(widest, length);
                        row = new StringBuilder(ChatColor.getLastColors(row.toString()));
                        length = 0;
                    }
                    length += advance;
                    row.appendCodePoint(cp);
                }
                lines.add(row.toString());
                widest = Math.max(widest, length);
            }
        }
        width = Math.max(1, UnitResolver.pixels(widest * scale));
        height = Math.max(1, UnitResolver.pixels((lines.size() * 10.0 - 1) * scale));
    }

    private static int advance(int cp) {
        if (cp == ' ') return 4;
        MapFont.CharacterSprite glyph = cp <= 255 ? MinecraftFont.Font.getChar((char) cp) : null;
        return glyph == null ? 9 : glyph.getWidth() + 1;
    }

    static int align(String alignment, int space, boolean horizontal) {
        if (alignment.equals(horizontal ? "left" : "top")) return 0;
        if (alignment.equals("center")) return space / 2;
        if (alignment.equals(horizontal ? "right" : "bottom")) return space;
        throw new IllegalArgumentException("无效的文本对齐方式 " + alignment);
    }
}
