package vocalmouth.client;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import vocalmouth.core.Muzzle;

/** Memuat config/moncong.bbmodel, atau model bawaan kalau tidak ada. */
public final class MuzzleModel {
    public static volatile List<Muzzle.Quad> quads = List.of();
    public static String status = "";

    private MuzzleModel() {}

    public static String load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("moncong.bbmodel");
        if (Files.exists(file)) {
            try {
                if (Files.size(file) > 4_000_000) throw new IOException("file lebih dari 4 MB");
                quads = Muzzle.read(Files.readString(file));
                return status = "Moncong: file sendiri";
            } catch (IOException | RuntimeException e) {
                loadBuiltIn();
                return status = "Moncong: file rusak, pakai bawaan";
            }
        }
        loadBuiltIn();
        return status = "Moncong: bawaan";
    }

    private static void loadBuiltIn() {
        try (InputStream in = MuzzleModel.class.getResourceAsStream("/assets/vocalmouth/moncong.bbmodel")) {
            quads = Muzzle.read(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            quads = List.of();
        }
    }
}
