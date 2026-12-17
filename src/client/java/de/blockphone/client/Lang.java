package de.blockphone.client;

import net.minecraft.client.MinecraftClient;

import java.util.HashMap;
import java.util.Map;

/**
 * Sprache des Handys. Alle Texte im Code sind deutsch; hier steht die englische Übersetzung.
 * Gfx übersetzt jeden Text beim Zeichnen, daher reicht es, feste Texte einfach zu schreiben.
 * Texte mit Platzhaltern laufen über {@link #f}. Server-Meldungen mit Namen kommen als
 * "Vorlage\0Wert" an und werden hier zusammengesetzt.
 */
public final class Lang {
    public static final String AUTO = "auto", DE = "de", EN = "en";

    private static final Map<String, String> EN_MAP = new HashMap<>();

    private Lang() {}

    /** true, wenn gerade Englisch angezeigt wird. */
    public static boolean english() {
        String mode = PhoneConfig.get().lang;
        if (EN.equals(mode)) return true;
        if (DE.equals(mode)) return false;
        try {
            String code = MinecraftClient.getInstance().getLanguageManager().getLanguage();
            return code == null || !code.toLowerCase().startsWith("de");
        } catch (Exception e) {
            return false;
        }
    }

    /** Übersetzt einen festen Text (unbekannte Texte bleiben, wie sie sind). */
    public static String t(String s) {
        if (s == null || s.isEmpty()) return s;
        if (s.indexOf('\0') >= 0) {
            String[] p = s.split("\0", -1);
            Object[] args = new Object[p.length - 1];
            System.arraycopy(p, 1, args, 0, args.length);
            return f(p[0], args);
        }
        if (!english()) return s;
        return EN_MAP.getOrDefault(s, s);
    }

    /** Übersetzt eine Vorlage mit %s-Platzhaltern und setzt die Werte ein. */
    public static String f(String template, Object... args) {
        String tpl = english() ? EN_MAP.getOrDefault(template, template) : template;
        try {
            return String.format(tpl, args);
        } catch (Exception e) {
            return tpl;
        }
    }

    private static void put(String de, String en) {
        EN_MAP.put(de, en);
    }

