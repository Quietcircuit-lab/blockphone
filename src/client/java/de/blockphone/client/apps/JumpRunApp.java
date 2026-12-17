package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.PhoneConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/**
 * Das Jump and Run aus dem Artefakt, jetzt im Minecraft-Look:
 * Grasblock-Inseln, Goldnuggets als Münzen, Zucker als Turbo und eine Feuerwerksrakete.
 * Shop mit 20 Charakteren, Einstellungen mit Lautstärke, drei Schwierigkeiten.
 */
public class JumpRunApp extends App {
    // ---------------- Spielwerte wie im Original ----------------
    private static final double G = 0.62, SPD = 4.6, JUMP = -13.2;
    private static final int WH = 540;
    private static final int BOOST = 300, ROCKET_N = 20, ITEM_GAP = 15;

    record Level(String key, String name, String sub, double[] g, double[] w, double[] dy, double[] tg, double item, boolean cap) {}

    static final Level[] LEVELS = {
            new Level("einfach", "Einfach", "breite Plattformen, kleine Lücken", new double[]{40, 55, 35}, new double[]{200, 50, 60}, new double[]{-70, 140}, new double[]{130, 40}, .2, false),
            new Level("normal", "Normal", "mittlere Plattformen und Lücken", new double[]{55, 80, 70}, new double[]{150, 60, 60}, new double[]{-95, 180}, new double[]{150, 50}, .15, false),
            new Level("schwer", "Schwer", "schmale Plattformen, große Lücken", new double[]{85, 85, 60}, new double[]{105, 35, 45}, new double[]{-100, 190}, new double[]{170, 50}, .1, true),
    };

    record Ch(String n, int b, int s, String a, int p) {}

    static final int RAINBOW = -1;
    static final Ch[] CH = {
            new Ch("Flitz", 0xFFE2453C, 0xFFFFCF3A, "", 0),
            new Ch("Kiwi", 0xFF4CAF50, 0xFFFFF3B0, "leaf", 10),
            new Ch("Blubb", 0xFF2D8CF0, 0xFFFFCF3A, "cap", 15),
            new Ch("Mimi", 0xFFFF8AC2, 0xFFFFFFFF, "bow", 20),
            new Ch("Kater", 0xFFFF9F43, 0xFF2B3A67, "cat", 25),
            new Ch("Hoppel", 0xFFC9C9DC, 0xFFFF8AC2, "bunny", 30),
            new Ch("Pflaume", 0xFF8E5CD9, 0xFFFFE066, "beanie", 40),
            new Ch("Bolt", 0xFFF2C230, 0xFFE2453C, "antenna", 50),
            new Ch("Minze", 0xFF2FC4A3, 0xFFFF7A45, "headband", 60),
            new Ch("Professor", 0xFF5A6B8C, 0xFFFFCF3A, "glasses", 75),
            new Ch("Kirsche", 0xFFB5174B, 0xFFFFD6E8, "flower", 90),
            new Ch("Schatten", 0xFF2B2F3A, 0xFFE2453C, "ninja", 100),
            new Ch("Kapitän", 0xFF1F4E79, 0xFFE2453C, "pirate", 120),
            new Ch("Teufelchen", 0xFFD7263D, 0xFF2B2F3A, "horns", 150),
            new Ch("Engel", 0xFFEEF2FA, 0xFF9AD0FF, "halo", 175),
            new Ch("Punk", 0xFF6BCF3A, 0xFFFF3D8B, "mohawk", 200),
            new Ch("Gentleman", 0xFF3A3A52, 0xFFE2453C, "tophat", 250),
            new Ch("Astro", 0xFFE8ECF5, 0xFFFF7A45, "helmet", 300),
            new Ch("König", 0xFFF2B705, 0xFFD7263D, "crown", 400),
            new Ch("Regenbogen", RAINBOW, RAINBOW, "crown", 500),
    };

    // ---------------- Zustand ----------------
    static final class Plat {
        double x, y, w, h = 26, seed;
        boolean hit, wide;
        String item;
        int born, n;
    }

    static final class Fx {
        double x, y, vx, vy;
        int life, c, r;
    }

    static final class Rocket {
        double sx, sy, tx, ty;
        int t, dur;
    }

    private final Random rnd = new Random();
    private double W = 965;
    private final List<Plat> plats = new ArrayList<>();
    private final List<Fx> fx = new ArrayList<>();
    private final List<Integer> itemNs = new ArrayList<>();
    private final double[][] clouds = new double[14][4];

    // Spieler
    private double px, py, pvx, pvy, squash;
    private final double pw = 34, ph = 44;
    private Plat on;
    private int face = 1, speedT;
    private Rocket rocket;

    private double cam;
    private int score, t, coyote, jumpBuf;
    private boolean dead, started, paused;
    private String toast;
    private int toastT;
    private boolean kl, kr, kj, jumpHeld;

    private Level lvl;
    private int best;

    // Menüs: 0 = keins, 1 = Einstellungen, 2 = Shop
    private int menu;
    private int setPage, shopPage;

    private long prevNanos;
    private double acc;

    // Musik
    private static final int[] MEL = {72, 76, 79, 76, 81, 79, 76, 74, 72, 74, 76, 79, 76, 74, 72, 0, 77, 81, 84, 81, 79, 76, 72, 76, 74, 76, 74, 72, 74, 0, 67, 0};
    private static final int[] BASS = {48, 55, 48, 55, 45, 52, 45, 52, 41, 48, 41, 48, 43, 50, 43, 50};
    private static final double EIGHTH = .26;
    private int step;
    private long nextNote;

    public JumpRunApp() {
        PhoneConfig cfg = PhoneConfig.get();
        lvl = level(cfg.jrLevel);
        best = bestOf(lvl);
        for (double[] cl : clouds) {
            cl[0] = rnd.nextDouble() * W * 1.5;
            cl[1] = rnd.nextDouble();
            cl[2] = .5 + rnd.nextDouble() * 1.1;
            cl[3] = .15 + rnd.nextDouble() * .45;
        }
        reset();
    }

    private static Level level(String key) {
        for (Level l : LEVELS) if (l.key.equals(key)) return l;
        return LEVELS[1];
    }

    private static int bestOf(Level l) {
        return PhoneConfig.get().jrBest.getOrDefault(l.key, 0);
    }

