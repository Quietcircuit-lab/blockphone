package de.blockphone.client.apps;

import de.blockphone.client.PhoneScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Eine App auf dem Handy. Alle Koordinaten sind im Handy-Bildschirm (0,0 = oben links). */
public abstract class App {
    protected PhoneScreen phone;
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    public void attach(PhoneScreen phone) {
        this.phone = phone;
    }

    /** Querformat (für Spiele). */
    public boolean landscape() {
        return false;
    }

    /** Statusleiste mit Uhr oben zeigen? */
    public boolean statusBar() {
        return true;
    }

    /** Helle Schrift in der Statusleiste? */
    public boolean darkStatus() {
        return false;
    }

    public int w() {
        return phone.screenW();
    }

    public int h() {
        return phone.screenH();
    }

    public void open() {}

    public void close() {}

    public abstract void render(DrawContext c, int mx, int my, float delta);

    public void tick() {}

    public boolean click(double x, double y, int button) {
        return false;
    }

    public boolean release(double x, double y, int button) {
        return false;
    }

    public boolean drag(double x, double y, double dx, double dy) {
        return false;
    }

    public boolean scroll(double x, double y, double amount) {
        return false;
    }

    public boolean key(int key, int mods) {
        return false;
    }

    public boolean keyUp(int key) {
        return false;
    }

    public boolean chr(String s) {
        return false;
    }

    /** Zurück innerhalb der App. true = erledigt, false = zum Startbildschirm. */
    public boolean back() {
        return false;
    }

    /** Wird gerade getippt? Dann schließt P das Handy nicht. */
    public boolean typing() {
        return false;
    }
}
