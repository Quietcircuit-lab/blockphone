package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.PhoneScreen.AppId;
import de.blockphone.client.PhoneState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.time.LocalDate;
import java.time.LocalTime;

/** Startbildschirm mit Minecraft-Hintergrund und App-Symbolen. */
public class HomeApp extends App {
    record Icon(AppId id, String name, Item item, int bg, int bg2) {}

    static final Icon[] ICONS = {
            new Icon(AppId.PHONE, "Blockruf", Items.BELL, 0xFF34C759, 0xFF1F9D3F),
            new Icon(AppId.SMS, "Pixel-SMS", Items.WRITABLE_BOOK, 0xFF2D8CF0, 0xFF1C5FB8),
            new Icon(AppId.CRAFTTOK, "Crafttok", Items.MUSIC_DISC_CAT, 0xFF151515, 0xFF2A2A2A),
            new Icon(AppId.MINEGRAM, "Minegram", Items.PAINTING, 0xFFD6366F, 0xFFF59E3B),
            new Icon(AppId.SNAKE, "Snake", Items.SLIME_BALL, 0xFF3E8E2F, 0xFF2A6420),
            new Icon(AppId.JUMPRUN, "Jump and Run", Items.RABBIT_FOOT, 0xFF4FA8F0, 0xFF2F7FD0),
            new Icon(AppId.SETTINGS, "Einstellungen", Items.COMPARATOR, 0xFF8E8E93, 0xFF5E5E63),
    };

    static final String[] DAYS = {"Mo.", "Di.", "Mi.", "Do.", "Fr.", "Sa.", "So."};
    static final String[] MONTHS = {"Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember"};

    private static final int COLS = 3, CELL_W = 40, CELL_H = 46, TOP = 68;

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int w = w(), h = h();
        // Himmel, Sonne, Wolken, Grasboden
        Gfx.grad(c, 0, 0, w, h, 0xFF4F8FE6, 0xFFA9D6FF);
        Gfx.rect(c, w - 22, 54, 10, 10, 0xFFFFF4B0);
        Gfx.rect(c, w - 24, 52, 14, 14, 0x40FFF4B0);
        long t = System.currentTimeMillis() / 120;
        for (int i = 0; i < 4; i++) {
            int cx = (int) ((i * 53 + t) % (w + 60)) - 40;
            int cy = 8 + (i * 13) % 14;
            Gfx.rect(c, cx, cy, 28, 6, 0xDDFFFFFF);
            Gfx.rect(c, cx + 6, cy - 4, 14, 4, 0xDDFFFFFF);
        }
        int gy = h - 30;
        for (int x = 0; x < w; x += 8) {
            Gfx.rect(c, x, gy, 8, 30, 0xFF8B5A2B);
            Gfx.rect(c, x, gy, 8, 4, 0xFF5DA130);
            Gfx.rect(c, x + ((x / 8) % 3) * 2, gy + 4, 2, 2, 0xFF5DA130);
            Gfx.rect(c, x + 3, gy + 12 + (x / 8 % 2) * 6, 2, 2, 0xFF6B4320);
            Gfx.rect(c, x + 5, gy + 20, 2, 2, 0xFF9C6B3C);
        }
        // Uhr und Datum
        LocalTime time = LocalTime.now();
        LocalDate d = LocalDate.now();
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(w / 2f, 18);
        m.scale(2.4f, 2.4f);
        String clock = String.format("%02d:%02d", time.getHour(), time.getMinute());
        Gfx.centerShadow(c, clock, 0, 0, 0xFFFFFFFF);
        m.popMatrix();
        Gfx.centerShadow(c, Lang.f("%s, %s. %s", Lang.t(DAYS[d.getDayOfWeek().getValue() - 1]), d.getDayOfMonth(), Lang.t(MONTHS[d.getMonthValue() - 1])), w / 2, 43, 0xFFFFFFFF);

        // App-Symbole
        int left = (w - COLS * CELL_W) / 2;
        for (int i = 0; i < ICONS.length; i++) {
            Icon ic = ICONS[i];
            int x = left + (i % COLS) * CELL_W + (CELL_W - 30) / 2;
            int y = TOP + (i / COLS) * CELL_H;
            boolean hover = Gfx.in(mx, my, x, y, 30, 30);
            Gfx.round(c, x, y + 1, 30, 30, 7, 0x40000000);
            Gfx.round(c, x, y, 30, 30, 7, ic.bg2);
            Gfx.round(c, x, y, 30, 27, 7, ic.bg);
            if (hover) Gfx.round(c, x, y, 30, 30, 7, 0x30FFFFFF);
            Gfx.item(c, ic.item, x + 5, y + 5, 20);
            Gfx.smallCenter(c, Gfx.trim(ic.name, 52), x + 15, y + 33, 0xFFFFFFFF);
            int badge = badge(ic.id);
            if (badge > 0) {
                Gfx.circle(c, x + 29, y + 1, 5, 0xFFFF3B30);
                Gfx.smallCenter(c, badge > 9 ? "9+" : String.valueOf(badge), x + 29, y - 2, 0xFFFFFFFF);
            }
        }
        if (!PhoneState.serverHasMod()) {
            Gfx.round(c, 6, h - 54, w - 12, 20, 4, 0xC0000000);
            Gfx.smallCenter(c, "Server ohne BlockPhone:", w / 2, h - 51, 0xFFFFD166);
            Gfx.smallCenter(c, "Anrufe, SMS & Posts gehen nicht", w / 2, h - 43, 0xFFFFFFFF);
        }
    }

    private int badge(AppId id) {
        if (id == AppId.SMS) return PhoneState.totalUnread();
        if (id == AppId.PHONE) return PhoneState.missedCalls;
        return 0;
    }

    @Override
    public boolean click(double x, double y, int button) {
        int left = (w() - COLS * CELL_W) / 2;
        for (int i = 0; i < ICONS.length; i++) {
            int ix = left + (i % COLS) * CELL_W + (CELL_W - 30) / 2;
            int iy = TOP + (i / COLS) * CELL_H;
            if (Gfx.in(x, y, ix - 3, iy - 2, 36, 42)) {
                phone.open(ICONS[i].id);
                return true;
            }
        }
        return false;
    }
}
