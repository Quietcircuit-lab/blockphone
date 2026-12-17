package de.blockphone.client;

import de.blockphone.client.apps.*;
import de.blockphone.net.Payloads.CallState;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.util.EnumMap;
import java.util.Map;

/** Das Handy: Rahmen in der gewählten Farbe, Bildschirm mit der aktuellen App. */
public class PhoneScreen extends Screen {
    public enum AppId { HOME, PHONE, SMS, CRAFTTOK, MINEGRAM, SNAKE, JUMPRUN, SETTINGS }

    private static final Map<AppId, App> APPS = new EnumMap<>(AppId.class);
    private static AppId lastApp = AppId.HOME;

    public static App app(AppId id) {
        return APPS.computeIfAbsent(id, k -> switch (k) {
            case HOME -> new HomeApp();
            case PHONE -> new PhoneApp();
            case SMS -> new SmsApp();
            case CRAFTTOK -> new CraftTokApp();
            case MINEGRAM -> new MinegramApp();
            case SNAKE -> new SnakeApp();
            case JUMPRUN -> new JumpRunApp();
            case SETTINGS -> new SettingsApp();
        });
    }

    public static final int PW = 132, PH = 236; // Bildschirm hochkant

    private AppId current;
    private App app;
    private float scale = 1;
    private int ox, oy, bodyW, bodyH, sx, sy;

    public PhoneScreen() {
        this(null);
    }

    public PhoneScreen(AppId start) {
        super(Text.literal("BlockPhone"));
        if (start == null) {
            int s = PhoneState.callState;
            start = (s == CallState.INCOMING || s == CallState.OUTGOING || s == CallState.ACTIVE) ? AppId.PHONE : lastApp;
        }
        current = start;
    }

    @Override
    protected void init() {
        HeldPhone.setLocal(true);
        open(current);
    }

    public void open(AppId id) {
        if (app != null) app.close();
        current = id;
        lastApp = id;
        app = app(id);
        app.attach(this);
        app.open();
    }

    public AppId current() {
        return current;
    }

    public boolean landscape() {
        return app != null && app.landscape();
    }

    public int screenW() {
        return landscape() ? PH : PW;
    }

    public int screenH() {
        return landscape() ? PW : PH;
    }

    private void layout() {
        boolean land = landscape();
        bodyW = screenW() + (land ? 30 : 12);
        bodyH = screenH() + (land ? 12 : 30);
        float s = Math.min((height - 10f) / bodyH, (width - 10f) / bodyW);
        s = (float) Math.floor(s * 4) / 4f;
        scale = Math.max(0.5f, Math.min(3f, s));
        ox = Math.round((width - bodyW * scale) / 2f);
        oy = Math.round((height - bodyH * scale) / 2f);
        sx = land ? 15 : 6;
        sy = land ? 6 : 15;
    }

    private double lx(double mx) {
        return (mx - ox) / scale - sx;
    }

    private double ly(double my) {
        return (my - oy) / scale - sy;
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        layout();
        int color = PhoneColors.current().argb();
        boolean land = landscape();
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(ox, oy);
        m.scale(scale, scale);

        // Gehäuse
        Gfx.round(c, -1, -1, bodyW + 2, bodyH + 2, 15, 0xFF111111);
        Gfx.round(c, 0, 0, bodyW, bodyH, 14, Gfx.lighter(color, 0.18f));
        Gfx.round(c, 1, 1, bodyW - 2, bodyH - 2, 13, color);
        // Tasten an der Seite
        if (land) {
            Gfx.rect(c, 30, -2, 18, 2, Gfx.darker(color, 0.25f));
            Gfx.rect(c, 54, -2, 12, 2, Gfx.darker(color, 0.25f));
            Gfx.rect(c, bodyW - 50, bodyH, 22, 2, Gfx.darker(color, 0.25f));
        } else {
            Gfx.rect(c, -2, 34, 2, 18, Gfx.darker(color, 0.25f));
            Gfx.rect(c, -2, 56, 2, 12, Gfx.darker(color, 0.25f));
            Gfx.rect(c, bodyW, 44, 2, 22, Gfx.darker(color, 0.25f));
        }
        // Lautsprecher und Home-Knopf im Rand
        int dark = Gfx.lum(color) > 0.55f ? 0x55000000 : 0x55FFFFFF;
        if (land) {
            Gfx.round(c, 5, bodyH / 2 - 12, 3, 24, 1, 0xFF0A0A0A);
            Gfx.circle(c, bodyW - 8, bodyH / 2, 4, dark);
            Gfx.circle(c, bodyW - 8, bodyH / 2, 3, color);
        } else {
            Gfx.round(c, bodyW / 2 - 12, 5, 24, 3, 1, 0xFF0A0A0A);
            Gfx.circle(c, bodyW / 2, bodyH - 8, 4, dark);
            Gfx.circle(c, bodyW / 2, bodyH - 8, 3, color);
        }
        // Bildschirm
        Gfx.rect(c, sx - 1, sy - 1, screenW() + 2, screenH() + 2, 0xFF050505);
        m.translate(sx, sy);
        c.enableScissor(0, 0, screenW(), screenH());
        Gfx.rect(c, 0, 0, screenW(), screenH(), 0xFF000000);
        int lmx = (int) Math.floor(lx(mouseX)), lmy = (int) Math.floor(ly(mouseY));
        app.render(c, lmx, lmy, delta);
        if (app.statusBar()) statusBar(c);
        callPill(c);
        toast(c);
        c.disableScissor();
        m.popMatrix();
    }