    @Override
    public boolean landscape() {
        return true;
    }

    @Override
    public boolean statusBar() {
        return false;
    }

    @Override
    public void open() {
        prevNanos = System.nanoTime();
        acc = 0;
        nextNote = System.nanoTime() + 100_000_000L;
        kl = kr = kj = jumpHeld = false;
    }

    @Override
    public void close() {
        kl = kr = kj = jumpHeld = false;
        PhoneConfig.get().save();
    }

    private double r() {
        return rnd.nextDouble();
    }

    // ---------------- Spiel-Logik (wie im Original) ----------------

    private Plat mkPlat(double x, double y, double w) {
        Plat p = new Plat();
        p.x = x; p.y = y; p.w = w; p.seed = r();
        return p;
    }

    private void addPlat() {
        Plat l = plats.get(plats.size() - 1);
        double diff = Math.min(score / 40.0, 1);
        double nx = l.x + l.w;
        boolean wide = speedT > 0 && (nx - px) / 6.5 < speedT - 25;
        Level L = lvl;
        double gap = wide ? L.tg[0] + r() * (L.tg[1] + 25 * diff) : L.g[0] + r() * (L.g[1] + L.g[2] * diff);
        double ny = l.y + (L.dy[0] + r() * L.dy[1]);
        if (wide) ny = Math.max(ny, l.y - 75);
        ny = Math.max(WH - 370, Math.min(WH - 150, ny));
        if (L.cap) {
            double up = l.y - ny, v = -JUMP, d = v * v - 2 * G * up;
            double tl = d > 0 ? (v + Math.sqrt(d)) / G : 0;
            gap = Math.min(gap, (wide ? 8 : SPD) * tl * .85 + 10);
        }
        double w = L.w[0] - L.w[1] * diff + r() * L.w[2];
        Plat p = mkPlat(nx + gap, ny, w);
        p.wide = wide;
        p.born = t;
        p.n = l.n + 1;
        double q = r();
        int lastN = itemNs.isEmpty() ? -99 : itemNs.get(itemNs.size() - 1);
        if (p.n > 4 && p.n - lastN >= ITEM_GAP && q < L.item) {
            p.item = q < L.item * .3 ? "rocket" : "speed";
            itemNs.add(p.n);
        }
        plats.add(p);
    }

    private void cut(int i) {
        int n = plats.get(i).n;
        itemNs.removeIf(v -> v >= n);
        while (plats.size() > i) plats.remove(plats.size() - 1);
    }

    private void rebuild(boolean wantWide) {
        int i = -1;
        for (int k = 0; k < plats.size(); k++) {
            Plat p = plats.get(k);
            if (p.x > cam + W && p.wide == wantWide) { i = k; break; }
        }
        if (i < 1) return;
        cut(i);
        while (plats.get(plats.size() - 1).x < cam + W + 300) addPlat();
    }

    private void reset() {
        px = 80; py = WH - 240; pvx = pvy = 0; on = null; face = 1; squash = 0; speedT = 0; rocket = null;
        fx.clear(); toast = null; itemNs.clear();
        plats.clear();
        Plat first = mkPlat(30, WH - 150, 220);
        first.hit = true;
        plats.add(first);
        score = 0; dead = false; cam = 0; coyote = 0; jumpBuf = 0;
        for (int i = 0; i < 8; i++) addPlat();
    }

    private void gain(int n) {
        score += n;
        PhoneConfig.get().jrWallet += n;
        sfx(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f + rnd.nextFloat() * 0.4f, 0.5f);
    }

    private void update() {
        t++;
        for (Fx f : fx) { f.x += f.vx; f.y += f.vy; f.life--; }
        fx.removeIf(f -> f.life <= 0);
        if (toast != null && --toastT <= 0) toast = null;
        if (dead || !started || paused || menu != 0) return;
        if (rocket != null) { flyRocket(); return; }
        if (speedT > 0) {
            if (--speedT == 0) rebuild(true);
            if (t % 2 == 0) addFx(px + pw / 2 - face * 14, py + 10 + r() * 28, -pvx * .2, 0, 16, 0xFFFFE066, 4);
        }
        int dir = (kr ? 1 : 0) - (kl ? 1 : 0);
        pvx += (dir * SPD * (speedT > 0 ? 1.75 : 1) - pvx) * (on != null ? .35 : .12);
        if (dir != 0) face = dir;
        if (kj) { jumpBuf = 8; kj = false; }
        if (jumpBuf > 0) jumpBuf--;
        if (on != null) coyote = 6; else if (coyote > 0) coyote--;
        if (jumpBuf > 0 && coyote > 0) {
            pvy = JUMP; on = null; coyote = 0; jumpBuf = 0; squash = -0.25;
            sfx(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.5f, 0.6f);
        }
        pvy = Math.min(pvy + G, 16);
        double oy = py;
        px += pvx;
        py += pvy;
        on = null;
        for (Plat p : plats) {
            if (pvy >= 0 && oy + ph <= p.y + 1 && py + ph >= p.y && px + pw > p.x + 4 && px < p.x + p.w - 4) {
                if (pvy > 4) squash = .25;
                py = p.y - ph; pvy = 0; on = p;
                if (!p.hit) { p.hit = true; gain(1); }
            }
        }
        for (Plat p : plats) {
            if (p.item == null) continue;
            double ix = p.x + p.w / 2, iy = p.y - 38 + Math.sin(t / 14.0 + p.seed * 6) * 4;
            if (Math.abs(px + pw / 2 - ix) < 30 && Math.abs(py + ph / 2 - iy) < 36) {
                String it = p.item;
                p.item = null;
                burst(ix, iy, it.equals("rocket") ? 0xFFFF7A45 : 0xFFFFE066);
                if (it.equals("speed")) {
                    speedT = BOOST;
                    say("Turbo!");
                    sfx(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.6f, 0.5f);
                    rebuild(false);
                } else startRocket();
            }
        }
        if (px < cam) { px = cam; pvx = 0; }
        squash *= .82;
        double target = px - W * .35;
        if (target > cam) cam += (target - cam) * .1;
        while (plats.get(plats.size() - 1).x < cam + W + 300) addPlat();
        while (!plats.isEmpty() && plats.get(0).x + plats.get(0).w < cam - 200) plats.remove(0);
        if (py > WH + 60) gameOver();
    }

