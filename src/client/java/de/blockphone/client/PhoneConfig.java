package de.blockphone.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Was das Handy dauerhaft speichert (config/blockphone.json). */
public final class PhoneConfig {
    public int color = 0;
    public boolean keyFixed = false;
    /** "en" (Standard), "de" oder "auto" (wie Minecraft) */
    public String lang = "en";

    // Jump and Run
    public int jrWallet = 0;
    public List<Integer> jrOwned = new ArrayList<>(List.of(0));
    public int jrChar = 0;
    public int jrMusic = 60;
    public int jrSfx = 80;
    public String jrLevel = "normal";
    public Map<String, Integer> jrBest = new HashMap<>();

    // Snake
    public int snakeBest = 0;

    // SMS: Server -> Kontakt -> Nachrichten
    public Map<String, Map<String, List<Sms>>> sms = new HashMap<>();

    public static final class Sms {
        public boolean me;
        public String text;
        public long time;

        public Sms() {}

        public Sms(boolean me, String text, long time) {
            this.me = me;
            this.text = text;
            this.time = time;
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PhoneConfig instance;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("blockphone.json");
    }

    public static PhoneConfig get() {
        if (instance == null) {
            try (Reader r = Files.newBufferedReader(path())) {
                instance = GSON.fromJson(r, PhoneConfig.class);
            } catch (Exception e) {
                instance = null;
            }
            if (instance == null) instance = new PhoneConfig();
            instance.fix();
        }
        return instance;
    }

    private void fix() {
        if (jrOwned == null) jrOwned = new ArrayList<>(List.of(0));
        if (!jrOwned.contains(0)) jrOwned.add(0);
        if (jrBest == null) jrBest = new HashMap<>();
        if (sms == null) sms = new HashMap<>();
        if (jrLevel == null) jrLevel = "normal";
        if (!"de".equals(lang) && !"auto".equals(lang)) lang = "en";
        if (color < 0 || color >= PhoneColors.ALL.length) color = 0;
    }

    public void save() {
        try {
            Files.createDirectories(path().getParent());
            try (Writer w = Files.newBufferedWriter(path())) {
                GSON.toJson(this, w);
            }
        } catch (Exception ignored) {
        }
    }
}
