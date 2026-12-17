package de.blockphone.voice;

import net.fabricmc.loader.api.FabricLoader;

import java.util.UUID;

/**
 * Verbindet Anrufe mit der Mod "Simple Voice Chat", falls sie installiert ist.
 * Ohne die Mod funktionieren Anrufe trotzdem, nur ohne Sprache.
 */
public final class VoiceBridge {
    private VoiceBridge() {}

    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("voicechat");

    /** Startet ein Gespräch zwischen zwei Spielern. Gibt true zurück, wenn Sprache verbunden wurde. */
    public static boolean connect(UUID callId, UUID a, UUID b, String name) {
        if (!LOADED) return false;
        try {
            return BlockPhoneVoicePlugin.connect(callId, a, b, name);
        } catch (Throwable t) {
            return false;
        }
    }

    public static void disconnect(UUID callId, UUID a, UUID b) {
        if (!LOADED) return;
        try {
            BlockPhoneVoicePlugin.disconnect(callId, a, b);
        } catch (Throwable ignored) {
        }
    }
}
