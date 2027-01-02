package vocalmouth.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Pengaturan dari menu, disimpan di config/vocalmouth.properties. */
public final class Settings {
    public static boolean vowels = false;   // bentuk mulut mengikuti vokal suara
    public static boolean chat = true, voice = true, front = true, furry = false;
    public static int upper = 8, lower = 30;      // batas buka moncong (derajat)
    public static int z1 = 0, z2 = 0;            // maju/mundur, langkah seperempat pixel
    public static String who = "cowo";
    public static int x = 0, y = 0;            // langkah seperempat pixel, y positif = naik
    public static int sensitivity = 5;         // 1..10
    public static int speed = 260;             // milidetik per suku kata

    public static final String DEFAULT_TEXT = "Buat apa sarjana kalau ga makan";
    public static String text = DEFAULT_TEXT;

    public static int ie = 5, uo = 4, m = 4, ng = 3;   // skala vokal moncong (%)

    public static int size = 100;   // ukuran mulut pixel (%)

    public static boolean share = true;   // bagikan tampilan ke pemain lain

    static String preset = "", savedSignature = "";

    private Settings() {}

    private static Path file() {
        return VocalMouth.configDir.resolve("vocalmouth.properties");
    }

    public static void load() {
        Properties p = new Properties();
        if (Files.exists(file())) {
            try (Reader in = Files.newBufferedReader(file())) {
                p.load(in);
            } catch (IOException ignored) {
                return;
            }
        }
        parse(p);
    }

    private static void parse(Properties p) {
        chat = Boolean.parseBoolean(p.getProperty("chat", "true"));
        voice = Boolean.parseBoolean(p.getProperty("voice", "true"));
        vowels = Boolean.parseBoolean(p.getProperty("voiceVowels", "false"));
        front = Boolean.parseBoolean(p.getProperty("front", "true"));
        furry = Boolean.parseBoolean(p.getProperty("furry", "false"));
        upper = number(p, "upper", 8, 0, 12);
        lower = number(p, "lower", 30, 0, 90);
        z1 = number(p, "z1", 0, -8, 8);
        z2 = number(p, "z2", 0, -8, 8);
        ie = number(p, "ie", 5, 0, 40);
        uo = number(p, "uo", 4, 0, 40);
        m = number(p, "m", 4, 0, 40);
        ng = number(p, "ng", 3, 0, 40);
        size = number(p, "size", 100, 30, 150);
        share = Boolean.parseBoolean(p.getProperty("share", "true"));
        text = p.getProperty("text", DEFAULT_TEXT);
        preset = vocalmouth.core.Presets.clean(p.getProperty("preset", ""));
        savedSignature = p.getProperty("savedSignature", "");
        who = "cewe".equals(p.getProperty("who")) ? "cewe" : "cowo";
        x = number(p, "x", 0, -8, 8);
        y = number(p, "y", 0, -8, 8);
        sensitivity = number(p, "sensitivity", 5, 1, 10);
        speed = number(p, "speed", 260, 140, 500);
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, "" + fallback))));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Pengaturan tampilan yang ikut disimpan di preset; sisanya milik pemain. */
    private static final String[] APPEARANCE = {
        "furry", "front", "who", "upper", "lower", "z1", "z2", "ie", "uo", "m", "ng", "size", "x", "y"
    };

    public static void save() {
        try (Writer out = Files.newBufferedWriter(file())) {
            all().store(out, "VocalMouth");
        } catch (IOException ignored) {
            // pengaturan tetap berlaku sampai game ditutup
        }
    }

    /** Nilai pengaturan tampilan sebagai satu teks. */
    static String appearance() {
        Properties p = all();
        StringBuilder out = new StringBuilder();
        for (String key : APPEARANCE) out.append(key).append('=').append(p.getProperty(key)).append(';');
        return out.toString();
    }

    /** Mengembalikan angka pengaturan mode yang sedang dipakai ke bawaan. */
    static void defaults() {
        if (furry) {
            upper = 8;
            lower = 30;
            z1 = z2 = 0;
            ie = 5;
            uo = 4;
            m = 4;
            ng = 3;
        } else {
            front = true;
            x = y = 0;
            size = 100;
        }
        save();
    }

    static void savePreset(Path target) throws IOException {
        Properties current = all(), out = new Properties();
        for (String key : APPEARANCE) out.setProperty(key, current.getProperty(key));
        try (Writer writer = Files.newBufferedWriter(target)) {
            out.store(writer, "VocalMouth preset");
        }
    }

    static void loadPreset(Path source) throws IOException {
        if (!Files.isRegularFile(source)) return;
        Properties saved = new Properties(), merged = all();
        try (Reader in = Files.newBufferedReader(source)) {
            saved.load(in);
        }
        for (String key : APPEARANCE) {
            if (saved.containsKey(key)) merged.setProperty(key, saved.getProperty(key));
        }
        parse(merged);
        save();
    }

    private static Properties all() {
        Properties p = new Properties();
        p.setProperty("chat", "" + chat);
        p.setProperty("voice", "" + voice);
        p.setProperty("voiceVowels", "" + vowels);
        p.setProperty("front", "" + front);
        p.setProperty("furry", "" + furry);
        p.setProperty("upper", "" + upper);
        p.setProperty("lower", "" + lower);
        p.setProperty("z1", "" + z1);
        p.setProperty("z2", "" + z2);
        p.setProperty("who", who);
        p.setProperty("text", text);
        p.setProperty("preset", preset);
        p.setProperty("savedSignature", savedSignature);
        p.setProperty("share", "" + share);
        p.setProperty("size", "" + size);
        p.setProperty("ie", "" + ie);
        p.setProperty("uo", "" + uo);
        p.setProperty("m", "" + m);
        p.setProperty("ng", "" + ng);
        p.setProperty("x", "" + x);
        p.setProperty("y", "" + y);
        p.setProperty("sensitivity", "" + sensitivity);
        p.setProperty("speed", "" + speed);
        return p;
    }
}
