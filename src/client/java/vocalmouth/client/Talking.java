package vocalmouth.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vocalmouth.core.Speech;

/** Siapa yang sedang "bicara" dan bentuk mulutnya saat ini. */
public final class Talking {
    private static final float UNIT_MS = 260f;

    private record Line(List<Speech.Frame> frames, long start) {}

    private static final Map<UUID, Line> LINES = new ConcurrentHashMap<>();

    private Talking() {}

    public static void say(UUID player, String message) {
        var frames = Speech.frames(message, Mouths.words());
        if (!frames.isEmpty()) LINES.put(player, new Line(frames, System.currentTimeMillis()));
    }

    /** null kalau pemain sedang diam, sehingga wajah skin asli terlihat. */
    public static Speech.Frame current(UUID player) {
        Line line = LINES.get(player);
        if (line == null) return null;
        float t = (System.currentTimeMillis() - line.start()) / UNIT_MS;
        for (Speech.Frame f : line.frames()) {
            if (t < f.length()) return f;
            t -= f.length();
        }
        LINES.remove(player, line);
        return null;
    }
}
