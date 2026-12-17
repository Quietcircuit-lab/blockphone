package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

/** Die mitgelieferten Crafttok-Clips: kleine Pixel-Animationen im Minecraft-Stil. */
public final class Clips {
    private Clips() {}

    public record Clip(String author, String caption, String sound, int likes, String[] comments) {}

    public static final Clip[] ALL = {
            new Clip("CreeperDancer", "Wenn der Beat droppt... und ich auch gleich #tanzen #creeper", "Ssssss Remix", 48210,
                    new String[]{"Steve: bitte nicht explodieren", "Alex: der hat mehr Rhythmus als ich", "Zombie: Brains? Nein, Moves!"}),
            new Clip("PigPilot", "Erster Flug mit Elytra. Mama wäre stolz #schwein #fliegen", "Oink Oink - Original", 13377,
                    new String[]{"Bauer_Hans: wo ist mein Schwein??", "Huhn42: when pigs fly - wörtlich", "Alex: Karotte als Lenkrad?"}),
            new Clip("DiamondDigger", "3 Stunden gegraben. ES HAT SICH GELOHNT #diamanten", "Gänsehaut-Sound", 99001,
                    new String[]{"Noob123: wie viele Y-Ebenen?", "Steve: nicht in Lava fallen!", "Miner49: Fortune III nicht vergessen"}),
            new Clip("SunsetSteve", "Kein Filter. Nur Minecraft. #sonnenuntergang #chill", "Calm - C418 Vibes", 25600,
                    new String[]{"Alex: wunderschön", "Phantom: ich komme gleich vorbei", "Fischer: perfekter Angelspot"}),
            new Clip("TNTboy", "Kettenreaktion mit 8 TNT. Nicht nachmachen!! #boom", "BOOM BOOM BOOM", 70420,
                    new String[]{"Nachbar: MEIN HAUS", "Creeper: respekt", "Steve: wo ist die Welt hin?"}),
            new Clip("ChickenParty", "Hühner-Party um Mitternacht #huhn #party", "Gack Gack Song", 8800,
                    new String[]{"Fuchs: ich bin eingeladen oder?", "Bauer_Hans: so viele Eier", "Alex: ich will mitfeiern"}),
    };

    public static void draw(DrawContext c, int index, int w, int h, float t) {
        switch (index) {
            case 0 -> creeper(c, w, h, t);
            case 1 -> pig(c, w, h, t);
            case 2 -> diamonds(c, w, h, t);
            case 3 -> sunset(c, w, h, t);
            case 4 -> tnt(c, w, h, t);
            default -> chickens(c, w, h, t);
        }
    }

    private static void grass(DrawContext c, int w, int y, int h) {
        for (int x = 0; x < w; x += 12) {
            Gfx.rect(c, x, y, 12, h, 0xFF8B5A2B);
            Gfx.rect(c, x, y, 12, 5, 0xFF5DA130);
            Gfx.rect(c, x + 2, y + 5, 2, 2, 0xFF5DA130);
            Gfx.rect(c, x + 7, y + 12, 2, 2, 0xFF6B4320);
        }
    }

