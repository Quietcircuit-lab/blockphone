package de.blockphone.client;

import de.blockphone.net.PostData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Macht aus den Bilddaten eines Beitrags Texturen, die man zeichnen kann. */
public final class ImageCache {
    private ImageCache() {}

    private static final Map<String, Identifier> cache = new HashMap<>();
    private static int counter;

    private static String key(PostData p, int frame) {
        return System.identityHashCode(p) + "_" + p.id + "_" + frame;
    }

    public static Identifier get(PostData p, int frame) {
        String k = key(p, frame);
        Identifier id = cache.get(k);
        if (id != null) return id;
        NativeImage img = new NativeImage(p.width, p.height, false);
        for (int y = 0; y < p.height; y++)
            for (int x = 0; x < p.width; x++) img.setColorArgb(x, y, p.pixel(frame, x, y));
        id = Identifier.of("blockphone", "dynamic/img_" + (counter++));
        NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "blockphone image", img);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
        cache.put(k, id);
        return id;
    }

    public static void draw(DrawContext c, PostData p, int frame, int x, int y, int w, int h) {
        Identifier id = get(p, Math.floorMod(frame, Math.max(1, p.frames)));
        c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, p.width, p.height, p.width, p.height);
    }

    public static void forget(PostData p) {
        for (int f = 0; f < p.frames; f++) {
            Identifier id = cache.remove(key(p, f));
            if (id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
        }
    }

    public static void clear() {
        for (Identifier id : cache.values()) MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
        cache.clear();
    }
}
