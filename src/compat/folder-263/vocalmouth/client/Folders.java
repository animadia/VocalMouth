package vocalmouth.client;

import java.nio.file.Path;
import com.mojang.blaze3d.Blaze3D;

/** Membuka folder atau file dengan aplikasi bawaan sistem, untuk Minecraft 26.3 ke atas. */
final class Folders {
    private Folders() {}

    static void open(Path path) {
        Blaze3D.openPath(path);
    }
}
