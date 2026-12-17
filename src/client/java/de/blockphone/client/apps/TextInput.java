package de.blockphone.client.apps;

import de.blockphone.client.Gfx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

/** Ein einfaches Eingabefeld für das Handy. */
public class TextInput {
    public String text = "";
    public boolean focused;
    public final int max;
    public final String hint;
    public Runnable onEnter;

    public TextInput(int max, String hint) {
        this.max = max;
        this.hint = hint;
    }

    public void render(DrawContext c, int x, int y, int w, int h, int bg, int fg) {
        Gfx.round(c, x, y, w, h, 4, bg);
        int ty = y + (h - 8) / 2;
        if (text.isEmpty() && !focused) {
            Gfx.text(c, Gfx.trim(hint, w - 8), x + 4, ty, 0xFF8A8F98);
            return;
        }
        String shown = text;
        while (Gfx.width(shown) > w - 10 && !shown.isEmpty()) shown = shown.substring(1);
        Gfx.text(c, shown, x + 4, ty, fg);
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0)
            Gfx.rect(c, x + 5 + Gfx.width(shown), ty - 1, 1, 10, fg);
    }

    public boolean key(int key, int mods) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!text.isEmpty()) {
                if ((mods & GLFW.GLFW_MOD_CONTROL) != 0) {
                    String t = text.stripTrailing();
                    int i = t.lastIndexOf(' ');
                    text = i < 0 ? "" : t.substring(0, i + 1);
                } else {
                    text = text.substring(0, text.offsetByCodePoints(text.length(), -1));
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (onEnter != null) onEnter.run();
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            chr(MinecraftClient.getInstance().keyboard.getClipboard().replace('\n', ' '));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            focused = false;
            return true;
        }
        return key != GLFW.GLFW_KEY_ESCAPE; // alle anderen Tasten gehören dem Feld
    }

    public boolean chr(String s) {
        if (!focused) return false;
        StringBuilder b = new StringBuilder(text);
        for (int i = 0; i < s.length() && b.length() < max; i++) {
            char ch = s.charAt(i);
            if (ch >= ' ' && ch != 127 && ch != '§') b.append(ch);
        }
        text = b.toString();
        return true;
    }
}
