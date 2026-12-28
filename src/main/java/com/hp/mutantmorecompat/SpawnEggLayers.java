package com.hp.mutantmorecompat;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;

// 新版移除了通用刷怪蛋模板。两张灰度蒙版只在客户端内存中生成，分别应用原来的底色和斑点色。
final class SpawnEggLayers {
    static JsonObject model(String id, JsonObject model, Map<String, byte[]> files) {
        int[] colors = Content.eggColors(id.substring(0,id.length()-"_spawn_egg".length()));
        var geometry = new JsonObject();
        geometry.addProperty("parent", "minecraft:item/generated");
        var textures = new JsonObject();
        var tints = new JsonArray();
        for (int i = 0; i < colors.length; i++) {
            boolean spots = i == 1;
            String path = "item/egg_" + i;
            files.computeIfAbsent("textures/" + path + ".png", ignored -> mask(spots));
            textures.addProperty("layer" + i, MutantmoreCompat.NS + ":" + path);
            var tint = new JsonObject();
            tint.addProperty("type", "minecraft:constant");
            tint.addProperty("value", colors[i]);
            tints.add(tint);
        }
        geometry.add("textures", textures);
        model.add("tints", tints);
        return geometry;
    }

    private static byte[] mask(boolean spots) {
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[] widths = {0, 2, 3, 4, 4, 5, 5, 6, 6, 6, 6, 5, 5, 4, 2, 0};
        for (int y = 1; y <= 14; y++) {
            for (int x = 8 - widths[y]; x < 8 + widths[y]; x++) {
                double dx = x - 7.5;
                boolean rim = Math.abs(dx) >= Math.min(widths[y] - 1, Math.min(widths[y - 1], widths[y + 1]));
                if (spots && (rim || !(near(x,y,7,4) || near(x,y,10,8)
                        || near(x,y,5,10) || near(x,y,9,12) || x == 5 && y == 7))) continue;
                int tone = rim ? 90 : Math.min(255, (int)(264 - 6 * y - 7 * dx - dx * dx * 2));
                image.setRGB(x, y, 0xff000000 | tone * 0x010101);
            }
        }
        var bytes = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            ImageIO.write(image, "png", output);
            output.flush();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
        return bytes.toByteArray();
    }

    private static boolean near(int x, int y, int cx, int cy) {
        return Math.abs(x - cx) + Math.abs(y - cy) <= 1;
    }
}
