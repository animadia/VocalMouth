package vocalmouth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import vocalmouth.core.Speech;
import vocalmouth.core.Viseme;

/** Gambar mulut 12x8 (setengah pixel kepala per kotak), 0 = transparan. */
public final class Mouths {
    public static final int W = 12, H = 8;
    private static final Map<String, int[]> BUILT_IN = new HashMap<>();
    private static final Map<String, int[]> OWN = new HashMap<>();
    private static final Set<String> WORDS = new HashSet<>();
    public static float offsetX, offsetY;

    static {
        put("A", "wkkttw", 8, false);
        put("I", "kwwk", 10, false);
        put("U", "lkkl", 4, true);
        put("E", "wktw", 8, false);
        put("O", "lkkkl", 6, true);
        put("MPB", "k", 6, false);
        put("NG", "wtw", 8, false);
        put("LAIN", "kwk", 6, false);
    }

    private Mouths() {}

    private static int colour(char c) {
        return switch (c) {
            case 'w' -> 0xFFEFE3CF;
            case 't' -> 0xFF8A1D0C;
            case 'l' -> 0xFF8A4228;
            default -> 0xFF1C0806;
        };
    }

    private static void put(String name, String rows, int width, boolean round) {
        int[] px = new int[W * H];
        int x0 = (W - width) / 2;
        for (int y = 0; y < rows.length(); y++) {
            boolean edge = round && (y == 0 || y == rows.length() - 1);
            for (int x = edge ? 1 : 0; x < width - (edge ? 1 : 0); x++) {
                char c = rows.charAt(y);
                boolean side = !edge && rows.length() > 1 && (c == 't' || round) && (x == 0 || x == width - 1);
                px[(y + 1) * W + x0 + x] = colour(side ? (round ? 'l' : 'k') : c);
            }
        }
        BUILT_IN.put(name, px);
    }

    public static Set<String> words() { return WORDS; }

    static Map<String, int[]> own() { return OWN; }

    /** Salinan gambar yang bisa diedit: milik sendiri, atau bawaan, atau kosong. */
    public static int[] editable(String name) {
        int[] px = OWN.get(name);
        if (px == null) px = BUILT_IN.get(name);
        return px == null ? new int[W * H] : px.clone();
    }

    public static void set(String name, int[] px) { OWN.put(name, px.clone()); }

    public static void reset(String name) { OWN.remove(name); }

    public static void addWord(String word) { WORDS.add(word); }

    public static void removeWord(String word) {
        WORDS.remove(word);
        OWN.remove(word);
    }

    /** Menulis gambar set saat ini ke config/vocalmouth.json (format sama dengan halaman uji). */
    public static boolean save() {
        Path file = VocalMouth.configDir.resolve("vocalmouth.json");
        try {
            JsonObject root = new JsonObject();
            if (Files.exists(file)) {
                try {
                    root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                } catch (RuntimeException broken) {
                    Files.copy(file, file.resolveSibling("vocalmouth.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            if (!root.has("D")) root.add("D", new JsonObject());
            JsonObject set = new JsonObject();
            for (var entry : OWN.entrySet()) {
                JsonArray list = new JsonArray();
                for (int argb : entry.getValue()) list.add(argb == 0 ? "" : String.format("#%06x", argb & 0xFFFFFF));
                JsonObject shape = new JsonObject();
                shape.addProperty("d", 0);
                shape.add("px", list);
                set.add(entry.getKey().equals("LAIN") ? "lain" : entry.getKey(), shape);
            }
            root.getAsJsonObject("D").add(Settings.who, set);
            JsonArray words = new JsonArray();
            WORDS.forEach(words::add);
            root.add("words", words);
            Files.writeString(file, root.toString());
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Gambar bawaan kembali untuk set ini; kata khusus dan gambarnya tetap. File lama jadi .bak. */
    static boolean defaults() {
        Path file = VocalMouth.configDir.resolve("vocalmouth.json");
        try {
            if (Files.exists(file)) {
                Files.copy(file, file.resolveSibling("vocalmouth.json.bak"), StandardCopyOption.REPLACE_EXISTING);
                JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                root.remove("cfg");
                Files.writeString(file, root.toString());
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
        OWN.keySet().retainAll(WORDS);
        offsetX = offsetY = 0;
        return save();
    }

    /** shapes = gambar buatan pemain itu; yang tidak ada memakai bawaan. */
    public static int[] pixels(Speech.Frame frame, Map<String, int[]> shapes) {
        String key = frame.special() != null ? frame.special() : frame.viseme().name();
        int[] px = shapes.get(key);
        if (px != null) return px;
        return frame.viseme() == Viseme.DIAM ? null : BUILT_IN.get(key);
    }

    /** Membaca config/vocalmouth.json: tempelan "Kode mulut pixel" dari halaman uji. */
    public static String load() {
        OWN.clear();
        WORDS.clear();
        offsetX = offsetY = 0;
        Path file = VocalMouth.configDir.resolve("vocalmouth.json");
        if (!Files.exists(file)) return "Belum ada config/vocalmouth.json, memakai mulut bawaan.";
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject set = root.getAsJsonObject("D").getAsJsonObject(Settings.who);
            // set yang belum pernah disimpan tidak boleh menghilangkan kata khusus
            if (set == null) set = new JsonObject();
            for (var entry : set.entrySet()) {
                var list = entry.getValue().getAsJsonObject().getAsJsonArray("px");
                if (list.size() != W * H) continue;
                int[] px = new int[W * H];
                for (int i = 0; i < px.length; i++) {
                    String hex = list.get(i).getAsString();
                    if (hex.matches("#[0-9a-fA-F]{6}")) px[i] = 0xFF000000 | Integer.parseInt(hex.substring(1), 16);
                }
                // nama di halaman: diam, A.., MPB, NG, lain, lalu kata khusus
                String name = entry.getKey().equals("lain") ? "LAIN" : entry.getKey();
                OWN.put(name, px);
            }
            if (root.has("words")) for (var w : root.getAsJsonArray("words")) WORDS.add(w.getAsString());
            if (root.has("cfg")) {
                JsonObject cfg = root.getAsJsonObject("cfg");
                if (cfg.has("x")) offsetX = cfg.get("x").getAsFloat();
                if (cfg.has("y")) offsetY = cfg.get("y").getAsFloat();
            }
            return "Config dimuat (" + Settings.who + ").";
        } catch (IOException | RuntimeException e) {
            return "Config rusak: " + e.getMessage();
        }
    }
}