    private static void creeper(DrawContext c, int w, int h, float t) {
        // Disco
        int[] cols = {0xFF7A1FA2, 0xFF1F4FA2, 0xFFA21F5E, 0xFF1FA27A};
        Gfx.rect(c, 0, 0, w, h, 0xFF120A1E);
        int beat = (int) (t * 2);
        for (int i = 0; i < 6; i++)
            for (int j = 0; j < 4; j++)
                Gfx.rect(c, i * 22, 150 + j * 22, 22, 22, ((i + j + beat) % 3 == 0) ? cols[(i + j + beat) % 4] : 0xFF221833);
        for (int i = 0; i < 5; i++) {
            int x = (int) (w / 2 + Math.sin(t * 2 + i * 1.3) * 60);
            Gfx.rect(c, x, 0, 3, 150, (cols[i % 4] & 0x00FFFFFF) | 0x30000000);
        }
        // Creeper
        int bob = (int) (Math.sin(t * Math.PI * 2) * 6);
        int x = w / 2 - 15 + bob, y = 70 + (int) Math.abs(Math.cos(t * Math.PI * 2) * 6);
        int g = 0xFF4CAF3A, dg = 0xFF2E7D22;
        Gfx.rect(c, x, y, 30, 30, g);
        Gfx.rect(c, x + 4, y + 6, 8, 8, 0xFF111111);
        Gfx.rect(c, x + 18, y + 6, 8, 8, 0xFF111111);
        Gfx.rect(c, x + 12, y + 14, 6, 6, 0xFF111111);
        Gfx.rect(c, x + 8, y + 18, 14, 8, 0xFF111111);
        Gfx.rect(c, x + 8, y + 24, 4, 4, g);
        Gfx.rect(c, x + 18, y + 24, 4, 4, g);
        Gfx.rect(c, x + 5, y + 30, 20, 38, dg);
        Gfx.rect(c, x + 5, y + 30, 20, 4, g);
        int leg = (int) (Math.sin(t * Math.PI * 4) * 4);
        Gfx.rect(c, x + 2 + leg, y + 66, 10, 12, g);
        Gfx.rect(c, x + 18 - leg, y + 66, 10, 12, g);
        // Noten
        for (int i = 0; i < 3; i++) {
            float k = (t * 0.7f + i / 3f) % 1f;
            Gfx.pix(c, Gfx.NOTE, 20 + i * 38, (int) (130 - k * 100), 2, 0xFFFFFFFF & (((int) ((1 - k) * 255) << 24) | 0xFFFFFF));
        }
    }

    private static void pig(DrawContext c, int w, int h, float t) {
        Gfx.grad(c, 0, 0, w, h, 0xFF5FA8F5, 0xFFCDEBFF);
        for (int i = 0; i < 5; i++) {
            int cx = (int) ((i * 70 - t * 50) % (w + 80));
            if (cx < -60) cx += w + 80;
            int cy = 20 + i * 41 % 180;
            Gfx.rect(c, cx, cy, 40, 10, 0xEEFFFFFF);
            Gfx.rect(c, cx + 8, cy - 6, 20, 6, 0xEEFFFFFF);
        }
        int px = w / 2 - 20, py = (int) (100 + Math.sin(t * 2) * 25);
        // Flügel
        int flap = (int) (Math.sin(t * 8) * 6);
        Gfx.rect(c, px + 6, py - 10 - flap, 24, 10, 0xFF6E6E8A);
        Gfx.rect(c, px + 10, py - 14 - flap, 14, 4, 0xFF8A8AA8);
        // Körper
        Gfx.rect(c, px, py, 36, 18, 0xFFF0A5A2);
        Gfx.rect(c, px + 30, py - 6, 16, 16, 0xFFF0A5A2);
        Gfx.rect(c, px + 42, py + 2, 6, 6, 0xFFE58C8A);
        Gfx.rect(c, px + 43, py + 4, 1, 2, 0xFF6B3B3A);
        Gfx.rect(c, px + 46, py + 4, 1, 2, 0xFF6B3B3A);
        Gfx.rect(c, px + 36, py - 2, 3, 3, 0xFF111111);
        Gfx.rect(c, px + 36, py - 2, 1, 1, 0xFFFFFFFF);
        Gfx.rect(c, px + 4, py + 18, 6, 6, 0xFFE58C8A);
        Gfx.rect(c, px + 24, py + 18, 6, 6, 0xFFE58C8A);
        // Speedlinien
        for (int i = 0; i < 4; i++) Gfx.rect(c, px - 20 - (int) ((t * 90 + i * 17) % 30), py + i * 5, 12, 1, 0x90FFFFFF);
        Gfx.item(c, Items.CARROT_ON_A_STICK, px + 40, py - 22, 16);
    }

