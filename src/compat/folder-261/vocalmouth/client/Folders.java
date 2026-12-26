package vocalmouth.client;

import java.nio.file.Path;
import net.minecraft.util.Util;

/** Membuka folder atau file dengan aplikasi bawaan sistem, untuk Minecraft 26.1 dan 26.2. */
final class Folders {
    private Folders() {}

    static void open(Path path) {
        Util.getPlatform().openPath(path);
    }
}
