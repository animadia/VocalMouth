package vocalmouth.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vocalmouth.core.Speech;
import vocalmouth.core.Viseme;
import vocalmouth.core.VowelDetector;

/** Siapa yang sedang "bicara" dan bentuk mulutnya saat ini. */
public final class Talking {
    private record Sound(float level, Viseme shape, long time) {}

    private static final Map<UUID, VowelDetector> DETECTORS = new ConcurrentHashMap<>();
    /** Lama mulut ditahan setelah potongan suara terakhir; potongan datang tiap 20 ms. */
    private static final int HOLD = 100;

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
        long now = System.currentTimeMillis();
        Sound before = SOUNDS.get(player);
        // setelah jeda bicara, pengenal mulai dari awal
        if (before == null || now - before.time() > 300) DETECTORS.remove(player);
        Viseme shape;
        if (Settings.vowels) {
            VowelDetector detector = DETECTORS.computeIfAbsent(player, key -> new VowelDetector());
            synchronized (detector) {
                shape = detector.feed(audio);
            }
        } else {
            shape = level < .25f ? Viseme.LAIN : level < .55f ? Viseme.E : Viseme.A;
        }
        SOUNDS.put(player, new Sound(level, shape, now));
        var self = net.minecraft.client.Minecraft.getInstance().player;
        if (self != null && self.getUUID().equals(player)) {
            lastLevel = level;
            lastHeard = System.currentTimeMillis();
        }
    }

    private static Sound sound(UUID player) {
        Sound sound = SOUNDS.get(player);
        boolean active = Settings.voice && sound != null && System.currentTimeMillis() - sound.time() < HOLD && sound.level() > .08f;
        return active ? sound : null;
    }

    /** Volume suara yang sedang terdengar dari pemain ini, atau -1 kalau tidak bersuara. */
    public static float voiceLevel(UUID player) {
        Sound sound = player.equals(previewPlayer) ? null : sound(player);
        return sound == null ? -1 : sound.level();
    }

    /** Bentuk mulut dari suara, atau null kalau tidak bersuara. */
    public static Viseme voiceShape(UUID player) {
        Sound sound = sound(player);
        return sound == null ? null : sound.shape();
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
        Viseme voice = voiceShape(player);
        if (voice != null) return new Speech.Frame(voice, null, 1f);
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
