package vocalmouth.client;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import vocalmouth.core.Muzzle;

/** Preset yang sedang dipakai, apakah sudah disimpan, dan judul di atas semua layar. */
final class Workspace {
    private static boolean saved;
    private static long checked;

    private Workspace() {}

    /** Sidik tampilan sekarang; berubah kalau ada yang diedit. */
    private static String signature() {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            add(digest, Settings.appearance());
            add(digest, Mouths.offsetX + " " + Mouths.offsetY);
            add(digest, new TreeSet<>(Mouths.words()).toString());
            for (var shape : new TreeMap<>(Mouths.own()).entrySet()) {
                add(digest, shape.getKey());
                add(digest, shape.getValue());
            }
            for (Muzzle.Cube c : MuzzleModel.cubes) {
                add(digest, c.name + " " + c.group);
                for (double v : new double[] {c.x, c.y, c.z, c.w, c.h, c.d, c.rx, c.ry, c.rz, c.px, c.py, c.pz}) {
                    add(digest, Math.round(v * 100) + ";");
                }
                for (int[] face : c.faces) add(digest, face);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static void add(MessageDigest digest, String text) {
        digest.update(text.getBytes(StandardCharsets.UTF_8));
    }

    private static void add(MessageDigest digest, int[] pixels) {
        var bytes = ByteBuffer.allocate(pixels.length * 4);
        for (int pixel : pixels) bytes.putInt(pixel);
        digest.update(bytes.array());
    }

    /** Tampilan sekarang sama dengan isi preset bernama ini. */
    static void mark(String name) {
        Settings.preset = name;
        Settings.savedSignature = signature();
        Settings.save();
        checked = 0;
    }

    static void forget() {
        mark("");
    }

    private static boolean saved() {
        long now = System.currentTimeMillis();
        if (now - checked > 300) {
            checked = now;
            saved = !Settings.preset.isEmpty() && Library.presets().exists(Settings.preset)
                    && signature().equals(Settings.savedSignature);
        }
        return saved;
    }

    /** Pojok kiri atas: tersimpan atau belum. Tengah atas: nama preset yang dipakai. */
    static void header(GuiGraphicsExtractor graphics, Font font, int width) {
        boolean ok = saved();
        String state = "\u25cf " + (ok ? T.t("saved") : T.t("unsaved"));
        graphics.text(font, state, 4, 4, ok ? 0xFF6FE06F : 0xFFFFC94A, true);
        String title = T.t("preset", Settings.preset.isEmpty() ? T.t("preset.none") : Settings.preset);
        int x = Math.max(font.width(state) + 12, (width - font.width(title)) / 2);
        graphics.text(font, title, x, 4, 0xFFFFFFFF, true);
    }
}
