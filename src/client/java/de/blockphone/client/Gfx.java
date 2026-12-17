package de.blockphone.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;

import java.util.List;

/** Kleine Zeichen-Hilfen im Pixel-Stil. */
public final class Gfx {
    private Gfx() {}

    public static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int color) {
        if (w > 0 && h > 0) c.fill(x, y, x + w, y + h, color);
    }

    public static void grad(DrawContext c, int x, int y, int w, int h, int top, int bottom) {
        c.fillGradient(x, y, x + w, y + h, top, bottom);
    }

    /** Abgerundetes Rechteck mit Pixel-Ecken. */
    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { rect(c, x, y, w, h, color); return; }
        rect(c, x, y + r, w, h - 2 * r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            rect(c, x + inset, y + i, w - 2 * inset, 1, color);
            rect(c, x + inset, y + h - 1 - i, w - 2 * inset, 1, color);
        }
    }

    public static void outline(DrawContext c, int x, int y, int w, int h, int color) {
        rect(c, x, y, w, 1, color);
        rect(c, x, y + h - 1, w, 1, color);
        rect(c, x, y, 1, h, color);
        rect(c, x + w - 1, y, 1, h, color);
    }

    public static void circle(DrawContext c, int cx, int cy, int r, int color) {
        round(c, cx - r, cy - r, 2 * r, 2 * r, r, color);
    }

    /** Pixel-Bild aus Textzeilen; '#' wird gemalt. */
    public static void pix(DrawContext c, String[] rows, int x, int y, int s, int color) {
        for (int j = 0; j < rows.length; j++) {
            String row = rows[j];
            for (int i = 0; i < row.length(); i++) if (row.charAt(i) == '#') rect(c, x + i * s, y + j * s, s, s, color);
        }
    }

    public static void text(DrawContext c, String s, int x, int y, int color) {
        s = Lang.t(s);
        c.drawText(font(), s, x, y, color, false);
    }

    public static void shadow(DrawContext c, String s, int x, int y, int color) {
        s = Lang.t(s);
        c.drawText(font(), s, x, y, color, true);
    }

    public static void center(DrawContext c, String s, int cx, int y, int color) {
        s = Lang.t(s);
        c.drawText(font(), s, cx - font().getWidth(s) / 2, y, color, false);
    }

    public static void centerShadow(DrawContext c, String s, int cx, int y, int color) {
        s = Lang.t(s);
        c.drawText(font(), s, cx - font().getWidth(s) / 2, y, color, true);
    }

    public static void right(DrawContext c, String s, int rx, int y, int color) {
        s = Lang.t(s);
        c.drawText(font(), s, rx - font().getWidth(s), y, color, false);
    }

    public static int width(String s) {
        s = Lang.t(s);
        return font().getWidth(s);
    }

    public static String trim(String s, int w) {
        s = Lang.t(s);
        if (font().getWidth(s) <= w) return s;
        return font().trimToWidth(s, w - font().getWidth("...")) + "...";
    }

    /** Kleiner Text (Faktor 0.75). */
    public static void small(DrawContext c, String s, int x, int y, int color) {
        s = Lang.t(s);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(0.75f, 0.75f);
        c.drawText(font(), s, 0, 0, color, false);
        c.getMatrices().popMatrix();
    }

    public static void smallCenter(DrawContext c, String s, int cx, int y, int color) {
        s = Lang.t(s);
        small(c, s, cx - Math.round(font().getWidth(s) * 0.75f / 2f), y, color);
    }

    public static int smallWidth(String s) {
        s = Lang.t(s);
        return Math.round(font().getWidth(s) * 0.75f);
    }

    public static List<OrderedText> wrap(String s, int w) {
        s = Lang.t(s);
        return font().wrapLines(StringVisitable.plain(s), w);
    }

    /** Text mit Umbruch, gibt die benutzte Höhe zurück. */
    public static int wrapped(DrawContext c, String s, int x, int y, int w, int color) {
        List<OrderedText> lines = wrap(s, w);
        for (int i = 0; i < lines.size(); i++) c.drawText(font(), lines.get(i), x, y + i * 10, color, false);
        return lines.size() * 10;
    }

    public static void item(DrawContext c, Item item, int x, int y, float size) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(size / 16f, size / 16f);
        c.drawItem(new ItemStack(item), 0, 0);
        c.getMatrices().popMatrix();
    }

    /** Kopf eines Spielers (Skin), sonst ein farbiges Feld mit Anfangsbuchstaben. */
    public static void head(DrawContext c, String name, int x, int y, int size) {
        ClientPlayNetworkHandler nh = MinecraftClient.getInstance().getNetworkHandler();
        PlayerListEntry e = nh == null || name == null ? null : nh.getPlayerListEntry(name);
        if (e != null) {
            PlayerSkinDrawer.draw(c, e.getSkinTextures(), x, y, size);
            return;
        }
        int h = name == null ? 0 : name.hashCode();
        int col = 0xFF000000 | (0x404040 + (h & 0x7F7F7F));
        rect(c, x, y, size, size, col);
        String l = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        center(c, l, x + size / 2 + 1, y + (size - 8) / 2, 0xFFFFFFFF);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public static int mix(int a, int b, float t) {
        int aa = a >>> 24, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = b >>> 24, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int darker(int c, float f) {
        return mix(c, 0xFF000000 | 0, f) | 0xFF000000;
    }

    public static int lighter(int c, float f) {
        return mix(c, 0xFFFFFFFF, f);
    }

    /** Helligkeit 0..1, für lesbare Schrift auf Farben. */
    public static float lum(int c) {
        return (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
    }

    // ---- Pixel-Symbole ----
    public static final String[] HANDSET = {
            "##........",
            "###.......",
            "###.......",
            ".##.......",
            ".##.......",
            "..##......",
            "...##..##.",
            "....######",
            ".....#####",
            ".......##."};
    public static final String[] HEART = {
            ".##...##.",
            "####.####",
            "#########",
            "#########",
            ".#######.",
            "..#####..",
            "...###...",
            "....#...."};
    public static final String[] BUBBLE = {
            ".#######.",
            "#########",
            "#########",
            "#########",
            ".#######.",
            "..##.....",
            ".#......."};
    public static final String[] CAMERA = {
            "...###....",
            "##########",
            "#...##...#",
            "#..####..#",
            "#..####..#",
            "#...##...#",
            "##########"};
    public static final String[] PLUS = {
            "...##...",
            "...##...",
            "...##...",
            "########",
            "########",
            "...##...",
            "...##...",
            "...##..."};
    public static final String[] BACK = {
            "...#..",
            "..#...",
            ".#....",
            "#.....",
            ".#....",
            "..#...",
            "...#.."};
    public static final String[] SEND = {
            "#.......",
            "###.....",
            "#####...",
            "#######.",
            "#####...",
            "###.....",
            "#......."};
    public static final String[] SHARE = {
            ".....#..",
            ".....##.",
            "#######.",
            "########",
            "#....##.",
            "#....#..",
            "#......."};
    public static final String[] GEAR = {
            "...##...",
            ".#.##.#.",
            "..####..",
            "###..###",
            "###..###",
            "..####..",
            ".#.##.#.",
            "...##..."};
    public static final String[] BAG = {
            "..####..",
            ".#....#.",
            "########",
            "########",
            "########",
            "########",
            ".######."};
    public static final String[] NOTE = {
            "...####",
            "...#..#",
            "...#..#",
            "...#..#",
            ".###.##",
            "####.##",
            ".##...."};
}
