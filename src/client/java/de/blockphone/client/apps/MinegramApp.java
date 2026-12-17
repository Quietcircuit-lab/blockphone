package de.blockphone.client.apps;

import de.blockphone.client.Capture;
import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.ImageCache;
import de.blockphone.client.PhoneState;
import de.blockphone.net.Payloads.*;
import de.blockphone.net.PostData;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Minegram: Fotos aus dem Spiel posten, liken und kommentieren. */
public class MinegramApp extends App {
    private double scrollY;
    private PostData commentsOf;
    private double commentScroll;
    private final TextInput commentInput = new TextInput(120, "Kommentar hinzufügen ...");
    private final TextInput captionInput = new TextInput(100, "Bildunterschrift schreiben ...");
    private static final int POST_H = 150;

    public MinegramApp() {
        commentInput.onEnter = this::sendComment;
        captionInput.onEnter = this::post;
    }

    @Override
    public void open() {
        PhoneState.requestFeed();
        if (draft() != null) captionInput.focused = true;
    }

    @Override
    public void close() {
        commentInput.focused = false;
        captionInput.focused = false;
    }

    private PostData draft() {
        return Capture.draft != null && Capture.draft.kind == PostData.KIND_GRAM ? Capture.draft : null;
    }

    @Override
    public boolean darkStatus() {
        return true;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, h, 0xFFFFFFFF);
        if (draft() != null) { renderCompose(c, mx, my); return; }
        if (commentsOf != null) { renderComments(c, mx, my); return; }

