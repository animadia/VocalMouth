package vocalmouth.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import vocalmouth.core.Muzzle;

/** Memuat dan menyimpan config/moncong.bbmodel; model bawaan kalau file tidak ada. */
public final class MuzzleModel {
    public static List<Muzzle.Cube> cubes = List.of();
    public static volatile List<Muzzle.Quad> quads = List.of();
    public static String status = "";
    private static List<Muzzle.Quad> fallback;

    private static String stamp = "";

    private MuzzleModel() {}

    /** Berubah setiap kali file ditulis ulang, juga oleh Blockbench. */
    private static String stamp() {
        try {
            var info = Files.readAttributes(file(), BasicFileAttributes.class);
            return info.lastModifiedTime().toMillis() + ":" + info.size();
        } catch (IOException missing) {
            return "";
        }
    }

    static Path file() {
        return VocalMouth.configDir.resolve("moncong.bbmodel");
    }

    public static String load() {
        stamp = stamp();
        if (Files.exists(file())) {
            try {
                return read();
            } catch (IOException | RuntimeException e) {
                loadBuiltIn();
                return status = "Moncong: file rusak, pakai bawaan";
            }
        }
        loadBuiltIn();
        return status = "Moncong: bawaan";
    }

    private static String read() throws IOException {
        String text = check(file());
        use(Muzzle.load(text));
        return status = Muzzle.rotatedFolder(text) ? "Moncong: rotasi folder diabaikan, putar kubusnya" : "Moncong: file sendiri";
    }

    /** Isi file kalau bisa dipakai sebagai moncong; melempar kalau tidak. */
    static String check(Path path) throws IOException {
        if (Files.size(path) > 4_000_000) throw new IOException("file lebih dari 4 MB");
        String text = Files.readString(path);
        Muzzle.load(text);
        return text;
    }

    /** Memuat ulang kalau file diubah dari luar game. File yang belum utuh tidak menghapus model lama. */
    static void watch() {
        String now = stamp();
        if (now.equals(stamp)) return;
        stamp = now;
        if (now.isEmpty()) {
            load();
            return;
        }
        try {
            read();
        } catch (IOException | RuntimeException e) {
            status = "Moncong: file belum bisa dibaca, model lama dipakai";
        }
    }

    /** Menulis model sekarang ke file aktif kalau belum ada, supaya bisa dibuka di Blockbench. */
    static void ensureFile() throws IOException {
        if (Files.exists(file())) return;
        Files.writeString(file(), Muzzle.save(cubes));
        stamp = stamp();
    }

    /** Model bawaan untuk pemain lain yang modelnya tidak ikut terkirim. */
    static List<Muzzle.Quad> builtIn() {
        if (fallback == null) {
            try (InputStream in = MuzzleModel.class.getResourceAsStream("/assets/vocalmouth/moncong.bbmodel")) {
                fallback = Muzzle.read(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException | RuntimeException e) {
                fallback = List.of();
            }
        }
        return fallback;
    }

    public static void loadBuiltIn() {
        try (InputStream in = MuzzleModel.class.getResourceAsStream("/assets/vocalmouth/moncong.bbmodel")) {
            use(Muzzle.load(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
        } catch (IOException | RuntimeException e) {
            use(List.of());
        }
    }

    private static void use(List<Muzzle.Cube> list) {
        cubes = list;
        rebuild();
    }

    public static void rebuild() {
        quads = Muzzle.quads(cubes);
    }

    /** File lama disalin ke moncong.bbmodel.bak sebelum ditimpa. */
    public static boolean save() {
        try {
            if (Files.exists(file())) {
                Files.copy(file(), file().resolveSibling("moncong.bbmodel.bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.writeString(file(), Muzzle.save(cubes));
            stamp = stamp();
            status = "Moncong: file sendiri";
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