    private static void diamonds(DrawContext c, int w, int h, float t) {
        for (int y = 0; y < h; y += 16)
            for (int x = 0; x < w; x += 16) {
                int n = (x * 7 + y * 13) % 5;
                Gfx.rect(c, x, y, 16, 16, n == 0 ? 0xFF6E6E6E : 0xFF7F7F7F);
                Gfx.rect(c, x + 3 + n, y + 5, 3, 2, 0xFF686868);
                Gfx.rect(c, x + 10, y + 11 - n, 2, 2, 0xFF959595);
            }
        // Fackel-Licht
        Gfx.rect(c, 0, 0, w, h, 0x50000000);
        Gfx.circle(c, w / 2, 120, 60, 0x18FFD27A);
        Gfx.circle(c, w / 2, 120, 40, 0x18FFD27A);
        // Diamanterz
        int ox = w / 2 - 16, oy = 104;
        Gfx.rect(c, ox, oy, 32, 32, 0xFF7F7F7F);
        int[][] spots = {{4, 4}, {18, 6}, {10, 16}, {22, 20}, {6, 24}};
        for (int[] s : spots) {
            Gfx.rect(c, ox + s[0], oy + s[1], 6, 4, 0xFF4AEDD9);
            Gfx.rect(c, ox + s[0] + 1, oy + s[1], 2, 1, 0xFFD5FFFA);
        }
        float k = t % 3f;
        if (k > 2f) {
            // gefunden!
            for (int i = 0; i < 10; i++) {
                double a = i * 0.63 + t;
                int r = (int) ((k - 2f) * 50);
                Gfx.rect(c, w / 2 + (int) (Math.cos(a) * r), 120 + (int) (Math.sin(a) * r), 3, 3, 0xFF4AEDD9);
            }
            Gfx.item(c, Items.DIAMOND, w / 2 - 12, 60 - (int) ((k - 2f) * 10), 24);
            Gfx.centerShadow(c, "DIAMANTEN!", w / 2, 160, 0xFF4AEDD9);
        }
        // Spitzhacke
        double swing = Math.sin(t * 10) * 0.5;
        int hx = w / 2 + 22 + (int) (swing * 8), hy = 140 + (int) (swing * 10);
        Gfx.item(c, Items.DIAMOND_PICKAXE, hx, hy, 32);
    }

    private static void sunset(DrawContext c, int w, int h, float t) {
        float k = (t % 12f) / 12f;
        int top = Gfx.mix(0xFF3A6FD8, 0xFF2A1B4A, k);
        int bot = Gfx.mix(0xFFFFB25A, 0xFFE0485A, k);
        Gfx.grad(c, 0, 0, w, 140, top, bot);
        int sy = (int) (60 + k * 80);
        Gfx.rect(c, w / 2 - 14, sy, 28, 28, 0xFFFFE27A);
        Gfx.rect(c, w / 2 - 18, sy - 4, 36, 36, 0x30FFE27A);
        // Meer
        Gfx.rect(c, 0, 140, w, h - 140, Gfx.mix(0xFF2E66C9, 0xFF1A2E66, k));
        for (int i = 0; i < 12; i++) {
            int x = (int) ((i * 23 + t * 12) % w);
            Gfx.rect(c, x, 145 + (i * 11) % 80, 10, 1, 0x60FFFFFF);
        }
        Gfx.rect(c, w / 2 - 6, 141, 12, 40, 0x40FFE27A);
        // Insel mit Steve
        Gfx.rect(c, 4, 132, 46, 10, 0xFFDCCB8C);
        Gfx.rect(c, 4, 128, 46, 4, 0xFF5DA130);
        Gfx.rect(c, 20, 104, 8, 8, 0xFFC69C7A);
        Gfx.rect(c, 20, 104, 8, 3, 0xFF3B2A1A);
        Gfx.rect(c, 20, 112, 8, 10, 0xFF2CA5A5);
        Gfx.rect(c, 20, 122, 8, 6, 0xFF3A3A8C);
        // Palme
        Gfx.rect(c, 38, 96, 3, 32, 0xFF7A5A2E);
        Gfx.rect(c, 28, 92, 24, 5, 0xFF3E8E2F);
        Gfx.rect(c, 32, 88, 14, 4, 0xFF3E8E2F);
    }