        List<PostData> posts = PhoneState.posts(PostData.KIND_GRAM);
        int top = 30;
        c.enableScissor(0, top, w, h);
        int y = top - (int) scrollY;
        if (posts.isEmpty()) {
            Gfx.pix(c, Gfx.CAMERA, w / 2 - 15, y + 30, 3, 0xFF262626);
            Gfx.center(c, "Noch keine Beiträge", w / 2, y + 62, 0xFF262626);
            Gfx.wrapped(c, "Tippe oben rechts auf die Kamera und mach das erste Foto!", 12, y + 76, w - 24, 0xFF8E8E8E);
        }
        for (PostData p : posts) {
            if (y > h || y + POST_H < top) { y += POST_H; continue; }
            Gfx.head(c, p.author, 6, y + 4, 12);
            Gfx.text(c, Gfx.trim(p.author, w - 70), 22, y + 6, 0xFF262626);
            Gfx.small(c, PhoneState.timeAgo(p.time), w - 6 - Gfx.smallWidth(PhoneState.timeAgo(p.time)), y + 7, 0xFF8E8E8E);
            int ih = w * p.height / p.width;
            ImageCache.draw(c, p, 0, 0, y + 20, w, ih);
            int ay = y + 22 + ih;
            boolean liked = p.likedBy.contains(PhoneState.me());
            Gfx.pix(c, Gfx.HEART, 6, ay + 2, 1, liked ? 0xFFED4956 : 0xFF262626);
            Gfx.pix(c, Gfx.BUBBLE, 22, ay + 2, 1, 0xFF262626);
            Gfx.pix(c, Gfx.SEND, 38, ay + 2, 1, 0xFF262626);
            Gfx.small(c, Lang.f("Gefällt %s Mal", p.likedBy.size()), 6, ay + 13, 0xFF262626);
            String cap = p.caption.isEmpty() ? "" : p.caption;
            Gfx.small(c, p.author, 6, ay + 21, 0xFF000000);
            Gfx.small(c, Gfx.trim(cap, (int) ((w - 14) / 0.75f) - Gfx.width(p.author) - 4), 6 + Gfx.smallWidth(p.author + " "), ay + 21, 0xFF262626);
            if (!p.comments.isEmpty()) Gfx.small(c, Lang.f("Alle %s Kommentare ansehen", p.comments.size()), 6, ay + 29, 0xFF8E8E8E);
            y += POST_H;
        }
        c.disableScissor();
        // Kopf
        Gfx.rect(c, 0, 0, w, 30, 0xFFFFFFFF);
        Gfx.rect(c, 0, 29, w, 1, 0xFFDBDBDB);
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(6, 15);
        m.scale(1.25f, 1.25f);
        Gfx.text(c, "Minegram", 0, 0, 0xFF262626);
        m.popMatrix();
        boolean hc = Gfx.in(mx, my, w - 20, 12, 16, 14);
        Gfx.pix(c, Gfx.CAMERA, w - 18, 15, 1, hc ? 0xFFD6366F : 0xFF262626);
    }

    private void renderComments(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, 30, 0xFFFFFFFF);
        Gfx.pix(c, Gfx.BACK, 6, 17, 1, 0xFF262626);
        Gfx.text(c, "Kommentare", 18, 16, 0xFF262626);
        Gfx.rect(c, 0, 29, w, 1, 0xFFDBDBDB);
        PostData p = commentsOf;
        int top = 30, bottom = h - 24;
        c.enableScissor(0, top, w, bottom);
        int y = top + 4 - (int) commentScroll;
        if (!p.caption.isEmpty()) {
            Gfx.head(c, p.author, 6, y, 12);
            y += line(c, p.author, p.caption, y);
            Gfx.rect(c, 0, y, w, 1, 0xFFEFEFEF);
            y += 4;
        }
        if (p.comments.isEmpty()) Gfx.small(c, "Noch keine Kommentare.", 6, y + 2, 0xFF8E8E8E);
        for (String s : p.comments) {
            int colon = s.indexOf(": ");
            String name = colon > 0 ? s.substring(0, colon) : "?";
            Gfx.head(c, name, 6, y, 12);
            y += line(c, name, colon > 0 ? s.substring(colon + 2) : s, y);
        }
        c.disableScissor();
        Gfx.rect(c, 0, h - 24, w, 1, 0xFFDBDBDB);
        commentInput.render(c, 5, h - 20, w - 10, 15, 0xFFF0F0F0, 0xFF262626);
    }

    private int line(DrawContext c, String name, String text, int y) {
        int w = w();
        Gfx.small(c, name, 22, y, 0xFF000000);
        var lines = Gfx.wrap(text, (int) ((w - 28) / 0.75f));
        for (int k = 0; k < lines.size(); k++) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(22, y + 8 + k * 8);
            m.scale(0.75f, 0.75f);
            c.drawText(Gfx.font(), lines.get(k), 0, 0, 0xFF262626, false);
            m.popMatrix();
        }
        return Math.max(16, 12 + lines.size() * 8);
    }

    private void renderCompose(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        PostData d = draft();
        Gfx.rect(c, 0, 0, w, 30, 0xFFFFFFFF);
        Gfx.text(c, "Neuer Beitrag", 6, 16, 0xFF262626);
        Gfx.rect(c, 0, 29, w, 1, 0xFFDBDBDB);
        int ih = w * d.height / d.width;
        ImageCache.draw(c, d, 0, 0, 34, w, ih);
        captionInput.render(c, 6, 40 + ih, w - 12, 16, 0xFFF0F0F0, 0xFF262626);
        int by = 62 + ih;
        boolean h1 = Gfx.in(mx, my, 6, by, 56, 18), h2 = Gfx.in(mx, my, w - 62, by, 56, 18);
        Gfx.round(c, 6, by, 56, 18, 4, h1 ? 0xFFE0E0E0 : 0xFFEFEFEF);
        Gfx.center(c, "Verwerfen", 34, by + 5, 0xFF262626);
        Gfx.round(c, w - 62, by, 56, 18, 4, h2 ? 0xFF4CB5F9 : 0xFF0095F6);
        Gfx.center(c, "Teilen", w - 34, by + 5, 0xFFFFFFFF);
    }

    private void post() {
        PostData d = draft();
        if (d == null) return;
        d.caption = captionInput.text.strip();
        PhoneState.send(new PostCreate(d));
        ImageCache.forget(d);
        Capture.draft = null;
        captionInput.text = "";
        captionInput.focused = false;
        scrollY = 0;
        PhoneState.toast("Dein Foto wird geteilt ...");
    }

    private void sendComment() {
        String t = commentInput.text.strip();
        if (t.isEmpty() || commentsOf == null) return;
        PhoneState.send(new PostComment(commentsOf.id, t));
        commentInput.text = "";
    }

    @Override
    public void tick() {
        // Beitrag könnte inzwischen gelöscht worden sein
        if (commentsOf != null && PhoneState.find(commentsOf.id) == null) commentsOf = null;
        else if (commentsOf != null) commentsOf = PhoneState.find(commentsOf.id);
    }

    @Override
    public boolean click(double x, double y, int button) {
        int w = w(), h = h();
        PostData d = draft();
        if (d != null) {
            int ih = w * d.height / d.width;
            int by = 62 + ih;
            if (Gfx.in(x, y, 6, by, 56, 18)) { ImageCache.forget(d); Capture.draft = null; captionInput.text = ""; captionInput.focused = false; }
            else if (Gfx.in(x, y, w - 62, by, 56, 18)) post();
            else captionInput.focused = Gfx.in(x, y, 6, 40 + ih, w - 12, 16);
            return true;
        }
        if (commentsOf != null) {
            if (y < 30 && x < 70) { back(); return true; }
            commentInput.focused = y > h - 24;
            return true;
        }
        if (Gfx.in(x, y, w - 22, 10, 20, 18)) {
            if (!PhoneState.serverHasMod()) PhoneState.toast("Zum Posten braucht der Server BlockPhone.");
            else Capture.start(PostData.KIND_GRAM);
            return true;
        }
        if (y < 30) return false;
        List<PostData> posts = PhoneState.posts(PostData.KIND_GRAM);
        double yy = y - 30 + scrollY;
        int i = (int) (yy / POST_H);
        if (i < 0 || i >= posts.size()) return true;
        PostData p = posts.get(i);
        int local = (int) (yy - i * POST_H);
        int ih = w * p.height / p.width;
        int ay = 22 + ih;
        if (local >= ay && local < ay + 12) {
            if (x < 18) PhoneState.send(new PostLike(p.id));
            else if (x < 34) openComments(p);
            else if (x < 50) PhoneState.toast("Geteilt! Alle auf dem Server sehen es schon.");
        } else if (local >= ay + 27) {
            openComments(p);
        }
        return true;
    }

    private void openComments(PostData p) {
        commentsOf = p;
        commentScroll = 0;
        commentInput.focused = true;
    }

    @Override
    public boolean scroll(double x, double y, double amount) {
        if (commentsOf != null) {
            commentScroll = Math.max(0, commentScroll - amount * 12);
            return true;
        }
        int n = PhoneState.posts(PostData.KIND_GRAM).size();
        double max = Math.max(0, n * POST_H - (h() - 34));
        scrollY = Math.max(0, Math.min(max, scrollY - amount * 20));
        return true;
    }

    @Override
    public boolean drag(double x, double y, double dx, double dy) {
        return scroll(x, y, dy / 20.0);
    }

    @Override
    public boolean key(int key, int mods) {
        if (draft() != null) return captionInput.key(key, mods);
        if (commentsOf != null) return commentInput.key(key, mods);
        return false;
    }

    @Override
    public boolean chr(String s) {
        if (draft() != null) return captionInput.chr(s);
        if (commentsOf != null) return commentInput.chr(s);
        return false;
    }

    @Override
    public boolean typing() {
        return captionInput.focused || commentInput.focused;
    }

    @Override
    public boolean back() {
        if (commentsOf != null) {
            commentsOf = null;
            commentInput.focused = false;
            return true;
        }
        return false;
    }
}