    private void say(String m) {
        toast = m;
        toastT = 90;
    }

    private void addFx(double x, double y, double vx, double vy, int life, int c, int r) {
        Fx f = new Fx();
        f.x = x; f.y = y; f.vx = vx; f.vy = vy; f.life = life; f.c = c; f.r = r;
        fx.add(f);
    }

    private void burst(double bx, double by, int c) {
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * 6.28;
            addFx(bx, by, Math.cos(a) * 4, Math.sin(a) * 4, 24, c, 5);
        }
    }

    private void startRocket() {
        int i = -1;
        for (int k = 0; k < plats.size(); k++) if (!plats.get(k).hit && plats.get(k).x > px) { i = k; break; }
        if (i < 0) { addPlat(); i = plats.size() - 1; }
        speedT = 0;
        while (plats.size() < i + ROCKET_N) addPlat();
        int j = -1;
        for (int k = i + ROCKET_N; k < plats.size(); k++) if (plats.get(k).wide) { j = k; break; }
        if (j > 0) cut(j);
        Plat tg = plats.get(i + ROCKET_N - 1);
        rocket = new Rocket();
        rocket.sx = px; rocket.sy = py; rocket.tx = tg.x + tg.w / 2 - pw / 2; rocket.ty = tg.y - ph; rocket.dur = 190;
        pvx = 0; pvy = 0; on = null; face = 1;
        say(Lang.f("Rakete! +%s", ROCKET_N));
        sfx(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, 0.8f);
    }

    private void flyRocket() {
        Rocket R = rocket;
        R.t++;
        double k = (double) R.t / R.dur;
        double e = k < .5 ? 2 * k * k : 1 - Math.pow(-2 * k + 2, 2) / 2;
        double lift = Math.max(0, Math.min(R.sy, R.ty) - 80);
        px = R.sx + (R.tx - R.sx) * e;
        py = R.sy + (R.ty - R.sy) * e - Math.sin(k * Math.PI) * lift;
        for (int i = 0; i < 2; i++)
            addFx(px + pw / 2 - 30, py + ph + 8 + (r() - .5) * 8, -2 - r() * 3, (r() - .5) * 1.5, 20, r() < .5 ? 0xFFFF7A45 : 0xFFFFD23A, 6);
        for (Plat p : plats) if (!p.hit && p.x + p.w < px) { p.hit = true; p.item = null; gain(1); }
        cam = Math.max(cam, px - W * .35);
        while (plats.get(plats.size() - 1).x < cam + W + 300) addPlat();
        while (!plats.isEmpty() && plats.get(0).x + plats.get(0).w < cam - 200) plats.remove(0);
        if (R.t >= R.dur) { rocket = null; py = R.ty; pvy = 0; }
    }

    private void gameOver() {
        dead = true;
        PhoneConfig cfg = PhoneConfig.get();
        if (score > best) {
            best = score;
            cfg.jrBest.put(lvl.key, best);
        }
        cfg.save();
        sfx(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), 0.6f, 0.8f);
    }

    private void pickLevel(Level l) {
        lvl = l;
        best = bestOf(l);
        PhoneConfig.get().jrLevel = l.key;
        PhoneConfig.get().save();
    }

    // ---------------- Ton ----------------

    private void sfx(SoundEvent s, float pitch, float vol) {
        float v = PhoneConfig.get().jrSfx / 100f * vol;
        if (v > 0.01f) mc.getSoundManager().play(PositionedSoundInstance.ui(s, pitch, v));
    }

    private static float notePitch(int midi, int base) {
        float p = (float) Math.pow(2, (midi - base) / 12.0);
        while (p > 2f) p /= 2;
        while (p < .5f) p *= 2;
        return p;
    }

    private void music() {
        float vm = PhoneConfig.get().jrMusic / 100f;
        long now = System.nanoTime();
        if (now - nextNote > 1_000_000_000L) nextNote = now;
        while (nextNote <= now) {
            if (vm > 0.01f) {
                int m = MEL[step % 32];
                if (m != 0) mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), notePitch(m - 12, 66), 0.35f * vm));
                if (step % 2 == 0) mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), notePitch(BASS[(step / 2) % 16], 42), 0.45f * vm));
            }
            step++;
            nextNote += (long) (EIGHTH * 1e9);
        }
    }

    // ---------------- Zeichnen ----------------

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int sw = w(), sh = h();
        W = WH * (double) sw / sh;
        long now = System.nanoTime();
        acc += Math.min((now - prevNanos) / 1e6, 100);
        prevNanos = now;
        while (acc >= 1000.0 / 60) { update(); acc -= 1000.0 / 60; }
        music();

        float k = (float) sh / WH;
        var m = c.getMatrices();
        m.pushMatrix();
        m.scale(k, k);
        drawWorld(c);
        m.popMatrix();
        hud(c, mx, my);
        if (!started) startMenu(c, mx, my);
        else if (dead && menu == 0) overMenu(c, mx, my);
        if (menu == 1) settingsMenu(c, mx, my);
        if (menu == 2) shopMenu(c, mx, my);
    }

    private void drawWorld(DrawContext c) {
        int Wi = (int) Math.ceil(W);
        Gfx.grad(c, 0, 0, Wi, (int) (WH * .7), 0xFF3D9CF0, 0xFFA9DCFF);
        Gfx.grad(c, 0, (int) (WH * .7), Wi, WH - (int) (WH * .7), 0xFFA9DCFF, 0xFFE4F5FF);
        // eckige Sonne
        Gfx.rect(c, Wi - 150, 50, 80, 80, 0x40FFF7C8);
        Gfx.rect(c, Wi - 140, 60, 60, 60, 0xF0FFF7C8);
        // Minecraft-Wolken
        for (double[] cl : clouds) {
            double span = W + 260;
            double cx = ((cl[0] - cam * cl[3] - t * .15 * cl[2]) % span + span) % span - 180;
            int cy = (int) (20 + cl[1] * Math.max(260, WH - 300));
            int a = (int) Math.min(255, (.55 + cl[3]) * 255);
            int col = (a << 24) | 0xFFFFFF;
            int s = (int) (cl[2] * 10);
            Gfx.rect(c, (int) cx, cy, 12 * s, 3 * s, col);
            Gfx.rect(c, (int) cx + 2 * s, cy - 2 * s, 6 * s, 2 * s, col);
        }
        for (Plat p : plats) drawPlat(c, p);
        for (Fx f : fx) {
            int a = (int) (Math.min(1, f.life / 12.0) * 255);
            Gfx.rect(c, (int) (f.x - cam - f.r), (int) (f.y - f.r), f.r * 2, f.r * 2, (a << 24) | (f.c & 0xFFFFFF));
        }
        drawPlayer(c);
    }

    private void drawPlat(DrawContext c, Plat p) {
        double k = Math.min(1, (t - p.born) / 18.0);
        var m = c.getMatrices();
        if (k < 1) {
            double e = 1 - Math.pow(1 - k, 3);
            double cx = p.x - cam + p.w / 2;
            m.pushMatrix();
            m.translate((float) cx, (float) p.y);
            m.scale((float) e, (float) e);
            m.translate((float) -cx, (float) -p.y);
        }
        int X = (int) (p.x - cam), Y = (int) p.y, w = (int) p.w;
        // schwebende Insel: Erde und Stein, stufenförmig
        int inset1 = (int) (w * .12), inset2 = (int) (w * .28), inset3 = (int) (w * .42);
        Gfx.rect(c, X + inset1, Y + 24, w - 2 * inset1, 14, 0xFF7A4F2C);
        Gfx.rect(c, X + inset2, Y + 38, w - 2 * inset2, 12, 0xFF6E6E6E);
        Gfx.rect(c, X + inset3, Y + 50, Math.max(6, w - 2 * inset3), 8, 0xFF5A5A5A);
        // Grasblock-Reihe
        Gfx.rect(c, X, Y, w, 24, 0xFF8B5A2B);
        int top = p.hit ? 0xFF5FC24A : 0xFF7FD860;
        Gfx.rect(c, X, Y, w, 7, top);
        long s = (long) (p.seed * 100000);
        for (int i = 4; i < w - 4; i += 8) {
            int h = (int) ((s >> (i % 13)) & 3) + 2;
            Gfx.rect(c, X + i, Y + 7, 4, h, top);
            Gfx.rect(c, X + i + 2, Y + 13 + (int) ((s >> (i % 7)) & 5), 3, 3, 0xFF6B4320);
            Gfx.rect(c, X + i + 5, Y + 18, 2, 2, 0xFF9C6B3C);
        }
        for (int i = 24; i < w; i += 24) Gfx.rect(c, X + i, Y + 7, 1, 17, 0x30000000);
        if (p.item != null) drawItemPick(c, p.item, X + w / 2, (int) (Y - 38 + Math.sin(t / 14.0 + p.seed * 6) * 4));
        else if (!p.hit) {
            int fy = (int) (Y - 14 + Math.sin(t / 12.0 + p.seed * 6) * 3);
            Gfx.item(c, Items.GOLD_NUGGET, X + w / 2 - 17, fy - 20, 34);
        }
        if (k < 1) m.popMatrix();
    }

    private void drawItemPick(DrawContext c, String it, int cx, int cy) {
        int pulse = (int) (Math.sin(t / 8.0) * 2);
        Gfx.rect(c, cx - 22 - pulse, cy - 22 - pulse, 44 + 2 * pulse, 44 + 2 * pulse, 0x55FFFFFF);
        Gfx.rect(c, cx - 18, cy - 18, 36, 36, it.equals("rocket") ? 0xFFFF8A57 : 0xFF1D5FA8);
        Gfx.item(c, it.equals("rocket") ? Items.FIREWORK_ROCKET : Items.SUGAR, cx - 14, cy - 14, 28);
    }

    private void drawPlayer(DrawContext c) {
        if (rocket != null) {
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate((float) (px - cam + pw / 2 - 30), (float) (py + ph - 6));
            m.rotate((float) (Math.PI / 4));
            Gfx.item(c, Items.FIREWORK_ROCKET, -24, -24, 48);
            m.popMatrix();
        }
        double s = squash;
        int w = (int) (pw * (1 + s)), h = (int) (ph * (1 - s));
        int run = on != null && Math.abs(pvx) > .5 ? (int) (Math.sin(t / 3.0) * 5) : 0;
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate((float) (px - cam + pw / 2), (float) (py + ph));
        drawChar(c, PhoneConfig.get().jrChar, w, h, face, run, t);
        m.popMatrix();
    }

    static int rainbow(int tt, int off) {
        float hue = ((tt * 2 + off) % 360) / 360f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, .8f, .95f) & 0xFFFFFF;
    }

    /** Ein Charakter, Ursprung unten in der Mitte, im Klötzchen-Stil. */
    static void drawChar(DrawContext c, int i, int w, int h, int face, int run, int tt) {
        Ch ch = CH[Math.max(0, Math.min(CH.length - 1, i))];
        String a = ch.a;
        int L = -w / 2, R = w / 2, T = -h;
        int body = ch.b == RAINBOW ? rainbow(tt, 0) : ch.b;
        int sc = ch.s == RAINBOW ? rainbow(tt, 120) : ch.s;
        int skin = 0xFFFFD9B3, eye = 0xFF2B3A67;
        // Beine
        Gfx.rect(c, L + 6 + (int) (run * .6), -8, 9, 8, 0xFF2B3A67);
        Gfx.rect(c, R - 15 - (int) (run * .6), -8, 9, 8, 0xFF2B3A67);
        // hinter dem Kopf
        switch (a) {
            case "bunny" -> { Gfx.rect(c, -11, T - 20, 7, 22, body); Gfx.rect(c, 4, T - 20, 7, 22, body); Gfx.rect(c, -9, T - 17, 3, 15, 0xFFFFB3D1); Gfx.rect(c, 6, T - 17, 3, 15, 0xFFFFB3D1); }
            case "cat" -> { Gfx.rect(c, L + 1, T - 7, 10, 9, body); Gfx.rect(c, R - 11, T - 7, 10, 9, body); Gfx.rect(c, L + 4, T - 4, 4, 4, 0xFFFFB3D1); Gfx.rect(c, R - 8, T - 4, 4, 4, 0xFFFFB3D1); }
            case "horns" -> { Gfx.rect(c, L + 3, T - 6, 5, 7, 0xFFFFF3D6); Gfx.rect(c, L + 1, T - 11, 4, 5, 0xFFFFF3D6); Gfx.rect(c, R - 8, T - 6, 5, 7, 0xFFFFF3D6); Gfx.rect(c, R - 5, T - 11, 4, 5, 0xFFFFF3D6); }
            case "antenna" -> { Gfx.rect(c, face * 3 - 1, T - 13, 2, 14, 0xFF2B3A67); Gfx.rect(c, face * 3 - 4, T - 19, 8, 7, sc); }
            default -> {}
        }
        // Körper und Gesicht
        Gfx.rect(c, L, T, w, h - 6, body);
        Gfx.rect(c, L, T, w, 2, 0x30FFFFFF);
        if (a.equals("ninja")) Gfx.rect(c, L + 4, T + 11, w - 8, 12, skin);
        else Gfx.rect(c, L + 5, T + 7, w - 10, (int) (h * .42), skin);
        int ex = face * 4;
        Gfx.rect(c, ex - 7, T + 14, 4, 5, eye);
        if (a.equals("pirate")) {
            Gfx.rect(c, ex + 3, T + 13, 7, 7, 0xFF1B1F2A);
            Gfx.rect(c, L + 2, T + 10, w - 4, 2, 0xFF1B1F2A);
        } else Gfx.rect(c, ex + 4, T + 14, 4, 5, eye);
        if (a.equals("glasses")) {
            Gfx.outline(c, ex - 9, T + 12, 8, 9, 0xFF1B1F2A);
            Gfx.outline(c, ex + 2, T + 12, 8, 9, 0xFF1B1F2A);
            Gfx.rect(c, ex - 1, T + 15, 3, 1, 0xFF1B1F2A);
        }
        // Schal
        int scY = (int) (-h * .48);
        Gfx.rect(c, L, scY, w, 6, sc);
        int flutter = (int) (Math.sin(tt / 4.0) * 4);
        if (face > 0) Gfx.rect(c, L - 12, scY + 2 + flutter / 2, 12, 5, sc);
        else Gfx.rect(c, R, scY + 2 + flutter / 2, 12, 5, sc);
        // auf dem Kopf
        switch (a) {
            case "leaf" -> { Gfx.rect(c, 0, T - 5, 2, 6, 0xFF2E7D32); Gfx.rect(c, 2, T - 10, 10, 5, 0xFF2E7D32); }
            case "cap" -> { Gfx.rect(c, L + 1, T, w - 2, 9, sc); Gfx.rect(c, face > 0 ? 0 : L - 9, T + 6, R + 9, 4, sc); }
            case "bow" -> { Gfx.rect(c, R - 16, T - 6, 8, 12, 0xFFFF3D8B); Gfx.rect(c, R - 4, T - 6, 8, 12, 0xFFFF3D8B); Gfx.rect(c, R - 8, T - 2, 4, 5, 0xFFFF79AD); }
            case "beanie" -> { Gfx.rect(c, L, T - 2, w, 10, sc); Gfx.rect(c, L, T + 6, w, 4, 0xFFFFFFFF); Gfx.rect(c, -4, T - 10, 8, 8, 0xFFFFFFFF); }
            case "headband" -> { Gfx.rect(c, L, T + 5, w, 5, sc); Gfx.rect(c, face > 0 ? L - 10 : R, T + 4, 10, 4, sc); }
            case "flower" -> { int fx = R - 8, fy = T + 2; Gfx.rect(c, fx - 7, fy - 2, 14, 5, sc); Gfx.rect(c, fx - 2, fy - 7, 5, 14, sc); Gfx.rect(c, fx - 2, fy - 2, 5, 5, 0xFFFFCF3A); }
            case "ninja" -> { Gfx.rect(c, L, T + 5, w, 4, sc); Gfx.rect(c, face > 0 ? L - 12 : R, T + 4, 12, 4, sc); }
            case "pirate" -> { Gfx.rect(c, L - 2, T - 2, w + 4, 9, sc); Gfx.rect(c, L + 4, T - 8, w - 8, 6, sc); Gfx.rect(c, -2, T - 4, 4, 4, 0xFFFFFFFF); }
            case "halo" -> { Gfx.outline(c, -12, T - 13, 24, 6, 0xFFFFD23A); Gfx.outline(c, -11, T - 12, 22, 4, 0xFFFFD23A); }
            case "mohawk" -> { for (int k = -2; k <= 2; k++) Gfx.rect(c, k * 5 - 2, T - 11 + Math.abs(k) * 2, 4, 14 - Math.abs(k) * 2, sc); }
            case "tophat" -> { Gfx.rect(c, -11, T - 18, 22, 20, 0xFF1B1F2A); Gfx.rect(c, -17, T, 34, 4, 0xFF1B1F2A); Gfx.rect(c, -11, T - 5, 22, 4, sc); }
            case "crown" -> {
                Gfx.rect(c, -12, T - 4, 24, 7, 0xFFFFD23A);
                Gfx.rect(c, -12, T - 10, 5, 6, 0xFFFFD23A);
                Gfx.rect(c, -2, T - 13, 5, 9, 0xFFFFD23A);
                Gfx.rect(c, 8, T - 10, 5, 6, 0xFFFFD23A);
                Gfx.rect(c, -2, T - 2, 4, 4, 0xFFE2453C);
            }
            case "helmet" -> {
                Gfx.rect(c, L - 6, T - 6, w + 12, h / 2 + 10, 0x55AAD7FF);
                Gfx.outline(c, L - 6, T - 6, w + 12, h / 2 + 10, 0xFFB8C4D6);
                Gfx.rect(c, L - 2, T - 2, 4, 4, 0xCCFFFFFF);
            }
            default -> {}
        }
    }

    // ---------------- HUD & Menüs (in Bildschirm-Pixeln) ----------------

    private void hud(DrawContext c, int mx, int my) {
        int sw = w();
        Gfx.round(c, 3, 3, 14, 14, 3, 0xE6FFFFFF);
        Gfx.pix(c, Gfx.BACK, 7, 6, 1, 0xFF1D5FA8);
        Gfx.round(c, 20, 3, 62, 22, 4, 0xE6FFFFFF);
        Gfx.text(c, Lang.f("Münzen: %s", score), 24, 5, 0xFF1D5FA8);
        Gfx.small(c, lvl.name, 24, 16, 0xFF5A86B8);
        if (speedT > 0) {
            Gfx.round(c, 20, 27, 62, 10, 3, 0xE6FFFFFF);
            Gfx.small(c, "Turbo", 23, 29, 0xFF1D5FA8);
            Gfx.rect(c, 46, 30, 33, 4, 0xFFD7E8F7);
            Gfx.rect(c, 46, 30, 33 * speedT / BOOST, 4, 0xFFFFB800);
        }
        // Shop und Einstellungen
        iconButton(c, sw - 36, 3, Gfx.BAG, mx, my);
        iconButton(c, sw - 18, 3, Gfx.GEAR, mx, my);
        if (toast != null) {
            int a = (int) (Math.min(1, toastT / 20.0) * 255);
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(sw / 2f, 26);
            m.scale(2, 2);
            Gfx.centerShadow(c, toast, 0, 0, (a << 24) | 0xFFE066);
            m.popMatrix();
        }
    }

    private void iconButton(DrawContext c, int x, int y, String[] icon, int mx, int my) {
        boolean hover = Gfx.in(mx, my, x, y, 15, 15);
        Gfx.round(c, x, y, 15, 15, 4, hover ? 0xFFFFFFFF : 0xE6FFFFFF);
        Gfx.pix(c, icon, x + 4, y + 4, 1, 0xFF1D5FA8);
    }

    private void dim(DrawContext c) {
        Gfx.rect(c, 0, 0, w(), h(), 0x7314325A);
    }

    private boolean button(DrawContext c, int x, int y, int w, int h, String text, boolean on, int mx, int my) {
        boolean hover = Gfx.in(mx, my, x, y, w, h);
        int bg = on ? 0xFF1D5FA8 : 0xFFFFCF3A, sh = on ? 0xFF0D3A6E : 0xFFD99A00, fg = on ? 0xFFFFFFFF : 0xFF5A3500;
        Gfx.round(c, x, y + 2, w, h, 5, sh);
        Gfx.round(c, x, y, w, h, 5, hover ? Gfx.lighter(bg, .15f) : bg);
        Gfx.center(c, text, x + w / 2, y + (h - 8) / 2, fg);
        return hover;
    }

    private void levelButtons(DrawContext c, int y, boolean sub, int mx, int my) {
        int bw = sub ? 70 : 54, gap = 5, total = 3 * bw + 2 * gap, x = (w() - total) / 2;
        for (int i = 0; i < 3; i++) {
            Level l = LEVELS[i];
            int bx = x + i * (bw + gap);
            boolean onl = l == lvl;
            boolean hover = Gfx.in(mx, my, bx, y, bw, sub ? 30 : 16);
            int bg = onl ? 0xFF1D5FA8 : 0xFFFFFFFF;
            Gfx.round(c, bx, y + 2, bw, sub ? 30 : 16, 5, 0x33000000);
            Gfx.round(c, bx, y, bw, sub ? 30 : 16, 5, hover && !onl ? 0xFFEAF2FC : bg);
            Gfx.center(c, l.name, bx + bw / 2, y + (sub ? 5 : 4), onl ? 0xFFFFFFFF : 0xFF1D5FA8);
            if (sub) {
                var lines = Gfx.wrap(l.sub, (int) ((bw - 4) / .6f));
                for (int k = 0; k < Math.min(2, lines.size()); k++) {
                    var m = c.getMatrices();
                    m.pushMatrix();
                    int lw = Gfx.font().getWidth(lines.get(k));
                    m.translate(bx + bw / 2f - lw * .3f, y + 15 + k * 6);
                    m.scale(.6f, .6f);
                    c.drawText(Gfx.font(), lines.get(k), 0, 0, onl ? 0xD0FFFFFF : 0xC01D5FA8, false);
                    m.popMatrix();
                }
            }
        }
    }

    private int levelAt(double x, double y, int top, boolean sub) {
        int bw = sub ? 70 : 54, gap = 5, total = 3 * bw + 2 * gap, left = (w() - total) / 2;
        if (y < top || y > top + (sub ? 30 : 16)) return -1;
        for (int i = 0; i < 3; i++) if (x >= left + i * (bw + gap) && x < left + i * (bw + gap) + bw) return i;
        return -1;
    }

    private void startMenu(DrawContext c, int mx, int my) {
        dim(c);
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(w() / 2f, 36);
        m.scale(1.5f, 1.5f);
        Gfx.centerShadow(c, "Wähle die Schwierigkeit", 0, 0, 0xFFFFFFFF);
        m.popMatrix();
        levelButtons(c, 58, true, mx, my);
        Gfx.smallCenter(c, "Laufen: A/D oder Pfeile   Springen: Leertaste/W", w() / 2, 104, 0xFFFFFFFF);
    }

    private void overMenu(DrawContext c, int mx, int my) {
        dim(c);
        int cx = w() / 2;
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(cx, 18);
        m.scale(2.4f, 2.4f);
        Gfx.center(c, "Game Over", 1, 1, 0xFFE2453C);
        Gfx.center(c, "Game Over", 0, 0, 0xFFFFFFFF);
        m.popMatrix();
        Gfx.centerShadow(c, Lang.f("Münzen: %s    Rekord (%s): %s", score, Lang.t(lvl.name), best), cx, 44, 0xFFFFFFFF);
        Gfx.smallCenter(c, Lang.f("Kontostand: %s Münzen - kauf damit Charaktere im Shop!", PhoneConfig.get().jrWallet), cx, 55, 0xFFE8F2FF);
        button(c, cx - 36, 64, 72, 16, "Neustart", false, mx, my);
        Gfx.smallCenter(c, "Schwierigkeit für die nächste Runde:", cx, 88, 0xFFFFFFFF);
        levelButtons(c, 97, false, mx, my);
    }

    private void card(DrawContext c, int x, int y, int w, int h) {
        dim(c);
        Gfx.round(c, x, y + 3, w, h, 8, 0x26000000);
        Gfx.round(c, x, y, w, h, 8, 0xFFFFFFFF);
    }

    private static final int CW = 34, CHh = 44;

    /** Zeichnet Charakter-Karten; shop=true zeigt alle mit Preisen, sonst nur gekaufte. */
    private void chars(DrawContext c, List<Integer> list, int page, int perRow, int rows, int x0, int y0, boolean shop, int mx, int my) {
        PhoneConfig cfg = PhoneConfig.get();
        int per = perRow * rows;
        for (int k = 0; k < per; k++) {
            int idx = page * per + k;
            if (idx >= list.size()) break;
            int i = list.get(idx);
            int x = x0 + (k % perRow) * (CW + 2), y = y0 + (k / perRow) * (CHh + 2);
            boolean sel = i == cfg.jrChar;
            Gfx.round(c, x, y, CW, CHh, 4, sel ? 0xFF1D5FA8 : 0xFFE3EEFA);
            Gfx.round(c, x + 1, y + 1, CW - 2, CHh - 2, 3, sel ? 0xFFE3EFFD : 0xFFF5F9FF);
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(x + CW / 2f, y + 23);
            m.scale(.42f, .42f);
            drawChar(c, i, 34, 44, 1, 0, t);
            m.popMatrix();
            String name = Lang.t(CH[i].n);
            var mm = c.getMatrices();
            mm.pushMatrix();
            int nw = Gfx.width(name);
            float ns = Math.min(.6f, (CW - 3f) / nw);
            mm.translate(x + CW / 2f - nw * ns / 2f, y + 25);
            mm.scale(ns, ns);
            c.drawText(Gfx.font(), name, 0, 0, 0xFF16365C, false);
            mm.popMatrix();
            boolean owned = cfg.jrOwned.contains(i);
            String label;
            int bg, fg;
            if (sel) { label = "Gewählt"; bg = 0xFFDFE9F5; fg = 0xFF1D5FA8; }
            else if (owned) { label = "Wählen"; bg = 0xFF1D5FA8; fg = 0xFFFFFFFF; }
            else if (cfg.jrWallet < CH[i].p) { label = CH[i].p + ""; bg = 0xFFE7EAF0; fg = 0xFF7A8699; }
            else { label = CH[i].p + ""; bg = 0xFFFFCF3A; fg = 0xFF5A3500; }
            boolean hover = Gfx.in(mx, my, x + 2, y + 32, CW - 4, 10);
            Gfx.round(c, x + 2, y + 32, CW - 4, 10, 3, hover && !sel ? Gfx.lighter(bg, .15f) : bg);
            if (!owned) {
                Gfx.item(c, Items.GOLD_NUGGET, x + 3, y + 32, 9);
                Gfx.small(c, label, x + 13, y + 34, fg);
            } else Gfx.smallCenter(c, label, x + CW / 2, y + 34, fg);
        }
        int pages = (list.size() + per - 1) / per;
        if (pages > 1) {
            int py = y0 + rows * (CHh + 2) + 1;
            int cx = x0 + (perRow * (CW + 2)) / 2;
            Gfx.smallCenter(c, Lang.f("Seite %s/%s", page + 1, pages), cx, py + 2, 0xFF5A7393);
            Gfx.round(c, cx - 50, py, 16, 10, 3, page > 0 ? 0xFF1D5FA8 : 0xFFDFE9F5);
            Gfx.smallCenter(c, "<", cx - 42, py + 2, 0xFFFFFFFF);
            Gfx.round(c, cx + 34, py, 16, 10, 3, page < pages - 1 ? 0xFF1D5FA8 : 0xFFDFE9F5);
            Gfx.smallCenter(c, ">", cx + 42, py + 2, 0xFFFFFFFF);
        }
    }

    /** Klick auf Charakter-Karten: kaufen oder auswählen. Gibt true zurück, wenn etwas getroffen wurde. */
    private boolean charsClick(double mx, double my, List<Integer> list, int page, int perRow, int rows, int x0, int y0, boolean shop) {
        PhoneConfig cfg = PhoneConfig.get();
        int per = perRow * rows;
        for (int k = 0; k < per; k++) {
            int idx = page * per + k;
            if (idx >= list.size()) break;
            int i = list.get(idx);
            int x = x0 + (k % perRow) * (CW + 2), y = y0 + (k / perRow) * (CHh + 2);
            if (!Gfx.in(mx, my, x, y, CW, CHh)) continue;
            if (i == cfg.jrChar) return true;
            if (!cfg.jrOwned.contains(i)) {
                if (cfg.jrWallet < CH[i].p) return true;
                cfg.jrWallet -= CH[i].p;
                cfg.jrOwned.add(i);
                sfx(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.2f, .6f);
            } else sfx(SoundEvents.UI_BUTTON_CLICK.value(), 1f, .5f);
            cfg.jrChar = i;
            cfg.save();
            return true;
        }
        return false;
    }

    private int pagerClick(double mx, double my, List<Integer> list, int page, int perRow, int rows, int x0, int y0) {
        int per = perRow * rows;
        int pages = (list.size() + per - 1) / per;
        int py = y0 + rows * (CHh + 2) + 1;
        int cx = x0 + (perRow * (CW + 2)) / 2;
        if (Gfx.in(mx, my, cx - 50, py, 16, 10) && page > 0) return page - 1;
        if (Gfx.in(mx, my, cx + 34, py, 16, 10) && page < pages - 1) return page + 1;
        return page;
    }

    private List<Integer> ownedList() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < CH.length; i++) if (PhoneConfig.get().jrOwned.contains(i)) l.add(i);
        return l;
    }

    private List<Integer> allList() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < CH.length; i++) l.add(i);
        return l;
    }

    private static final int PX = 6, PY = 3, PWD = 224, PHT = 126;

    private void settingsMenu(DrawContext c, int mx, int my) {
        card(c, PX, PY, PWD, PHT);
        Gfx.text(c, "Einstellungen", PX + 8, PY + 6, 0xFF16365C);
        closeX(c, mx, my);
        PhoneConfig cfg = PhoneConfig.get();
        volume(c, "Musik", cfg.jrMusic, PY + 20, mx, my);
        volume(c, "Effekte", cfg.jrSfx, PY + 33, mx, my);
        Gfx.small(c, "Charakter", PX + 8, PY + 47, 0xFF16365C);
        chars(c, ownedList(), setPage, 6, 1, PX + 4, PY + 55, false, mx, my);
        button(c, PX + 8, PY + PHT - 18, 60, 13, "Zum Shop", false, mx, my);
        button(c, PX + PWD - 58, PY + PHT - 18, 50, 13, "Fertig", true, mx, my);
    }

    private void volume(DrawContext c, String name, int v, int y, int mx, int my) {
        Gfx.small(c, name, PX + 8, y + 2, 0xFF16365C);
        Gfx.round(c, PX + 46, y, 12, 10, 3, Gfx.in(mx, my, PX + 46, y, 12, 10) ? 0xFFCFE0F5 : 0xFFEEF3FA);
        Gfx.smallCenter(c, "-", PX + 52, y + 2, 0xFF1D5FA8);
        Gfx.rect(c, PX + 62, y + 3, 120, 4, 0xFFDFE9F5);
        Gfx.rect(c, PX + 62, y + 3, 120 * v / 100, 4, 0xFF1D5FA8);
        Gfx.rect(c, PX + 62 + 120 * v / 100 - 2, y + 1, 4, 8, 0xFF1D5FA8);
        Gfx.round(c, PX + 186, y, 12, 10, 3, Gfx.in(mx, my, PX + 186, y, 12, 10) ? 0xFFCFE0F5 : 0xFFEEF3FA);
        Gfx.smallCenter(c, "+", PX + 192, y + 2, 0xFF1D5FA8);
        Gfx.small(c, v + "%", PX + 202, y + 2, 0xFF16365C);
    }

    private void closeX(DrawContext c, int mx, int my) {
        int x = PX + PWD - 16, y = PY + 4;
        Gfx.round(c, x, y, 12, 12, 3, Gfx.in(mx, my, x, y, 12, 12) ? 0xFFCFE0F5 : 0xFFEEF3FA);
        Gfx.center(c, "x", x + 6, y + 2, 0xFF1D5FA8);
    }

    private void shopMenu(DrawContext c, int mx, int my) {
        card(c, PX, PY, PWD, PHT);
        Gfx.text(c, "Shop", PX + 8, PY + 6, 0xFF16365C);
        Gfx.item(c, Items.GOLD_NUGGET, PX + 40, PY + 4, 11);
        Gfx.text(c, PhoneConfig.get().jrWallet + "", PX + 52, PY + 6, 0xFF16365C);
        closeX(c, mx, my);
        chars(c, allList(), shopPage, 6, 2, PX + 4, PY + 18, true, mx, my);
    }

    // ---------------- Eingaben ----------------

    @Override
    public boolean click(double x, double y, int button) {
        int sw = w();
        if (menu == 1) {
            PhoneConfig cfg = PhoneConfig.get();
            if (Gfx.in(x, y, PX + PWD - 16, PY + 4, 12, 12) || Gfx.in(x, y, PX + PWD - 58, PY + PHT - 18, 50, 13)) { closeMenu(); return true; }
            if (Gfx.in(x, y, PX + 8, PY + PHT - 18, 60, 13)) { menu = 2; return true; }
            int[] ys = {PY + 20, PY + 33};
            for (int k = 0; k < 2; k++) {
                int d = Gfx.in(x, y, PX + 46, ys[k], 12, 10) ? -10 : Gfx.in(x, y, PX + 186, ys[k], 12, 10) ? 10 : 0;
                if (Gfx.in(x, y, PX + 60, ys[k] - 1, 124, 12)) {
                    int v = (int) Math.round(Math.max(0, Math.min(100, (x - PX - 62) / 120.0 * 100)) / 5.0) * 5;
                    if (k == 0) cfg.jrMusic = v; else cfg.jrSfx = v;
                    cfg.save();
                    if (k == 1) sfx(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.5f, .6f);
                    return true;
                }
                if (d != 0) {
                    if (k == 0) cfg.jrMusic = Math.max(0, Math.min(100, cfg.jrMusic + d));
                    else cfg.jrSfx = Math.max(0, Math.min(100, cfg.jrSfx + d));
                    cfg.save();
                    if (k == 1) sfx(SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), 1.5f, .6f);
                    return true;
                }
            }
            List<Integer> l = ownedList();
            if (charsClick(x, y, l, setPage, 6, 1, PX + 4, PY + 55, false)) return true;
            setPage = pagerClick(x, y, l, setPage, 6, 1, PX + 4, PY + 55);
            return true;
        }
        if (menu == 2) {
            if (Gfx.in(x, y, PX + PWD - 16, PY + 4, 12, 12)) { closeMenu(); return true; }
            List<Integer> l = allList();
            if (charsClick(x, y, l, shopPage, 6, 2, PX + 4, PY + 18, true)) return true;
            shopPage = pagerClick(x, y, l, shopPage, 6, 2, PX + 4, PY + 18);
            if (!Gfx.in(x, y, PX, PY, PWD, PHT)) closeMenu();
            return true;
        }
        if (Gfx.in(x, y, 2, 2, 16, 16)) { phone.goHome(); return true; }
        if (Gfx.in(x, y, sw - 37, 2, 17, 17)) { menu = 2; kl = kr = false; return true; }
        if (Gfx.in(x, y, sw - 19, 2, 17, 17)) { menu = 1; kl = kr = false; return true; }
        if (!started) {
            int i = levelAt(x, y, 58, true);
            if (i >= 0) { pickLevel(LEVELS[i]); reset(); started = true; }
            return true;
        }
        if (dead) {
            int cx = sw / 2;
            if (Gfx.in(x, y, cx - 36, 64, 72, 18)) { reset(); return true; }
            int i = levelAt(x, y, 97, false);
            if (i >= 0) pickLevel(LEVELS[i]);
            return true;
        }
        // Klick im Spiel = springen
        kj = true;
        return true;
    }

    private void closeMenu() {
        menu = 0;
        PhoneConfig.get().save();
        prevNanos = System.nanoTime();
        acc = 0;
    }

    @Override
    public boolean key(int key, int mods) {
        if (menu != 0) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { closeMenu(); return true; }
            return false;
        }
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> { kl = true; return true; }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> { kr = true; return true; }
            case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
                if (dead && key == GLFW.GLFW_KEY_SPACE) { reset(); return true; }
                if (!started) {
                    if (key == GLFW.GLFW_KEY_SPACE) { reset(); started = true; }
                    return true;
                }
                if (!jumpHeld) kj = true;
                jumpHeld = true;
                return true;
            }
            default -> { return false; }
        }
    }

    @Override
    public boolean keyUp(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> kl = false;
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> kr = false;
            case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> jumpHeld = false;
            default -> { return false; }
        }
        return true;
    }

    @Override
    public boolean back() {
        if (menu != 0) {
            closeMenu();
            return true;
        }
        return false;
    }
}
