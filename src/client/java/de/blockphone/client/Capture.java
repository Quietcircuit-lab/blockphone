package de.blockphone.client;

import de.blockphone.net.PostData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.sound.SoundEvents;

import java.io.ByteArrayOutputStream;

/**
 * Nimmt Fotos (Minegram) und kurze Videos (Crafttok) aus dem Spiel auf.
 * Das Handy geht kurz weg, es gibt einen Countdown, dann wird aufgenommen.
 */
public final class Capture {
    private Capture() {}

    public static final int GRAM_W = 120, GRAM_H = 90;
    public static final int TOK_W = 45, TOK_H = 80, TOK_FRAMES = 8;
    private static final int COUNTDOWN = 60; // 3 Sekunden
    private static final int FRAME_GAP = 5;  // alle 5 Ticks ein Bild

    public static boolean active;
    private static int kind;
    private static int ticks;
    private static int requested, received;
    private static ByteArrayOutputStream data;
    private static boolean prevHud;

    /** Der fertige Entwurf, den man danach im Handy beschriften und posten kann. */
    public static PostData draft;

    public static void start(int postKind) {
        MinecraftClient mc = MinecraftClient.getInstance();
        active = true;
        kind = postKind;
        ticks = 0;
        requested = received = 0;
        data = new ByteArrayOutputStream();
        draft = null;
        mc.setScreen(null);
    }

    public static int frames() {
        return kind == PostData.KIND_TOK ? TOK_FRAMES : 1;
    }

    /** Text für die Anzeige im HUD während des Countdowns. */
    public static String hudText() {
        if (!active) return null;
        if (ticks < COUNTDOWN) return String.valueOf(3 - ticks / 20);
        return null;
    }

    public static boolean isVideo() {
        return kind == PostData.KIND_TOK;
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        if (mc.world == null) { cancel(mc); return; }
        if (mc.currentScreen != null && ticks < COUNTDOWN) { cancel(mc); return; }
        ticks++;
        if (ticks < COUNTDOWN && ticks % 20 == 1)
            mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.4f, 0.6f));
        if (ticks == COUNTDOWN) {
            prevHud = mc.options.hudHidden;
            mc.options.hudHidden = true;
        }
        int t = ticks - COUNTDOWN - 2;
        if (t >= 0 && requested < frames() && t % FRAME_GAP == 0) {
            final int index = requested++;
            if (index == 0)
                mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.0f, 0.8f));
            ScreenshotRecorder.takeScreenshot(mc.getFramebuffer(), img -> onImage(img, index));
        }
    }

    private static void onImage(NativeImage img, int index) {
        try {
            int tw = kind == PostData.KIND_TOK ? TOK_W : GRAM_W;
            int th = kind == PostData.KIND_TOK ? TOK_H : GRAM_H;
            byte[] px = downscale(img, tw, th);
            synchronized (Capture.class) {
                data.write(px, 0, px.length);
                received++;
            }
        } finally {
            img.close();
        }
        if (received >= frames()) MinecraftClient.getInstance().execute(Capture::finish);
    }

    private static void finish() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.options.hudHidden = prevHud;
        active = false;
        PostData p = new PostData();
        p.id = -1;
        p.kind = kind;
        p.width = kind == PostData.KIND_TOK ? TOK_W : GRAM_W;
        p.height = kind == PostData.KIND_TOK ? TOK_H : GRAM_H;
        p.frames = frames();
        p.pixels = data.toByteArray();
        p.author = PhoneState.me();
        p.time = System.currentTimeMillis();
        draft = p;
        if (mc.world != null)
            mc.setScreen(new PhoneScreen(kind == PostData.KIND_TOK ? PhoneScreen.AppId.CRAFTTOK : PhoneScreen.AppId.MINEGRAM));
    }

    private static void cancel(MinecraftClient mc) {
        if (ticks >= COUNTDOWN) mc.options.hudHidden = prevHud;
        active = false;
    }

    /** Schneidet die Mitte passend zu und verkleinert mit Mittelwert (sieht schön pixelig aus). */
    private static byte[] downscale(NativeImage img, int tw, int th) {
        int iw = img.getWidth(), ih = img.getHeight();
        double target = (double) tw / th;
        int cw = iw, ch = ih;
        if ((double) iw / ih > target) cw = (int) (ih * target); else ch = (int) (iw / target);
        int ox = (iw - cw) / 2, oy = (ih - ch) / 2;
        byte[] out = new byte[tw * th * 2];
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                int x0 = ox + x * cw / tw, x1 = Math.max(x0 + 1, ox + (x + 1) * cw / tw);
                int y0 = oy + y * ch / th, y1 = Math.max(y0 + 1, oy + (y + 1) * ch / th);
                int stepX = Math.max(1, (x1 - x0) / 4), stepY = Math.max(1, (y1 - y0) / 4);
                long r = 0, g = 0, b = 0, n = 0;
                for (int yy = y0; yy < y1; yy += stepY)
                    for (int xx = x0; xx < x1; xx += stepX) {
                        int c = img.getColorArgb(xx, yy);
                        r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255; n++;
                    }
                int argb = 0xFF000000 | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
                int v = PostData.toRgb565(argb);
                int i = (y * tw + x) * 2;
                out[i] = (byte) (v >> 8);
                out[i + 1] = (byte) v;
            }
        }
        return out;
    }
}
