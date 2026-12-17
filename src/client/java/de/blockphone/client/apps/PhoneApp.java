package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.PhoneScreen.AppId;
import de.blockphone.client.PhoneState;
import de.blockphone.net.Payloads.*;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** Blockruf: Spieler anrufen, Anrufe annehmen oder ablehnen. */
public class PhoneApp extends App {
    private int tab; // 0 = Kontakte, 1 = Verlauf
    private double scrollY;

    public static String timer() {
        long s = Math.max(0, (System.currentTimeMillis() - PhoneState.callStart) / 1000);
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    private boolean inCall() {
        int s = PhoneState.callState;
        return s != CallState.NONE && !(s == CallState.ENDED && System.currentTimeMillis() - PhoneState.callEndedAt > 2500);
    }

    @Override
    public void open() {
        PhoneState.missedCalls = 0;
    }

    @Override
    public boolean darkStatus() {
        return !inCall();
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (inCall()) renderCall(c, mx, my);
        else renderList(c, mx, my);
    }

    // ---------------- Anrufbildschirm ----------------

    private void renderCall(DrawContext c, int mx, int my) {
        int w = w(), h = h(), s = PhoneState.callState;
        Gfx.grad(c, 0, 0, w, h, 0xFF2B3A4A, 0xFF07090D);
        // weicher Schein
        Gfx.circle(c, w / 2, 70, 46, 0x10FFFFFF);
        Gfx.circle(c, w / 2, 70, 38, 0x10FFFFFF);
        Gfx.smallCenter(c, "Blockruf", w / 2, 16, 0xFFB0B8C4);

        int pulse = (s == CallState.INCOMING || s == CallState.OUTGOING) ? (int) (Math.sin(System.currentTimeMillis() / 220.0) * 2 + 2) : 0;
        if (pulse > 0) Gfx.round(c, w / 2 - 22 - pulse, 48 - pulse, 44 + pulse * 2, 44 + pulse * 2, 8, 0x30FFFFFF);
        Gfx.round(c, w / 2 - 23, 47, 46, 46, 6, 0xFF0B0B0B);
        Gfx.head(c, PhoneState.callOther, w / 2 - 20, 50, 40);

        c.getMatrices().pushMatrix();
        c.getMatrices().translate(w / 2f, 102);
        c.getMatrices().scale(1.4f, 1.4f);
        Gfx.center(c, Gfx.trim(PhoneState.callOther, 88), 0, 0, 0xFFFFFFFF);
        c.getMatrices().popMatrix();

        String status = switch (s) {
            case CallState.OUTGOING -> Lang.t("Klingelt") + ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
            case CallState.INCOMING -> "Eingehender Anruf";
            case CallState.ACTIVE -> timer();
            default -> PhoneState.callInfo.isEmpty() ? "Anruf beendet" : PhoneState.callInfo;
        };
        Gfx.center(c, Gfx.trim(status, w - 10), w / 2, 118, s == CallState.ENDED ? 0xFFFF6B60 : 0xFFD0D6DE);
        if (s == CallState.ACTIVE) {
            String v = PhoneState.callVoice ? "Sprachanruf verbunden" : "Ohne Ton";
            Gfx.smallCenter(c, v, w / 2, 131, PhoneState.callVoice ? 0xFF4CD964 : 0xFFFFC94D);
            if (!PhoneState.callVoice && !PhoneState.callInfo.isEmpty()) {
                var lines = Gfx.wrap(PhoneState.callInfo, w - 20);
                for (int i = 0; i < lines.size(); i++)
                    c.drawText(Gfx.font(), lines.get(i), w / 2 - Gfx.font().getWidth(lines.get(i)) / 2, 142 + i * 10, 0xFF8A95A3, false);
            }
            if (PhoneState.callVoice) soundBars(c, w / 2, 148);
        }

        if (s == CallState.INCOMING) {
            roundButton(c, 30, h - 50, 0xFFFF3B30, true, mx, my);
            roundButton(c, w - 30, h - 50, 0xFF34C759, false, mx, my);
            Gfx.smallCenter(c, "Ablehnen", 30, h - 32, 0xFFFFFFFF);
            Gfx.smallCenter(c, "Annehmen", w - 30, h - 32, 0xFFFFFFFF);
        } else if (s == CallState.OUTGOING || s == CallState.ACTIVE) {
            smallButton(c, 26, h - 46, Gfx.BUBBLE, "SMS", mx, my);
            roundButton(c, w / 2, h - 46, 0xFFFF3B30, true, mx, my);
            Gfx.smallCenter(c, "Auflegen", w / 2, h - 28, 0xFFFFFFFF);
        }
    }

    private void soundBars(DrawContext c, int cx, int y) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < 9; i++) {
            int hh = 2 + (int) (Math.abs(Math.sin(t / 160.0 + i * 0.9)) * 8);
            Gfx.rect(c, cx - 18 + i * 4, y + 10 - hh, 2, hh, 0xAA4CD964);
        }
    }

    private void roundButton(DrawContext c, int cx, int cy, int color, boolean hangup, int mx, int my) {
        boolean hover = Math.hypot(mx - cx, my - cy) <= 14;
        Gfx.circle(c, cx, cy, 14, hover ? Gfx.lighter(color, 0.15f) : color);
        if (hangup) {
            // Hörer liegend
            Gfx.round(c, cx - 9, cy - 2, 18, 4, 2, 0xFFFFFFFF);
            Gfx.rect(c, cx - 9, cy, 4, 4, 0xFFFFFFFF);
            Gfx.rect(c, cx + 5, cy, 4, 4, 0xFFFFFFFF);
        } else {
            Gfx.pix(c, Gfx.HANDSET, cx - 10, cy - 10, 2, 0xFFFFFFFF);
        }
    }

    private void smallButton(DrawContext c, int cx, int cy, String[] icon, String label, int mx, int my) {
        boolean hover = Math.hypot(mx - cx, my - cy) <= 12;
        Gfx.circle(c, cx, cy, 12, hover ? 0x60FFFFFF : 0x35FFFFFF);
        Gfx.pix(c, icon, cx - 4, cy - 4, 1, 0xFFFFFFFF);
        Gfx.smallCenter(c, label, cx, cy + 18, 0xFFFFFFFF);
    }

    // ---------------- Kontaktliste ----------------

    private void renderList(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, h, 0xFFF2F2F7);
        Gfx.text(c, "Blockruf", 8, 16, 0xFF111111);
        // Reiter
        int tw = (w - 16) / 2;
        Gfx.round(c, 8, 30, w - 16, 14, 4, 0xFFE0E0E6);
        Gfx.round(c, 9 + tab * tw, 31, tw - 2, 12, 4, 0xFFFFFFFF);
        Gfx.smallCenter(c, "Kontakte", 8 + tw / 2, 34, 0xFF111111);
        Gfx.smallCenter(c, "Verlauf", 8 + tw + tw / 2, 34, 0xFF111111);

        int top = 50;
        c.enableScissor(0, top, w, h);
        int y = top - (int) scrollY;
        if (tab == 0) {
            List<String> players = PhoneState.onlinePlayers();
            if (players.isEmpty()) {
                Gfx.wrapped(c, "Niemand sonst ist online. Spiele auf einem Server oder öffne deine Welt im LAN, um Freunde anzurufen.", 10, y + 6, w - 20, 0xFF6E6E73);
            }
            for (String p : players) {
                row(c, y, mx, my);
                Gfx.head(c, p, 10, y + 4, 16);
                Gfx.text(c, Gfx.trim(p, w - 64), 32, y + 8, 0xFF111111);
                Gfx.circle(c, w - 18, y + 12, 8, 0xFF34C759);
                Gfx.pix(c, Gfx.HANDSET, w - 23, y + 7, 1, 0xFFFFFFFF);
                y += 26;
            }
        } else {
            if (PhoneState.callLog.isEmpty()) Gfx.text(c, "Noch keine Anrufe.", 10, y + 6, 0xFF6E6E73);
            for (int i = PhoneState.callLog.size() - 1; i >= 0; i--) {
                PhoneState.CallLog l = PhoneState.callLog.get(i);
                row(c, y, mx, my);
                Gfx.head(c, l.name(), 10, y + 4, 16);
                Gfx.text(c, Gfx.trim(l.name(), w - 70), 32, y + 4, l.missed() ? 0xFFFF3B30 : 0xFF111111);
                Gfx.small(c, Lang.t(l.outgoing() ? "Ausgehend" : l.missed() ? "Verpasst" : "Eingehend") + " · " + PhoneState.timeAgo(l.time()), 32, y + 14, 0xFF8E8E93);
                Gfx.circle(c, w - 18, y + 12, 8, 0xFF34C759);
                Gfx.pix(c, Gfx.HANDSET, w - 23, y + 7, 1, 0xFFFFFFFF);
                y += 26;
            }
        }
        c.disableScissor();
    }

    private void row(DrawContext c, int y, int mx, int my) {
        Gfx.round(c, 4, y, w() - 8, 24, 4, Gfx.in(mx, my, 4, y, w() - 8, 24) ? 0xFFE8E8ED : 0xFFFFFFFF);
    }

    // ---------------- Eingaben ----------------

    @Override
    public boolean click(double x, double y, int button) {
        int w = w(), h = h();
        if (inCall()) {
            int s = PhoneState.callState;
            if (s == CallState.INCOMING) {
                if (Math.hypot(x - 30, y - (h - 50)) <= 15) { PhoneState.send(new CallAnswer(false)); return true; }
                if (Math.hypot(x - (w - 30), y - (h - 50)) <= 15) { PhoneState.send(new CallAnswer(true)); return true; }
            } else if (s == CallState.OUTGOING || s == CallState.ACTIVE) {
                if (Math.hypot(x - w / 2.0, y - (h - 46)) <= 15) { PhoneState.send(new CallHangup()); return true; }
                if (Math.hypot(x - 26, y - (h - 46)) <= 13) {
                    PhoneState.openChat = PhoneState.callOther;
                    phone.open(AppId.SMS);
                    return true;
                }
            }
            return true;
        }
        int tw = (w - 16) / 2;
        if (y >= 30 && y < 44 && x >= 8 && x < w - 8) {
            tab = x < 8 + tw ? 0 : 1;
            scrollY = 0;
            return true;
        }
        if (y < 50) return false;
        int i = (int) ((y - 50 + scrollY) / 26);
        String target = null;
        if (tab == 0) {
            List<String> players = PhoneState.onlinePlayers();
            if (i >= 0 && i < players.size()) target = players.get(i);
        } else {
            int n = PhoneState.callLog.size();
            if (i >= 0 && i < n) target = PhoneState.callLog.get(n - 1 - i).name();
        }
        if (target != null) call(target);
        return true;
    }

    public static void call(String name) {
        if (!PhoneState.serverHasMod()) {
            PhoneState.toast("Der Server hat BlockPhone nicht installiert.");
            return;
        }
        PhoneState.callState = CallState.OUTGOING;
        PhoneState.callOther = name;
        PhoneState.callInfo = "";
        PhoneState.send(new CallRequest(name));
    }

    @Override
    public boolean scroll(double x, double y, double amount) {
        int n = tab == 0 ? PhoneState.onlinePlayers().size() : PhoneState.callLog.size();
        double max = Math.max(0, n * 26 - (h() - 54));
        scrollY = Math.max(0, Math.min(max, scrollY - amount * 16));
        return true;
    }
}
