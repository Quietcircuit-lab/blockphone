package de.blockphone.client.apps;

import de.blockphone.client.Capture;
import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.ImageCache;
import de.blockphone.client.PhoneState;
import de.blockphone.net.Payloads.*;
import de.blockphone.net.PostData;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/** Crafttok: kurze Clips zum Durchwischen. Eigene Clips nimmt man im Spiel auf. */
public class CraftTokApp extends App {
    private int index;
    private float slide;           // Animation beim Wischen
    private double dragAcc;
    private boolean comments;
    private double commentScroll;
    private final Set<Integer> likedClips = new HashSet<>();
    private final Map<Integer, List<String>> clipComments = new HashMap<>();
    private final TextInput commentInput = new TextInput(120, "Kommentar schreiben ...");
    private final TextInput captionInput = new TextInput(100, "Beschreibung (z. B. #minecraft)");
    private final long startTime = System.currentTimeMillis();
    private int seenVersion = -1;

    public CraftTokApp() {
        commentInput.onEnter = this::sendComment;
        captionInput.onEnter = this::post;
    }

    @Override
    public void open() {
        PhoneState.requestFeed();
        if (Capture.draft != null && Capture.draft.kind == PostData.KIND_TOK) captionInput.focused = true;
    }

    @Override
    public void close() {
        commentInput.focused = false;
        captionInput.focused = false;
    }

    private List<Object> feed() {
        List<Object> l = new ArrayList<>(PhoneState.posts(PostData.KIND_TOK));
        for (int i = 0; i < Clips.ALL.length; i++) l.add(i);
        return l;
    }

    private float time() {
        return (System.currentTimeMillis() - startTime) / 1000f;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (PhoneState.feedVersion != seenVersion) {
            seenVersion = PhoneState.feedVersion;
        }
        if (Capture.draft != null && Capture.draft.kind == PostData.KIND_TOK) { renderCompose(c, mx, my); return; }
        int w = w(), h = h();
        List<Object> feed = feed();
        index = Math.max(0, Math.min(index, feed.size() - 1));
        slide *= 0.7f;
        if (Math.abs(slide) < 0.5f) slide = 0;
        int off = Math.round(slide);
        drawItem(c, feed.get(index), 0, off, w, h);
        if (off > 0 && index > 0) drawItem(c, feed.get(index - 1), 0, off - h, w, h);
        if (off < 0 && index < feed.size() - 1) drawItem(c, feed.get(index + 1), 0, off + h, w, h);

        // Kopf
        Gfx.grad(c, 0, 0, w, 30, 0x80000000, 0x00000000);
        Gfx.smallCenter(c, "Folge ich", w / 2 - 24, 15, 0xA0FFFFFF);
        Gfx.smallCenter(c, "Für dich", w / 2 + 22, 15, 0xFFFFFFFF);
        Gfx.rect(c, w / 2 + 14, 23, 16, 1, 0xFFFFFFFF);
        boolean hoverPlus = Gfx.in(mx, my, w - 20, 11, 16, 14);
        Gfx.round(c, w - 20, 11, 16, 12, 3, hoverPlus ? 0xFFFF6B8A : 0xFFFE2C55);
        Gfx.pix(c, Gfx.PLUS, w - 16, 13, 1, 0xFFFFFFFF);

        if (!comments) sideBar(c, feed.get(index), mx, my);
        if (comments) renderComments(c, feed.get(index), mx, my);
    }

    private void drawItem(DrawContext c, Object item, int x, int y, int w, int h) {
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        if (item instanceof PostData p) {
            int frame = (int) (time() * 5) % p.frames;
            ImageCache.draw(c, p, frame, 0, 0, w, h);
            info(c, "@" + p.author, p.caption, Lang.f("Originalton - %s", p.author), w, h);
        } else {
            int i = (Integer) item;
            Clips.Clip clip = Clips.ALL[i];
            Clips.draw(c, i, w, h, time());
            info(c, "@" + clip.author(), clip.caption(), clip.sound(), w, h);
        }
        m.popMatrix();
    }

