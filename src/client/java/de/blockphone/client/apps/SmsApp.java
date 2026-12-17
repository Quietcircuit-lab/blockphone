package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import de.blockphone.client.Lang;
import de.blockphone.client.PhoneConfig;
import de.blockphone.client.PhoneState;
import de.blockphone.net.Payloads.SmsSend;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;

import java.util.*;

/** Pixel-SMS: Nachrichten an andere Spieler. */
public class SmsApp extends App {
    private String chat; // null = Übersicht
    private double scrollY;
    private final TextInput input = new TextInput(200, "Nachricht");

    public SmsApp() {
        input.onEnter = this::sendMsg;
    }

    @Override
    public void open() {
        if (PhoneState.openChat != null) {
            openChat(PhoneState.openChat);
            PhoneState.openChat = null;
        }
    }

    @Override
    public void close() {
        input.focused = false;
    }

    private void openChat(String name) {
        chat = name;
        PhoneState.unread.remove(name);
        input.text = "";
        input.focused = true;
        scrollY = 0;
    }

    @Override
    public boolean darkStatus() {
        return true;
    }

    private List<String> contacts() {
        Set<String> set = new LinkedHashSet<>();
        // zuerst Unterhaltungen mit neuester Nachricht
        List<Map.Entry<String, List<PhoneConfig.Sms>>> list = new ArrayList<>(PhoneState.chats().entrySet());
        list.removeIf(e -> e.getValue().isEmpty());
        list.sort((a, b) -> Long.compare(last(b.getValue()), last(a.getValue())));
        for (var e : list) set.add(e.getKey());
        set.addAll(PhoneState.onlinePlayers());
        return new ArrayList<>(set);
    }

    private static long last(List<PhoneConfig.Sms> l) {
        return l.isEmpty() ? 0 : l.get(l.size() - 1).time;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (chat == null) renderList(c, mx, my);
        else renderChat(c, mx, my);
    }