    static {
        // ---- Startbildschirm / allgemein ----
        put("Einstellungen", "Settings");
        put("Jump and Run", "Jump and Run");
        put("Server ohne BlockPhone:", "Server without BlockPhone:");
        put("Anrufe, SMS & Posts gehen nicht", "Calls, texts & posts won't work");
        put("Der Server hat BlockPhone nicht installiert.", "The server doesn't have BlockPhone installed.");
        put("Einzelspieler", "Singleplayer");
        put("gerade eben", "just now");
        put("vor %s Min.", "%s min ago");
        put("vor %s Std.", "%s h ago");
        put("vor %s T.", "%s d ago");
        put("%s, %s. %s", "%s, %3$s %2$s");
        String[] daysDe = {"Mo.", "Di.", "Mi.", "Do.", "Fr.", "Sa.", "So."};
        String[] daysEn = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
        for (int i = 0; i < 7; i++) put(daysDe[i], daysEn[i]);
        String[] monDe = {"Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember"};
        String[] monEn = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        for (int i = 0; i < 12; i++) put(monDe[i], monEn[i]);

        // ---- Einstellungen ----
        put("HANDYFARBE", "PHONE COLOR");
        put("Farbe:", "Color:");
        put("SPRACHE", "LANGUAGE");
        put("Automatisch", "Automatic");
        put("STEUERUNG", "CONTROLS");
        put("Handy-Taste:", "Phone key:");
        put("Ändern: Optionen > Steuerung", "Change: Options > Controls");
        String[] colDe = {"Grün", "Blau", "Schwarz", "Rot", "Weiß", "Orange", "Magenta", "Hellblau", "Gelb", "Hellgrün", "Rosa", "Grau", "Hellgrau", "Türkis", "Lila", "Braun", "Gold", "Diamant", "Smaragd", "Netherit"};
        String[] colEn = {"Green", "Blue", "Black", "Red", "White", "Orange", "Magenta", "Light Blue", "Yellow", "Lime", "Pink", "Gray", "Light Gray", "Cyan", "Purple", "Brown", "Gold", "Diamond", "Emerald", "Netherite"};
        for (int i = 0; i < colDe.length; i++) put(colDe[i], colEn[i]);

        // ---- Blockruf ----
        put("Klingelt", "Ringing");
        put("Eingehender Anruf", "Incoming call");
        put("Anruf beendet", "Call ended");
        put("Sprachanruf verbunden", "Voice call connected");
        put("Ohne Ton", "No audio");
        put("Ablehnen", "Decline");
        put("Annehmen", "Accept");
        put("Auflegen", "Hang up");
        put("Kontakte", "Contacts");
        put("Verlauf", "Recents");
        put("Niemand sonst ist online. Spiele auf einem Server oder öffne deine Welt im LAN, um Freunde anzurufen.",
                "Nobody else is online. Play on a server or open your world to LAN to call friends.");
        put("Noch keine Anrufe.", "No calls yet.");
        put("Ausgehend", "Outgoing");
        put("Verpasst", "Missed");
        put("Eingehend", "Incoming");
        put("Anruf von %s", "Call from %s");
        put("Ruft %s an", "Calling %s");
        put("Anruf  %s", "Call  %s");
        put("Verbunden mit %s", "Connected with %s");
        put("Verpasster Anruf von %s", "Missed call from %s");
        put("%s ruft an!", "%s is calling!");
        put("Drücke %s zum Annehmen", "Press %s to answer");
        put("Anruf mit %s", "Call with %s");
        // vom Server
        put("Verbindung getrennt", "Disconnected");
        put("Aufgelegt", "Hung up");
        put("Nicht erreichbar", "Not reachable");
        put("Du kannst dich nicht selbst anrufen", "You can't call yourself");
        put("Du telefonierst schon.", "You're already on a call.");
        put("%s hat kein BlockPhone", "%s doesn't have BlockPhone");
        put("%s hat kein BlockPhone.", "%s doesn't have BlockPhone.");
        put("Besetzt", "Busy");
        put("Abgelehnt", "Declined");
        put("Ohne Ton: Beide brauchen die Mod Simple Voice Chat", "No audio: both players need the Simple Voice Chat mod");
        put("Verpasster Anruf", "Missed call");
        put("Keine Antwort", "No answer");
        put("%s ist offline. Die SMS wurde nicht zugestellt.", "%s is offline. The text was not delivered.");
        put("Warte kurz, bevor du wieder postest.", "Wait a moment before posting again.");

        // ---- Pixel-SMS ----
        put("Nachricht", "Message");
        put("Niemand sonst ist online. Auf einem Server kannst du hier anderen Spielern schreiben.",
                "Nobody else is online. On a server you can text other players here.");
        put("Online - schreib was!", "Online - say hi!");
        put("Du: %s", "You: %s");
        put("Noch keine Nachrichten", "No messages yet");
        put("Pixel-SMS von %s", "Pixel-SMS from %s");

        // ---- Crafttok ----
        put("Kommentar schreiben ...", "Write a comment ...");
        put("Beschreibung (z. B. #minecraft)", "Description (e.g. #minecraft)");
        put("Folge ich", "Following");
        put("Für dich", "For You");
        put("Originalton - %s", "Original sound - %s");
        put("Teilen", "Share");
        put("%s Kommentare", "%s comments");
        put("Verwerfen", "Discard");
        put("Posten", "Post");
        put("Dein Clip wird hochgeladen ...", "Uploading your clip ...");
        put("Zum Posten braucht der Server BlockPhone.", "The server needs BlockPhone for posting.");
        put("Link kopiert! (Naja, fast.)", "Link copied! (Well, almost.)");
        put("%s hat einen Clip gepostet", "%s posted a clip");
        put("Crafttok-Aufnahme startet ... (2 Sekunden)", "Crafttok recording starts ... (2 seconds)");
        // eingebaute Clips
        put("Wenn der Beat droppt... und ich auch gleich #tanzen #creeper", "When the beat drops... and so do I #dance #creeper");
        put("Steve: bitte nicht explodieren", "Steve: please don't explode");
        put("Alex: der hat mehr Rhythmus als ich", "Alex: he's got more rhythm than me");
        put("Zombie: Brains? Nein, Moves!", "Zombie: Brains? No, moves!");
        put("Erster Flug mit Elytra. Mama wäre stolz #schwein #fliegen", "First flight with elytra. Mom would be proud #pig #flying");
        put("Bauer_Hans: wo ist mein Schwein??", "Bauer_Hans: where is my pig??");
        put("Huhn42: when pigs fly - wörtlich", "Huhn42: when pigs fly - literally");
        put("Alex: Karotte als Lenkrad?", "Alex: a carrot as a steering wheel?");
        put("3 Stunden gegraben. ES HAT SICH GELOHNT #diamanten", "Dug for 3 hours. IT WAS WORTH IT #diamonds");
        put("Gänsehaut-Sound", "Goosebumps sound");
        put("Noob123: wie viele Y-Ebenen?", "Noob123: which Y level?");
        put("Steve: nicht in Lava fallen!", "Steve: don't fall into lava!");
        put("Miner49: Fortune III nicht vergessen", "Miner49: don't forget Fortune III");
        put("Kein Filter. Nur Minecraft. #sonnenuntergang #chill", "No filter. Just Minecraft. #sunset #chill");
        put("Alex: wunderschön", "Alex: beautiful");
        put("Phantom: ich komme gleich vorbei", "Phantom: I'll drop by soon");
        put("Fischer: perfekter Angelspot", "Fischer: perfect fishing spot");
        put("Kettenreaktion mit 8 TNT. Nicht nachmachen!! #boom", "Chain reaction with 8 TNT. Don't try this at home!! #boom");
        put("Nachbar: MEIN HAUS", "Neighbor: MY HOUSE");
        put("Creeper: respekt", "Creeper: respect");
        put("Steve: wo ist die Welt hin?", "Steve: where did the world go?");
        put("Hühner-Party um Mitternacht #huhn #party", "Chicken party at midnight #chicken #party");
        put("Gack Gack Song", "Cluck Cluck Song");
        put("Fuchs: ich bin eingeladen oder?", "Fox: I'm invited, right?");
        put("Bauer_Hans: so viele Eier", "Bauer_Hans: so many eggs");
        put("Alex: ich will mitfeiern", "Alex: I want to join the party");
        put("DIAMANTEN!", "DIAMONDS!");

        // ---- Minegram ----
        put("Kommentar hinzufügen ...", "Add a comment ...");
        put("Bildunterschrift schreiben ...", "Write a caption ...");
        put("Noch keine Beiträge", "No posts yet");
        put("Tippe oben rechts auf die Kamera und mach das erste Foto!", "Tap the camera in the top right and take the first photo!");
        put("Gefällt %s Mal", "%s likes");
        put("Alle %s Kommentare ansehen", "View all %s comments");
        put("Kommentare", "Comments");
        put("Noch keine Kommentare.", "No comments yet.");
        put("Neuer Beitrag", "New post");
        put("Dein Foto wird geteilt ...", "Sharing your photo ...");
        put("Geteilt! Alle auf dem Server sehen es schon.", "Shared! Everyone on the server can see it now.");
        put("%s hat ein Foto gepostet", "%s posted a photo");
        put("Minegram-Foto in ...", "Minegram photo in ...");

        // ---- Snake ----
        put("Punkte: %s   Rekord: %s", "Score: %s   Best: %s");
        put("Punkte: %s", "Score: %s");
        put("Nochmal", "Again");
        put("Steuern: Pfeiltasten oder WASD", "Controls: arrow keys or WASD");
        put("Goldene Äpfel geben 3 Punkte", "Golden apples give 3 points");

        // ---- Jump and Run ----
        put("Einfach", "Easy");
        put("Schwer", "Hard");
        put("breite Plattformen, kleine Lücken", "wide platforms, small gaps");
        put("mittlere Plattformen und Lücken", "medium platforms and gaps");
        put("schmale Plattformen, große Lücken", "narrow platforms, big gaps");
        put("Rakete! +%s", "Rocket! +%s");
        put("Münzen: %s", "Coins: %s");
        put("Wähle die Schwierigkeit", "Choose the difficulty");
        put("Laufen: A/D oder Pfeile   Springen: Leertaste/W", "Run: A/D or arrows   Jump: Space/W");
        put("Münzen: %s    Rekord (%s): %s", "Coins: %s    Best (%s): %s");
        put("Kontostand: %s Münzen - kauf damit Charaktere im Shop!", "Balance: %s coins - buy characters in the shop!");
        put("Neustart", "Restart");
        put("Schwierigkeit für die nächste Runde:", "Difficulty for the next round:");
        put("Gewählt", "Selected");
        put("Wählen", "Select");
        put("Seite %s/%s", "Page %s/%s");
        put("Musik", "Music");
        put("Effekte", "Effects");
        put("Charakter", "Character");
        put("Zum Shop", "To shop");
        put("Fertig", "Done");
        String[] chDe = {"Flitz", "Blubb", "Kater", "Hoppel", "Pflaume", "Minze", "Kirsche", "Schatten", "Kapitän", "Teufelchen", "Engel", "König", "Regenbogen"};
        String[] chEn = {"Zippy", "Bubbles", "Tomcat", "Hopper", "Plum", "Mint", "Cherry", "Shadow", "Captain", "Imp", "Angel", "King", "Rainbow"};
        for (int i = 0; i < chDe.length; i++) put(chDe[i], chEn[i]);
    }
}
