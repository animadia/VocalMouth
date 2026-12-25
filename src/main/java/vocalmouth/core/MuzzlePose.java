package vocalmouth.core;

/** Gerak moncong furry: sudut dalam derajat, skala per sumbu. */
public record MuzzlePose(float upperDeg, float lowerDeg, float upperScaleX, float lowerScaleX, float lowerScaleZ) {
    /** Persentase skala vokal, sama dengan slider di halaman uji. */
    public record Scales(float ie, float uo, float m, float ng) {
        public static final Scales DEFAULT = new Scales(5, 4, 4, 3);
    }

    public static MuzzlePose of(Viseme v, float open, float maxUpper, float maxLower, Scales s) {
        float o = clamp(open, 0, 1);
        float both = v == Viseme.U || v == Viseme.O ? 1 - s.uo() / 100 : 1;
        return new MuzzlePose(
                o * clamp(maxUpper, 0, 12),
                o * clamp(maxLower, 0, 90),
                v == Viseme.I || v == Viseme.E ? 1 + s.ie() / 100 : both,
                v == Viseme.MPB ? 1 + s.m() / 100 : both,
                v == Viseme.NG ? 1 - s.ng() / 100 : 1);
    }

    private static float clamp(float x, float a, float b) { return Math.max(a, Math.min(b, x)); }
}
