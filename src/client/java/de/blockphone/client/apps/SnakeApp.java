package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.PhoneConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Snake im Minecraft-Stil: Die Schlange frisst Äpfel auf einer Graswiese. */
public class SnakeApp extends App {
    private static final int COLS = 23, ROWS = 12, CELL = 10;
    private final Deque<int[]> snake = new ArrayDeque<>();
    private int dx = 1, dy = 0, ndx = 1, ndy = 0;
    private int ax, ay;
    private int score;
    private boolean running, dead, golden;
    private long lastStep;
    private final Random rnd = new Random();

    @Override
    public boolean landscape() {
        return true;
    }

    @Override
    public boolean statusBar() {
        return false;
    }

    @Override
    public void close() {
        running = false;
    }

    private void reset() {
        snake.clear();
        for (int i = 0; i < 4; i++) snake.addLast(new int[]{6 - i, ROWS / 2});
        dx = ndx = 1;
        dy = ndy = 0;
        score = 0;
        dead = false;
        running = true;
        apple();
        lastStep = System.currentTimeMillis();
    }

    private void apple() {
        while (true) {
            ax = rnd.nextInt(COLS);
            ay = rnd.nextInt(ROWS);
            boolean free = true;
            for (int[] s : snake) if (s[0] == ax && s[1] == ay) { free = false; break; }
            if (free) break;
        }
        golden = rnd.nextInt(8) == 0;
    }

    private long stepMs() {
        return Math.max(60, 150 - score * 3L);
    }

    private void step() {
        dx = ndx;
        dy = ndy;
        int[] head = snake.peekFirst();
        int nx = head[0] + dx, ny = head[1] + dy;
        boolean hit = nx < 0 || ny < 0 || nx >= COLS || ny >= ROWS;
        boolean eat = nx == ax && ny == ay;
        if (!hit) {
            int i = 0, len = snake.size();
            for (int[] s : snake) {
                if (i++ == len - 1 && !eat) break; // Schwanz bewegt sich weg
                if (s[0] == nx && s[1] == ny) { hit = true; break; }
            }
        }
        if (hit) {
            dead = true;
            running = false;
            PhoneConfig cfg = PhoneConfig.get();
            if (score > cfg.snakeBest) { cfg.snakeBest = score; cfg.save(); }
            sound(SoundEvents.ENTITY_PLAYER_HURT, 1f);
            return;
        }
        snake.addFirst(new int[]{nx, ny});
        if (eat) {
            score += golden ? 3 : 1;
            sound(golden ? SoundEvents.ENTITY_PLAYER_LEVELUP : SoundEvents.ENTITY_GENERIC_EAT.value(), 1.2f);
            if (golden) for (int k = 0; k < 2; k++) snake.addLast(snake.peekLast().clone());
            apple();
        } else {
            snake.removeLast();
        }
    }

    private void sound(net.minecraft.sound.SoundEvent s, float pitch) {
        mc.getSoundManager().play(PositionedSoundInstance.ui(s, pitch, 0.4f));
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int w = w(), h = h();
        long now = System.currentTimeMillis();
        if (running) {
            while (now - lastStep >= stepMs() && running) {
                lastStep += stepMs();
                step();
            }
        }
        Gfx.rect(c, 0, 0, w, h, 0xFF3B2A1A);
        int ox = (w - COLS * CELL) / 2, oy = h - ROWS * CELL - 3;
        // Gras im Schachbrett
        for (int y = 0; y < ROWS; y++)
            for (int x = 0; x < COLS; x++)
                Gfx.rect(c, ox + x * CELL, oy + y * CELL, CELL, CELL, (x + y) % 2 == 0 ? 0xFF6AAF3D : 0xFF5E9F35);
        // Apfel
        Gfx.item(c, golden ? Items.GOLDEN_APPLE : Items.APPLE, ox + ax * CELL - 1, oy + ay * CELL - 1, 12);
        // Schlange
        int i = 0;
        for (int[] s : snake) {
            int x = ox + s[0] * CELL, y = oy + s[1] * CELL;
            int col = i == 0 ? 0xFF2E7D32 : (i % 2 == 0 ? 0xFF43A047 : 0xFF388E3C);
            Gfx.rect(c, x, y, CELL, CELL, col);
            Gfx.rect(c, x, y, CELL, 1, 0x30FFFFFF);
            Gfx.rect(c, x, y + CELL - 1, CELL, 1, 0x30000000);
            if (i == 0) {
                int ex1 = x + 2 + Math.max(0, dx) * 4, ey1 = y + 2 + Math.max(0, dy) * 4;
                int ex2 = dx != 0 ? ex1 : ex1 + 4, ey2 = dy != 0 ? ey1 : ey1 + 4;
                if (dx != 0) { ey1 = y + 2; ey2 = y + 6; }
                Gfx.rect(c, ex1, ey1, 2, 2, 0xFFFFFFFF);
                Gfx.rect(c, ex2, ey2, 2, 2, 0xFFFFFFFF);
            }
            i++;
        }
        // Kopfzeile
        Gfx.pix(c, Gfx.BACK, 4, 2, 1, 0xFFFFFFFF);
        Gfx.text(c, "Snake", 14, 1, 0xFFFFFFFF);
        Gfx.right(c, Lang.f("Punkte: %s   Rekord: %s", score, PhoneConfig.get().snakeBest), w - 4, 1, 0xFFFFE27A);

        if (!running) {
            Gfx.rect(c, 0, 0, w, h, 0x90000000);
            if (dead) {
                c.getMatrices().pushMatrix();
                c.getMatrices().translate(w / 2f, 30);
                c.getMatrices().scale(2, 2);
                Gfx.centerShadow(c, "Game Over", 0, 0, 0xFFFF5A4A);
                c.getMatrices().popMatrix();
                Gfx.centerShadow(c, Lang.f("Punkte: %s", score), w / 2, 56, 0xFFFFFFFF);
            } else {
                c.getMatrices().pushMatrix();
                c.getMatrices().translate(w / 2f, 26);
                c.getMatrices().scale(2, 2);
                Gfx.centerShadow(c, "Snake", 0, 0, 0xFF7CFC6A);
                c.getMatrices().popMatrix();
                Gfx.item(c, Items.APPLE, w / 2 - 8, 50, 16);
            }
            boolean hover = Gfx.in(mx, my, w / 2 - 40, 74, 80, 18);
            Gfx.round(c, w / 2 - 40, 74, 80, 18, 4, hover ? 0xFF5FD35A : 0xFF43A047);
            Gfx.center(c, dead ? "Nochmal" : "Start", w / 2, 79, 0xFFFFFFFF);
            Gfx.smallCenter(c, "Steuern: Pfeiltasten oder WASD", w / 2, 100, 0xFFDDDDDD);
            Gfx.smallCenter(c, "Goldene Äpfel geben 3 Punkte", w / 2, 108, 0xFFFFD54F);
        }
    }

    @Override
    public boolean click(double x, double y, int button) {
        if (y < 12 && x < 40) { phone.goHome(); return true; }
        if (!running) reset();
        return true;
    }

    @Override
    public boolean key(int key, int mods) {
        if (!running && (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER)) { reset(); return true; }
        if ((key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) && dy == 0) { ndx = 0; ndy = -1; return true; }
        if ((key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) && dy == 0) { ndx = 0; ndy = 1; return true; }
        if ((key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_A) && dx == 0) { ndx = -1; ndy = 0; return true; }
        if ((key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) && dx == 0) { ndx = 1; ndy = 0; return true; }
        return false;
    }
}
