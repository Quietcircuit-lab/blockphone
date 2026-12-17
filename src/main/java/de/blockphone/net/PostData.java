package de.blockphone.net;

import net.minecraft.network.PacketByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * Ein Beitrag in Minegram (Foto) oder Crafttok (kurzes Video aus mehreren Bildern).
 * Bilder sind als RGB565 (2 Bytes pro Pixel) gespeichert, Bild für Bild hintereinander.
 */
public final class PostData {
    public static final int KIND_GRAM = 0;
    public static final int KIND_TOK = 1;

    public long id;
    public int kind;
    public String author = "";
    public String caption = "";
    public int width;
    public int height;
    public int frames;
    public byte[] pixels = new byte[0];
    public long time;
    public List<String> likedBy = new ArrayList<>();
    public List<String> comments = new ArrayList<>(); // Format "Name: Text"

    public void write(PacketByteBuf buf) {
        buf.writeLong(id);
        buf.writeVarInt(kind);
        buf.writeString(author, 64);
        buf.writeString(caption, 512);
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(frames);
        buf.writeByteArray(pixels);
        buf.writeLong(time);
        writeList(buf, likedBy, 64);
        writeList(buf, comments, 512);
    }

    public static PostData read(PacketByteBuf buf) {
        PostData p = new PostData();
        p.id = buf.readLong();
        p.kind = buf.readVarInt();
        p.author = buf.readString(64);
        p.caption = buf.readString(512);
        p.width = buf.readVarInt();
        p.height = buf.readVarInt();
        p.frames = buf.readVarInt();
        p.pixels = buf.readByteArray(MAX_PIXEL_BYTES);
        p.time = buf.readLong();
        p.likedBy = readList(buf, 64);
        p.comments = readList(buf, 512);
        return p;
    }

    /** Nur Likes und Kommentare (für Aktualisierungen ohne Bilddaten). */
    public void writeMeta(PacketByteBuf buf) {
        buf.writeLong(id);
        writeList(buf, likedBy, 64);
        writeList(buf, comments, 512);
    }

    public static final int MAX_PIXEL_BYTES = 200_000;

    public boolean isValid() {
        if (kind != KIND_GRAM && kind != KIND_TOK) return false;
        if (width < 8 || height < 8 || width > 256 || height > 256) return false;
        if (frames < 1 || frames > 12) return false;
        return pixels.length == width * height * frames * 2;
    }

    static void writeList(PacketByteBuf buf, List<String> list, int max) {
        buf.writeVarInt(list.size());
        for (String s : list) buf.writeString(s, max);
    }

    static List<String> readList(PacketByteBuf buf, int max) {
        int n = buf.readVarInt();
        if (n < 0 || n > 10_000) throw new IllegalArgumentException("Liste zu lang");
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(buf.readString(max));
        return out;
    }

    /** ARGB-Farbe zu RGB565. */
    public static int toRgb565(int argb) {
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return ((r >> 3) << 11) | ((g >> 2) << 5) | (b >> 3);
    }

    /** RGB565 zu ARGB (voll deckend). */
    public static int fromRgb565(int c) {
        int r = (c >> 11) & 0x1F, g = (c >> 5) & 0x3F, b = c & 0x1F;
        r = (r << 3) | (r >> 2);
        g = (g << 2) | (g >> 4);
        b = (b << 3) | (b >> 2);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public int pixel(int frame, int x, int y) {
        int i = ((frame * height + y) * width + x) * 2;
        return fromRgb565(((pixels[i] & 0xFF) << 8) | (pixels[i + 1] & 0xFF));
    }
}
