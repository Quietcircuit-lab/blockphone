package de.blockphone.client.apps;

import de.blockphone.client.BlockPhoneClient;
import de.blockphone.client.Gfx;
import de.blockphone.client.PhoneColors;
import de.blockphone.client.PhoneConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

/** Einstellungen: Handyfarbe, Sprache und Handy-Taste. */
public class SettingsApp extends App {
    private static final int COLS = 5, SW = 20, SH = 20, GAP = 4, TOP = 44;
    private static final String[] LANGS = {"auto", "de", "en"};
    private static final String[] LANG_NAMES = {"Auto", "Deutsch", "English"};
    /** y-Position der Sprachauswahl */
    private static final int LANG_Y = TOP + 4 * (SH + GAP) + 2 + 22 + 8;

    @Override
    public boolean darkStatus() {
        return true;
    }

    private int left() {
        return (w() - (COLS * SW + (COLS - 1) * GAP)) / 2;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        int w = w(), h = h();
        Gfx.rect(c, 0, 0, w, h, 0xFFF2F2F7);
        Gfx.text(c, "Einstellungen", 8, 15, 0xFF111111);
        Gfx.small(c, "HANDYFARBE", 10, TOP - 9, 0xFF6E6E73);
        int sel = PhoneConfig.get().color;
        int left = left();
        for (int i = 0; i < PhoneColors.ALL.length; i++) {
            int x = left + (i % COLS) * (SW + GAP), y = TOP + (i / COLS) * (SH + GAP);
            int col = PhoneColors.ALL[i].argb();
            if (i == sel) Gfx.round(c, x - 2, y - 2, SW + 4, SH + 4, 6, 0xFF2D8CF0);
            Gfx.round(c, x, y, SW, SH, 5, 0xFF000000 | 0x202020);
            Gfx.round(c, x + 1, y + 1, SW - 2, SH - 2, 4, col);
            Gfx.rect(c, x + 6, y + 4, 8, 12, 0xFF101010);
            if (Gfx.in(mx, my, x, y, SW, SH)) Gfx.round(c, x + 1, y + 1, SW - 2, SH - 2, 4, 0x30FFFFFF);
        }
        int y = TOP + 4 * (SH + GAP) + 2;
        Gfx.round(c, 8, y, w - 16, 16, 4, 0xFFFFFFFF);
        Gfx.text(c, "Farbe:", 12, y + 4, 0xFF6E6E73);
        Gfx.right(c, PhoneColors.ALL[sel].name(), w - 12, y + 4, 0xFF111111);

        y += 22;
        Gfx.small(c, "SPRACHE", 10, y, 0xFF6E6E73);
        y += 8;
        int segW = (w - 16) / 3;
        String mode = PhoneConfig.get().lang;
        Gfx.round(c, 8, y, segW * 3, 16, 4, 0xFFE0E0E6);
        for (int i = 0; i < 3; i++) {
            int sx = 8 + i * segW;
            boolean on = LANGS[i].equals(mode);
            if (on) Gfx.round(c, sx + 1, y + 1, segW - 2, 14, 3, 0xFFFFFFFF);
            else if (Gfx.in(mx, my, sx, y, segW, 16)) Gfx.round(c, sx + 1, y + 1, segW - 2, 14, 3, 0x60FFFFFF);
            Gfx.smallCenter(c, LANG_NAMES[i], sx + segW / 2, y + 5, on ? 0xFF2D8CF0 : 0xFF111111);
        }

        y += 24;
        Gfx.small(c, "STEUERUNG", 10, y, 0xFF6E6E73);
        y += 8;
        Gfx.round(c, 8, y, w - 16, 26, 4, 0xFFFFFFFF);
        String key = BlockPhoneClient.OPEN_KEY.getBoundKeyLocalizedText().getString();
        Gfx.text(c, "Handy-Taste:", 12, y + 4, 0xFF6E6E73);
        Gfx.right(c, key, w - 12, y + 4, 0xFF111111);
        Gfx.small(c, "Ändern: Optionen > Steuerung", 12, y + 16, 0xFF8E8E93);
    }

    @Override
    public boolean click(double x, double y, int button) {
        int left = left();
        for (int i = 0; i < PhoneColors.ALL.length; i++) {
            int sx = left + (i % COLS) * (SW + GAP), sy = TOP + (i / COLS) * (SH + GAP);
            if (Gfx.in(x, y, sx - 1, sy - 1, SW + 2, SH + 2)) {
                PhoneConfig.get().color = i;
                PhoneConfig.get().save();
                de.blockphone.client.HeldPhone.colorChanged();
                mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                return true;
            }
        }
        int segW = (w() - 16) / 3;
        for (int i = 0; i < 3; i++) {
            if (Gfx.in(x, y, 8 + i * segW, LANG_Y, segW, 16)) {
                PhoneConfig.get().lang = LANGS[i];
                PhoneConfig.get().save();
                mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                return true;
            }
        }
        return false;
    }
}