    private void renderList(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, h, 0xFFFFFFFF);
        Gfx.text(c, "Pixel-SMS", 8, 16, 0xFF111111);
        Gfx.rect(c, 0, 29, w, 1, 0xFFE5E5EA);
        List<String> cs = contacts();
        int top = 30;
        c.enableScissor(0, top, w, h);
        int y = top - (int) scrollY;
        if (cs.isEmpty())
            Gfx.wrapped(c, "Niemand sonst ist online. Auf einem Server kannst du hier anderen Spielern schreiben.", 10, y + 8, w - 20, 0xFF8E8E93);
        for (String n : cs) {
            if (Gfx.in(mx, my, 0, y, w, 28)) Gfx.rect(c, 0, y, w, 28, 0xFFF2F2F7);
            Gfx.head(c, n, 8, y + 6, 16);
            boolean online = PhoneState.isOnline(n);
            if (online) Gfx.circle(c, 23, y + 21, 3, 0xFF34C759);
            Gfx.text(c, Gfx.trim(n, w - 50), 30, y + 5, 0xFF111111);
            List<PhoneConfig.Sms> l = PhoneState.chat(n);
            String preview = l.isEmpty() ? (online ? "Online - schreib was!" : "Offline") : (l.get(l.size() - 1).me ? Lang.f("Du: %s", l.get(l.size() - 1).text) : l.get(l.size() - 1).text);
            Gfx.small(c, Gfx.trim(preview, (int) ((w - 52) / 0.75f)), 30, y + 16, 0xFF8E8E93);
            int u = PhoneState.unread.getOrDefault(n, 0);
            if (u > 0) {
                Gfx.circle(c, w - 12, y + 14, 5, 0xFF2D8CF0);
                Gfx.smallCenter(c, String.valueOf(Math.min(u, 9)), w - 12, y + 11, 0xFFFFFFFF);
            }
            Gfx.rect(c, 30, y + 27, w - 30, 1, 0xFFE5E5EA);
            y += 28;
        }
        c.disableScissor();
    }

    private void renderChat(DrawContext c, int mx, int my) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, h, 0xFFFFFFFF);
        // Kopfzeile
        Gfx.rect(c, 0, 0, w, 32, 0xFFF7F7F9);
        Gfx.rect(c, 0, 32, w, 1, 0xFFE0E0E5);
        Gfx.pix(c, Gfx.BACK, 6, 18, 1, 0xFF2D8CF0);
        Gfx.head(c, chat, 16, 15, 12);
        Gfx.text(c, Gfx.trim(chat, w - 60), 32, 17, 0xFF111111);
        Gfx.circle(c, w - 14, 21, 7, 0xFF34C759);
        Gfx.pix(c, Gfx.HANDSET, w - 19, 16, 1, 0xFFFFFFFF);

        // Nachrichten
        int inputH = 22;
        int areaTop = 34, areaBottom = h - inputH - 2;
        List<PhoneConfig.Sms> msgs = PhoneState.chat(chat);
        int maxW = w - 44;
        int total = 4;
        List<List<OrderedText>> wrapped = new ArrayList<>();
        for (PhoneConfig.Sms m : msgs) {
            List<OrderedText> l = Gfx.wrap(m.text, maxW);
            wrapped.add(l);
            total += l.size() * 10 + 10;
        }
        int view = areaBottom - areaTop;
        scrollY = Math.max(0, Math.min(scrollY, Math.max(0, total - view)));
        c.enableScissor(0, areaTop, w, areaBottom);
        int y = areaBottom - total + (int) scrollY + 4;
        if (total < view) y = areaTop + 4;
        if (msgs.isEmpty()) Gfx.center(c, "Noch keine Nachrichten", w / 2, areaTop + 20, 0xFF8E8E93);
        for (int i = 0; i < msgs.size(); i++) {
            PhoneConfig.Sms m = msgs.get(i);
            List<OrderedText> l = wrapped.get(i);
            int bw = 0;
            for (OrderedText t : l) bw = Math.max(bw, Gfx.font().getWidth(t));
            bw += 10;
            int bh = l.size() * 10 + 4;
            int bx = m.me ? w - bw - 6 : 6;
            int col = m.me ? 0xFF2D8CF0 : 0xFFE9E9EB;
            Gfx.round(c, bx, y, bw, bh, 5, col);
            for (int k = 0; k < l.size(); k++)
                c.drawText(Gfx.font(), l.get(k), bx + 5, y + 3 + k * 10, m.me ? 0xFFFFFFFF : 0xFF111111, false);
            y += bh + 6;
        }
        c.disableScissor();

        // Eingabe
        Gfx.rect(c, 0, h - inputH - 2, w, inputH + 2, 0xFFF7F7F9);
        input.render(c, 5, h - inputH + 1, w - 30, 16, 0xFFFFFFFF, 0xFF111111);
        Gfx.outline(c, 5, h - inputH + 1, w - 30, 16, 0xFFD1D1D6);
        Gfx.circle(c, w - 13, h - inputH + 9, 8, input.text.isBlank() ? 0xFFB0C8E8 : 0xFF2D8CF0);
        Gfx.pix(c, Gfx.SEND, w - 16, h - inputH + 6, 1, 0xFFFFFFFF);
    }

    private void sendMsg() {
        String t = input.text.strip();
        if (t.isEmpty() || chat == null) return;
        if (!PhoneState.serverHasMod()) {
            PhoneState.toast("Der Server hat BlockPhone nicht installiert.");
            return;
        }
        PhoneState.send(new SmsSend(chat, t));
        PhoneState.addSms(chat, true, t);
        input.text = "";
        scrollY = 0;
    }

    @Override
    public boolean click(double x, double y, int button) {
        int w = w(), h = h();
        if (chat == null) {
            if (y < 30) return false;
            int i = (int) ((y - 30 + scrollY) / 28);
            List<String> cs = contacts();
            if (i >= 0 && i < cs.size()) openChat(cs.get(i));
            return true;
        }
        if (y < 32 && x < 50) { back(); return true; }
        if (y < 32 && x > w - 24) { PhoneApp.call(chat); phone.open(de.blockphone.client.PhoneScreen.AppId.PHONE); return true; }
        if (y > h - 24) {
            if (x > w - 24) sendMsg();
            else input.focused = true;
            return true;
        }
        input.focused = false;
        return true;
    }

    @Override
    public boolean scroll(double x, double y, double amount) {
        if (chat == null) {
            double max = Math.max(0, contacts().size() * 28 - (h() - 34));
            scrollY = Math.max(0, Math.min(max, scrollY - amount * 16));
        } else {
            scrollY = Math.max(0, scrollY + amount * 16);
        }
        return true;
    }

    @Override
    public boolean key(int key, int mods) {
        return chat != null && input.key(key, mods);
    }

    @Override
    public boolean chr(String s) {
        return chat != null && input.chr(s);
    }

    @Override
    public boolean typing() {
        return chat != null && input.focused;
    }

    @Override
    public boolean back() {
        if (chat != null) {
            chat = null;
            input.focused = false;
            scrollY = 0;
            return true;
        }
        return false;
    }

    /** Für die Benachrichtigung: ist dieser Chat gerade offen? */
    public boolean showing(String name) {
        return name.equals(chat);
    }
}
