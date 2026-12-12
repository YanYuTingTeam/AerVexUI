package com.aermini.vexui.engine;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.Dimension;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.logging.Logger;

/** Image metadata only. Never access the filesystem or a remote URL from a player's asset string. */
public final class ImageSizes {
    private final Map<String, Dimension> local = new HashMap<>();

    public static ImageSizes load(Path root, Logger log) {
        ImageSizes sizes = new ImageSizes();
        try {
            Files.createDirectories(root);
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (!attrs.isRegularFile()) return FileVisitResult.CONTINUE;
                    String name = root.relativize(file).toString().replace('\\', '/');
                    try (ImageInputStream stream = new FileImageInputStream(file.toFile())) {
                        sizes.local.put(name, read(stream));
                    } catch (IOException | RuntimeException ex) {
                        log.warning("[Layout] 无法读取图片尺寸 " + name + " -> " + ex.getMessage());
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ex) {
            log.warning("[Layout] 无法索引图片目录 " + root + " -> " + ex.getMessage());
        }
        return sizes;
    }

    Dimension lookup(String source) {
        if (source.startsWith("[base64]")) {
            byte[] data = source.substring(8).getBytes(StandardCharsets.US_ASCII);
            try (ImageInputStream stream = new MemoryCacheImageInputStream(
                    Base64.getDecoder().wrap(new ByteArrayInputStream(data)))) {
                return read(stream);
            } catch (IOException | RuntimeException ex) {
                throw new IllegalArgumentException("无法读取 [base64] 图片尺寸", ex);
            }
        }
        String name = source.startsWith("[local]") ? source.substring(7) : source;
        Dimension size = local.get(name.replace('\\', '/'));
        if (size == null) throw new IllegalArgumentException(
                "无法获取原图尺寸，请在 AerVexUI/assets 下放置同路径图片或配置 original-width、original-height");
        return size;
    }

    private static Dimension read(ImageInputStream stream) throws IOException {
        Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
        if (!readers.hasNext()) throw new IOException("不支持的图片格式");
        ImageReader reader = readers.next();
        try {
            reader.setInput(stream, true, true);
            int w = reader.getWidth(0), h = reader.getHeight(0);
            if (w <= 0 || h <= 0) throw new IOException("图片尺寸无效");
            return new Dimension(w, h);
        } finally {
            reader.dispose();
        }
    }
}