    private static void tnt(DrawContext c, int w, int h, float t) {
        Gfx.grad(c, 0, 0, w, h, 0xFF6FB2F5, 0xFFD9EEFF);
        grass(c, w, 170, h - 170);
        float k = t % 5f;
        for (int i = 0; i < 8; i++) {
            int x = 4 + i * 16, y = 154;
            float boomAt = 1f + i * 0.3f;
            if (k > boomAt + 0.35f) {
                Gfx.rect(c, x, y + 10, 16, 6, 0xFF3A2A1A);
                continue;
            }
            boolean flash = k > boomAt - 0.6f && ((int) (t * 10) % 2 == 0);
            Gfx.rect(c, x, y, 16, 16, flash ? 0xFFFFFFFF : 0xFFDB3A2A);
            if (!flash) {
                Gfx.rect(c, x, y + 5, 16, 6, 0xFFE8E0D0);
                Gfx.small(c, "TNT", x + 2, y + 6, 0xFF111111);
            }
            if (k > boomAt && k < boomAt + 0.6f) {
                float e = (k - boomAt) / 0.6f;
                int r = (int) (e * 26);
                Gfx.circle(c, x + 8, y + 8, r, (((int) ((1 - e) * 200)) << 24) | 0xFFC24A);
                Gfx.circle(c, x + 8, y + 8, r / 2, (((int) ((1 - e) * 220)) << 24) | 0xFFFFF2A0);
            }
        }
        if (k > 3.6f) Gfx.centerShadow(c, "BOOM!", w / 2, 90, 0xFFFF5A3A);
    }

    private static void chickens(DrawContext c, int w, int h, float t) {
        Gfx.grad(c, 0, 0, w, h, 0xFF0D1440, 0xFF2A2F6A);
        for (int i = 0; i < 25; i++) Gfx.rect(c, (i * 37) % w, (i * 53) % 140, 1, 1, ((i + (int) (t * 3)) % 4 == 0) ? 0xFFFFFFFF : 0x80FFFFFF);
        Gfx.rect(c, 96, 20, 16, 16, 0xFFEFEFD0);
        grass(c, w, 176, h - 176);
        // Lichterkette
        for (int i = 0; i < 10; i++) {
            int col = new int[]{0xFFFF5252, 0xFFFFD740, 0xFF69F0AE, 0xFF40C4FF}[(i + (int) (t * 4)) % 4];
            Gfx.rect(c, 6 + i * 13, 60 + (int) (Math.sin(i * 0.8) * 4), 3, 4, col);
        }
        for (int i = 0; i < 4; i++) {
            int x = 10 + i * 30;
            int y = 156 - (int) Math.abs(Math.sin(t * 5 + i) * 18);
            Gfx.rect(c, x, y, 14, 12, 0xFFF4F4F4);
            Gfx.rect(c, x + 8, y - 8, 8, 10, 0xFFF4F4F4);
            Gfx.rect(c, x + 16, y - 4, 4, 3, 0xFFF2A93B);
            Gfx.rect(c, x + 16, y - 1, 2, 3, 0xFFD32F2F);
            Gfx.rect(c, x + 12, y - 6, 2, 2, 0xFF111111);
            Gfx.rect(c, x + 3, y + 12, 2, 6, 0xFFF2A93B);
            Gfx.rect(c, x + 9, y + 12, 2, 6, 0xFFF2A93B);
            // Partyhut
            Gfx.rect(c, x + 9, y - 12, 6, 4, 0xFF40C4FF);
            Gfx.rect(c, x + 10, y - 15, 4, 3, 0xFFFF5252);
            Gfx.rect(c, x + 11, y - 17, 2, 2, 0xFFFFD740);
        }
        Gfx.item(c, Items.CAKE, w / 2 - 10, 120, 20);
    }
}
