package vocalmouth.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Pengaturan dari menu, disimpan di config/vocalmouth.properties. */
public final class Settings {
    public static boolean chat = true, voice = true, front = true;
    public static String who = "cowo";
    public static int x = 0, y = 0;            // langkah seperempat pixel, y positif = naik
    public static int sensitivity = 5;         // 1..10
    public static int speed = 260;             // milidetik per suku kata

    private Settings() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("vocalmouth.properties");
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
        chat = Boolean.parseBoolean(p.getProperty("chat", "true"));
        voice = Boolean.parseBoolean(p.getProperty("voice", "true"));
        front = Boolean.parseBoolean(p.getProperty("front", "true"));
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

    public static void save() {
        Properties p = new Properties();
        p.setProperty("chat", "" + chat);
        p.setProperty("voice", "" + voice);
        p.setProperty("front", "" + front);
        p.setProperty("who", who);
        p.setProperty("x", "" + x);
        p.setProperty("y", "" + y);
        p.setProperty("sensitivity", "" + sensitivity);
        p.setProperty("speed", "" + speed);
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, "VocalMouth");
        } catch (IOException ignored) {
            // pengaturan tetap berlaku sampai game ditutup
        }
    }
}
