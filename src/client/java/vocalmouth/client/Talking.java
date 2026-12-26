package vocalmouth.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vocalmouth.core.Speech;
import vocalmouth.core.Viseme;

/** Siapa yang sedang "bicara" dan bentuk mulutnya saat ini. */
public final class Talking {
    private record Sound(float level, long time) {}

    private static final Map<UUID, Sound> SOUNDS = new ConcurrentHashMap<>();
    /** Volume mikrofon terakhir milik sendiri (0..1), ditampilkan di menu. */
    public static volatile float lastLevel;
    public static volatile long lastHeard;

    private record Line(List<Speech.Frame> frames, long start) {}

    private static final Map<UUID, Line> LINES = new ConcurrentHashMap<>();

    private Talking() {}

    public static void hear(UUID player, short[] audio) {
        if (audio == null || audio.length == 0) return;
        double sum = 0;
        for (short s : audio) sum += (double) s * s;
        float level = (float) Math.min(1, Math.sqrt(sum / audio.length) / 32768 * Settings.sensitivity * 2);
        SOUNDS.put(player, new Sound(level, System.currentTimeMillis()));
        var self = net.minecraft.client.Minecraft.getInstance().player;
        if (self != null && self.getUUID().equals(player)) {
            lastLevel = level;
            lastHeard = System.currentTimeMillis();
        }
    }

    /** Volume suara yang sedang terdengar dari pemain ini, atau -1 kalau tidak bersuara. */
    public static float voiceLevel(UUID player) {
        if (player.equals(previewPlayer)) return -1;
        Sound sound = SOUNDS.get(player);
        boolean active = Settings.voice && sound != null && System.currentTimeMillis() - sound.time() < 150 && sound.level() > .08f;
        return active ? sound.level() : -1;
    }

    /** Dipakai layar edit: paksa bentuk tertentu pada diri sendiri. null = tidak dipaksa. */
    public static UUID previewPlayer;
    public static Speech.Frame previewFrame;
    public static float previewOpen;

    public static void stopPreview() {
        previewPlayer = null;
        previewFrame = null;
    }

    public static void say(UUID player, String message) {
        var self = net.minecraft.client.Minecraft.getInstance().player;
        boolean own = self != null && self.getUUID().equals(player);
        var frames = Speech.frames(message, own ? Mouths.words() : Sync.words(player));
        if (!frames.isEmpty()) LINES.put(player, new Line(frames, System.currentTimeMillis()));
    }

    /** null kalau pemain sedang diam, sehingga wajah skin asli terlihat. */
    public static Speech.Frame current(UUID player) {
        if (player.equals(previewPlayer)) return previewFrame;
        Sound sound = SOUNDS.get(player);
        if (Settings.voice && sound != null && System.currentTimeMillis() - sound.time() < 150 && sound.level() > .08f) {
            Viseme shape = sound.level() < .25f ? Viseme.LAIN : sound.level() < .55f ? Viseme.E : Viseme.A;
            return new Speech.Frame(shape, null, 1f);
        }
        Line line = LINES.get(player);
        if (line == null) return null;
        float t = (System.currentTimeMillis() - line.start()) / Settings.speed;
        for (Speech.Frame f : line.frames()) {
            if (t < f.length()) return f;
            t -= f.length();
        }
        LINES.remove(player, line);
        return null;
    }
}
