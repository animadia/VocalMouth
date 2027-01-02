package vocalmouth.core;

/**
 * Menebak vokal dari suara mikrofon lewat dua resonansi pertama (formant F1 dan F2), dihitung dengan LPC.
 * Masukan: PCM 16-bit mono 48 kHz seperti dari Simple Voice Chat. Satu objek per pembicara.
 * Hasil: A, I, U, E, O, atau LAIN (desis dan bunyi tanpa nada).
 */
public final class VowelDetector {
    private static final int STEP = 4, RATE = 48000 / STEP;   // 12 kHz cukup untuk formant
    private static final int TAPS = 33, WINDOW = 360, ORDER = 14;   // 30 ms
    private static final double[] FIR = new double[TAPS];
    private static final double[] HAMMING = new double[WINDOW];

    /** vokal, F1, F2: suara rendah lalu suara tinggi; E punya dua lagi untuk e pepet. */
    private static final Object[][] TARGETS = {
        {Viseme.A, 750, 1300}, {Viseme.A, 900, 1550},
        {Viseme.I, 290, 2250}, {Viseme.I, 340, 2700},
        {Viseme.U, 320, 800}, {Viseme.U, 380, 920},
        {Viseme.E, 470, 1900}, {Viseme.E, 550, 2300}, {Viseme.E, 500, 1450}, {Viseme.E, 580, 1700},
        {Viseme.O, 500, 900}, {Viseme.O, 580, 1050},
    };

    static {
        double sum = 0;
        for (int i = 0; i < TAPS; i++) {
            double t = i - (TAPS - 1) / 2.0, cut = 5000.0 / 48000;
            double sinc = t == 0 ? 2 * cut : Math.sin(2 * Math.PI * cut * t) / (Math.PI * t);
            FIR[i] = sinc * (.54 - .46 * Math.cos(2 * Math.PI * i / (TAPS - 1)));
            sum += FIR[i];
        }
        for (int i = 0; i < TAPS; i++) FIR[i] /= sum;
        for (int i = 0; i < WINDOW; i++) HAMMING[i] = .54 - .46 * Math.cos(2 * Math.PI * i / (WINDOW - 1));
    }

    private final double[] tail = new double[TAPS];
    private final double[] window = new double[WINDOW];
    private int phase;
    private Viseme shown = Viseme.LAIN;
    /** Empat tebakan terakhir, yang terbaru di depan. */
    private final Viseme[] recent = new Viseme[4];

    /** Proses satu potongan audio (biasanya 20 ms) dan kembalikan bentuk mulut saat ini. */
    public Viseme feed(short[] audio) {
        for (short sample : audio) {
            System.arraycopy(tail, 1, tail, 0, TAPS - 1);
            tail[TAPS - 1] = sample / 32768.0;
            if (++phase < STEP) continue;
            phase = 0;
            double out = 0;
            for (int i = 0; i < TAPS; i++) out += tail[i] * FIR[i];
            System.arraycopy(window, 1, window, 0, WINDOW - 1);
            window[WINDOW - 1] = out;
        }
        System.arraycopy(recent, 0, recent, 1, recent.length - 1);
        recent[0] = classify(window);
        shown = settle(recent[0]);
        return shown;
    }

    /**
     * Supaya mulut tidak berkedip: pindah vokal perlu 3 dari 4 potongan terakhir, dan jeda tanpa nada
     * (konsonan pendek) baru terlihat setelah 4 berturut-turut. Vokal pertama cukup 2 potongan.
     */
    private Viseme settle(Viseme now) {
        if (now == shown) return shown;
        if (shown == Viseme.LAIN && now == recent[1]) return now;
        int same = 0;
        for (Viseme v : recent) if (v == now) same++;
        return same >= (now == Viseme.LAIN ? 4 : 3) ? now : shown;
    }

    private static Viseme classify(double[] x) {
        if (!voiced(x)) return Viseme.LAIN;
        double[] formants = formants(x);
        if (formants == null) return Viseme.LAIN;
        Viseme best = Viseme.LAIN;
        double score = Double.MAX_VALUE;
        for (Object[] t : TARGETS) {
            double a = Math.log(formants[0] / (int) t[1]), b = Math.log(formants[1] / (int) t[2]);
            double d = 1.5 * a * a + b * b;
            if (d < score) {
                score = d;
                best = (Viseme) t[0];
            }
        }
        return best;
    }

    /** Ada nada (pita suara bergetar): sinyal berulang pada 70 sampai 400 Hz. */
    private static boolean voiced(double[] x) {
        for (int lag = RATE / 400; lag <= RATE / 70; lag++) {
            double cross = 0, a = 0, b = 0;
            for (int i = lag; i < x.length; i++) {
                cross += x[i] * x[i - lag];
                a += x[i] * x[i];
                b += x[i - lag] * x[i - lag];
            }
            if (cross > .4 * Math.sqrt(a * b) && a > 0) return true;
        }
        return false;
    }

    /** {F1, F2} dalam Hz, atau null kalau tidak ada puncak yang jelas. */
    static double[] formants(double[] x) {
        double[] w = new double[x.length];
        for (int i = 1; i < x.length; i++) w[i] = (x[i] - .97 * x[i - 1]) * HAMMING[i];
        double[] r = new double[ORDER + 1];
        for (int lag = 0; lag <= ORDER; lag++) {
            for (int i = lag; i < w.length; i++) r[lag] += w[i] * w[i - lag];
        }
        if (r[0] <= 1e-9) return null;
        r[0] *= 1.0001;
        // Levinson-Durbin
        double[] a = new double[ORDER + 1];
        a[0] = 1;
        double error = r[0];
        for (int n = 1; n <= ORDER; n++) {
            double k = r[n];
            for (int i = 1; i < n; i++) k += a[i] * r[n - i];
            k = -k / error;
            double[] next = a.clone();
            for (int i = 1; i < n; i++) next[i] = a[i] + k * a[n - i];
            next[n] = k;
            a = next;
            error *= 1 - k * k;
            if (error <= 0) return null;
        }
        // puncak selubung spektrum = lembah |A(f)|
        double[] found = new double[2];
        int count = 0;
        double before = 0, previous = 0;
        for (int hz = 180; hz <= 3400 && count < 2; hz += 15) {
            double re = 0, im = 0;
            for (int i = 0; i <= ORDER; i++) {
                double angle = 2 * Math.PI * hz * i / RATE;
                re += a[i] * Math.cos(angle);
                im -= a[i] * Math.sin(angle);
            }
            double level = -Math.log(re * re + im * im);
            if (hz > 210 && previous > before && previous >= level) found[count++] = hz - 15;
            before = previous;
            previous = level;
        }
        if (count == 0) return null;
        // dua formant yang berdempetan (u, o) terbaca sebagai satu puncak
        if (count == 1) found[1] = found[0] * 1.8;
        return found;
    }
}