    private void info(DrawContext c, String author, String caption, String sound, int w, int h) {
        Gfx.grad(c, 0, h - 70, w, 70, 0x00000000, 0xA0000000);
        Gfx.shadow(c, Gfx.trim(author, w - 30), 6, h - 50, 0xFFFFFFFF);
        var lines = Gfx.wrap(caption, (int) ((w - 30) / 0.75f));
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            var mm = c.getMatrices();
            mm.pushMatrix();
            mm.translate(6, h - 39 + i * 8);
            mm.scale(0.75f, 0.75f);
            c.drawText(Gfx.font(), lines.get(i), 0, 0, 0xFFFFFFFF, true);
            mm.popMatrix();
        }
        Gfx.pix(c, Gfx.NOTE, 6, h - 17, 1, 0xFFFFFFFF);
        Gfx.small(c, Gfx.trim(sound, (int) ((w - 50) / 0.75f)), 15, h - 16, 0xFFFFFFFF);
        // drehende Schallplatte
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(w - 14, h - 14);
        m.rotate(time() * 2f);
        Gfx.item(c, Items.MUSIC_DISC_CAT, -8, -8, 16);
        m.popMatrix();
    }

    private void sideBar(DrawContext c, Object item, int mx, int my) {
        int w = w();
        int x = w - 19;
        String author;
        boolean liked;
        int likes, coms;
        if (item instanceof PostData p) {
            author = p.author;
            liked = p.likedBy.contains(PhoneState.me());
            likes = p.likedBy.size();
            coms = p.comments.size();
        } else {
            int i = (Integer) item;
            author = null;
            liked = likedClips.contains(i);
            likes = Clips.ALL[i].likes() + (liked ? 1 : 0);
            coms = Clips.ALL[i].comments().length + clipComments.getOrDefault(i, List.of()).size();
        }
        int y = 84;
        Gfx.rect(c, x - 1, y - 1, 16, 16, 0xFFFFFFFF);
        if (author != null) Gfx.head(c, author, x, y, 14);
        else { Gfx.rect(c, x, y, 14, 14, 0xFF333333); Gfx.item(c, Items.CREEPER_HEAD, x - 1, y - 1, 16); }
        y += 26;
        Gfx.pix(c, Gfx.HEART, x - 1, y, 2, 0x50000000);
        Gfx.pix(c, Gfx.HEART, x - 2, y - 1, 2, liked ? 0xFFFE2C55 : 0xFFFFFFFF);
        Gfx.smallCenter(c, count(likes), x + 7, y + 17, 0xFFFFFFFF);
        y += 30;
        Gfx.pix(c, Gfx.BUBBLE, x - 2, y, 2, 0xFFFFFFFF);
        Gfx.smallCenter(c, count(coms), x + 7, y + 16, 0xFFFFFFFF);
        y += 28;
        Gfx.pix(c, Gfx.SHARE, x - 1, y, 2, 0xFFFFFFFF);
        Gfx.smallCenter(c, "Teilen", x + 7, y + 16, 0xFFFFFFFF);
    }

    static String count(int n) {
        if (n >= 10000) return (n / 1000) + "K";
        if (n >= 1000) return String.format(Locale.GERMAN, "%.1fK", n / 1000f);
        return String.valueOf(n);
    }

    private List<String> commentsOf(Object item) {
        if (item instanceof PostData p) return p.comments;
        int i = (Integer) item;
        List<String> l = new ArrayList<>(Arrays.asList(Clips.ALL[i].comments()));
        l.addAll(clipComments.getOrDefault(i, List.of()));
        return l;
    }

    private void renderComments(DrawContext c, Object item, int mx, int my) {
        int w = w(), h = h();
        int top = h / 3;
        Gfx.rect(c, 0, 0, w, top, 0x60000000);
        Gfx.round(c, 0, top, w, h - top + 8, 8, 0xFFFFFFFF);
        List<String> list = commentsOf(item);
        Gfx.smallCenter(c, Lang.f("%s Kommentare", list.size()), w / 2, top + 6, 0xFF111111);
        Gfx.small(c, "x", w - 10, top + 5, 0xFF666666);
        int listTop = top + 16, listBottom = h - 24;
        c.enableScissor(0, listTop, w, listBottom);
        int y = listTop - (int) commentScroll;
        for (String raw : list) {
            String s = Lang.t(raw);
            int colon = s.indexOf(": ");
            String name = colon > 0 ? s.substring(0, colon) : "?";
            String text = colon > 0 ? s.substring(colon + 2) : s;
            Gfx.head(c, name, 6, y + 2, 10);
            Gfx.small(c, name, 20, y + 1, 0xFF8A8A8A);
            var lines = Gfx.wrap(text, (int) ((w - 26) / 0.75f));
            for (int k = 0; k < lines.size(); k++) {
                var m = c.getMatrices();
                m.pushMatrix();
                m.translate(20, y + 9 + k * 8);
                m.scale(0.75f, 0.75f);
                c.drawText(Gfx.font(), lines.get(k), 0, 0, 0xFF111111, false);
                m.popMatrix();
            }
            y += 12 + lines.size() * 8;
        }
        c.disableScissor();
        Gfx.rect(c, 0, h - 24, w, 1, 0xFFEEEEEE);
        commentInput.render(c, 5, h - 20, w - 10, 15, 0xFFF1F1F2, 0xFF111111);
    }

    private void renderCompose(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        PostData d = Capture.draft;
        Gfx.rect(c, 0, 0, w, h, 0xFF000000);
        int pw = 90, ph = 160;
        ImageCache.draw(c, d, (int) (time() * 5) % d.frames, (w - pw) / 2, 16, pw, ph);
        Gfx.outline(c, (w - pw) / 2 - 1, 15, pw + 2, ph + 2, 0xFF444444);
        captionInput.render(c, 6, h - 54, w - 12, 16, 0xFF222222, 0xFFFFFFFF);
        boolean h1 = Gfx.in(mx, my, 6, h - 32, 56, 18), h2 = Gfx.in(mx, my, w - 62, h - 32, 56, 18);
        Gfx.round(c, 6, h - 32, 56, 18, 4, h1 ? 0xFF555555 : 0xFF333333);
        Gfx.center(c, "Verwerfen", 34, h - 27, 0xFFFFFFFF);
        Gfx.round(c, w - 62, h - 32, 56, 18, 4, h2 ? 0xFFFF6B8A : 0xFFFE2C55);
        Gfx.center(c, "Posten", w - 34, h - 27, 0xFFFFFFFF);
    }

    private void post() {
        PostData d = Capture.draft;
        if (d == null) return;
        d.caption = captionInput.text.strip();
        PhoneState.send(new PostCreate(d));
        ImageCache.forget(d);
        Capture.draft = null;
        captionInput.text = "";
        captionInput.focused = false;
        index = 0;
        PhoneState.toast("Dein Clip wird hochgeladen ...");
    }

    private void sendComment() {
        String t = commentInput.text.strip();
        if (t.isEmpty()) return;
        List<Object> feed = feed();
        Object item = feed.get(Math.min(index, feed.size() - 1));
        if (item instanceof PostData p) PhoneState.send(new PostComment(p.id, t));
        else clipComments.computeIfAbsent((Integer) item, k -> new ArrayList<>()).add(PhoneState.me() + ": " + t);
        commentInput.text = "";
    }

    private void like(Object item) {
        if (item instanceof PostData p) PhoneState.send(new PostLike(p.id));
        else {
            int i = (Integer) item;
            if (!likedClips.remove(i)) likedClips.add(i);
        }
    }

    private void move(int dir) {
        int n = feed().size();
        int ni = Math.max(0, Math.min(n - 1, index + dir));
        if (ni != index) {
            slide = dir > 0 ? h() : -h();
            index = ni;
        }
    }

    @Override
    public boolean click(double x, double y, int button) {
        int w = w(), h = h();
        if (Capture.draft != null && Capture.draft.kind == PostData.KIND_TOK) {
            if (Gfx.in(x, y, 6, h - 32, 56, 18)) { ImageCache.forget(Capture.draft); Capture.draft = null; captionInput.text = ""; captionInput.focused = false; }
            else if (Gfx.in(x, y, w - 62, h - 32, 56, 18)) post();
            else captionInput.focused = y > h - 56 && y < h - 36;
            return true;
        }
        if (Gfx.in(x, y, w - 22, 9, 20, 16)) {
            if (!PhoneState.serverHasMod()) PhoneState.toast("Zum Posten braucht der Server BlockPhone.");
            else Capture.start(PostData.KIND_TOK);
            return true;
        }
        List<Object> feed = feed();
        Object item = feed.get(index);
        if (comments) {
            if (y < h / 3.0 || (y < h / 3.0 + 14 && x > w - 16)) { comments = false; commentInput.focused = false; }
            else commentInput.focused = y > h - 24;
            return true;
        }
        int sx = w - 19;
        if (Gfx.in(x, y, sx - 4, 108, 22, 26)) { like(item); return true; }
        if (Gfx.in(x, y, sx - 4, 138, 22, 26)) { comments = true; commentScroll = 0; return true; }
        if (Gfx.in(x, y, sx - 4, 166, 22, 26)) { PhoneState.toast("Link kopiert! (Naja, fast.)"); return true; }
        dragAcc = 0;
        return true;
    }

    @Override
    public boolean drag(double x, double y, double dx, double dy) {
        if (comments || Capture.draft != null) return false;
        dragAcc += dy;
        if (dragAcc < -25) { move(1); dragAcc = 0; }
        else if (dragAcc > 25) { move(-1); dragAcc = 0; }
        return true;
    }

    @Override
    public boolean scroll(double x, double y, double amount) {
        if (comments) {
            commentScroll = Math.max(0, commentScroll - amount * 12);
            return true;
        }
        move(amount < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean key(int key, int mods) {
        if (Capture.draft != null && captionInput.key(key, mods)) return true;
        if (comments && commentInput.key(key, mods)) return true;
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) { move(1); return true; }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) { move(-1); return true; }
        if (key == GLFW.GLFW_KEY_L) { like(feed().get(index)); return true; }
        return false;
    }

    @Override
    public boolean chr(String s) {
        if (Capture.draft != null) return captionInput.chr(s);
        return comments && commentInput.chr(s);
    }

    @Override
    public boolean typing() {
        return captionInput.focused || commentInput.focused;
    }

    @Override
    public boolean back() {
        if (comments) {
            comments = false;
            commentInput.focused = false;
            return true;
        }
        return false;
    }
}