    private void statusBar(DrawContext c) {
        int col = app.darkStatus() ? 0xFF1A1A1A : 0xFFFFFFFF;
        LocalTime t = LocalTime.now();
        Gfx.small(c, String.format("%02d:%02d", t.getHour(), t.getMinute()), 5, 2, col);
        int r = screenW() - 5;
        // Akku
        Gfx.outline(c, r - 11, 2, 10, 6, col);
        Gfx.rect(c, r - 1, 4, 1, 2, col);
        Gfx.rect(c, r - 10, 3, 7, 4, col);
        // Empfang
        for (int i = 0; i < 4; i++) Gfx.rect(c, r - 26 + i * 3, 7 - i * 2 + 1, 2, i * 2 + 1, col);
    }

    private void callPill(DrawContext c) {
        int s = PhoneState.callState;
        if (current == AppId.PHONE || (s != CallState.INCOMING && s != CallState.OUTGOING && s != CallState.ACTIVE)) return;
        String txt = s == CallState.INCOMING ? Lang.f("Anruf von %s", PhoneState.callOther)
                : s == CallState.OUTGOING ? Lang.f("Ruft %s an", PhoneState.callOther) : Lang.f("Anruf  %s", PhoneApp.timer());
        int w = Math.min(screenW() - 20, Gfx.smallWidth(txt) + 18);
        int x = (screenW() - w) / 2;
        Gfx.round(c, x, 11, w, 11, 5, 0xFF2BB24C);
        Gfx.smallCenter(c, txt, screenW() / 2 + 3, 13, 0xFFFFFFFF);
    }

    private void toast(DrawContext c) {
        if (PhoneState.toast == null || System.currentTimeMillis() > PhoneState.toastUntil) return;
        var lines = Gfx.wrap(PhoneState.toast, screenW() - 24);
        int h = lines.size() * 10 + 8;
        int y = screenH() - h - 14;
        Gfx.round(c, 8, y, screenW() - 16, h, 5, 0xE0202020);
        for (int i = 0; i < lines.size(); i++) c.drawText(textRenderer, lines.get(i), 12, y + 5 + i * 10, 0xFFFFFFFF, false);
    }

    // ---------------- Eingaben ----------------

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        double x = lx(click.x()), y = ly(click.y());
        // Home-Knopf im Rand
        double hx = landscape() ? screenW() + 7 : screenW() / 2.0, hy = landscape() ? screenH() / 2.0 : screenH() + 7;
        if (Math.abs(x - hx) <= 6 && Math.abs(y - hy) <= 6) {
            goHome();
            return true;
        }
        // Grüne Anruf-Leiste
        int s = PhoneState.callState;
        if (current != AppId.PHONE && (s == CallState.INCOMING || s == CallState.OUTGOING || s == CallState.ACTIVE) && y >= 10 && y < 23) {
            open(AppId.PHONE);
            return true;
        }
        if (x >= 0 && y >= 0 && x < screenW() && y < screenH()) return app.click(x, y, click.button());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        return app.release(lx(click.x()), ly(click.y()), click.button());
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        return app.drag(lx(click.x()), ly(click.y()), dx / scale, dy / scale);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        return app.scroll(lx(mx), ly(my), v);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (app.typing() && app.key(key, input.modifiers())) return true;
            if (app.back()) return true;
            if (current != AppId.HOME) { goHome(); return true; }
            close();
            return true;
        }
        if (!app.typing() && BlockPhoneClient.OPEN_KEY.matchesKey(input)) {
            close();
            return true;
        }
        if (app.key(key, input.modifiers())) return true;
        return super.keyPressed(input);
    }

    @Override
    public boolean keyReleased(KeyInput input) {
        if (app.keyUp(input.key())) return true;
        return super.keyReleased(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (app.chr(input.asString())) return true;
        return super.charTyped(input);
    }

    public void goHome() {
        if (current != AppId.HOME) open(AppId.HOME);
    }

    @Override
    public void tick() {
        app.tick();
    }

    @Override
    public void removed() {
        HeldPhone.setLocal(false);
        if (app != null) app.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
