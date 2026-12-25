package vocalmouth.core;

/** Bentuk mulut. open = seberapa terbuka saat digerakkan teks (0..1). */
public enum Viseme {
    DIAM(0f), A(1f), I(.4f), U(.45f), E(.6f), O(.8f), MPB(0f), NG(.2f), LAIN(.3f);

    public final float open;

    Viseme(float open) { this.open = open; }
}
