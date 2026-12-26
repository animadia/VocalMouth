package vocalmouth.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import vocalmouth.core.Muzzle;

/** Memuat dan menyimpan config/moncong.bbmodel; model bawaan kalau file tidak ada. */
public final class MuzzleModel {
    public static List<Muzzle.Cube> cubes = List.of();
    public static volatile List<Muzzle.Quad> quads = List.of();
    public static String status = "";
    private static List<Muzzle.Quad> fallback;

    private MuzzleModel() {}

    private static Path file() {
        return VocalMouth.configDir.resolve("moncong.bbmodel");
    }

    public static String load() {
        if (Files.exists(file())) {
            try {
                if (Files.size(file()) > 4_000_000) throw new IOException("file lebih dari 4 MB");
                use(Muzzle.load(Files.readString(file())));
                return status = "Moncong: file sendiri";
            } catch (IOException | RuntimeException e) {
                loadBuiltIn();
                return status = "Moncong: file rusak, pakai bawaan";
            }
        }
        loadBuiltIn();
        return status = "Moncong: bawaan";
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
            status = "Moncong: file sendiri";
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
