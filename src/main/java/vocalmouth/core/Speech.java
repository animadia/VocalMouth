package vocalmouth.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mengubah pesan chat menjadi urutan bentuk mulut per suku kata. */
public final class Speech {
    /** length dalam satuan "satu suku kata". special = null kalau bukan kata khusus. open = bukaan 0..1. */
    public record Frame(Viseme viseme, String special, float length, float open) {
        public Frame(Viseme viseme, String special, float length) {
            this(viseme, special, length, viseme.open);
        }
    }

    // dua jenis e: taling (é) terbuka lebar, pepet (ê) hampir tertutup; "e" biasa di tengahnya
    private static final String TALING = "é", PEPET = "ê";

    private static final Pattern WORD = Pattern.compile("[a-zéê]+");
    private static final Pattern UNIT = Pattern.compile("ng|ny|[a-zéê]");

    private Speech() {}

    /** Huruf kecil; semua tanda pada e disatukan menjadi é (taling) atau ê (pepet). */
    static String normalize(String message) {
        return Normalizer.normalize(message, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
                .replaceAll("[éèëēẽ]", TALING).replaceAll("[êěə]", PEPET);
    }

    /**
     * "eu" dibaca e pepet (bereskeun jadi "bereskên"), kecuali pada kata Indonesia yang dibaca e-u:
     * awalan ke-/se- sebelum u (keuangan, seumur), reuni, dan museum.
     */
    private static String joinEu(String word) {
        boolean split = word.length() > 4 && !word.endsWith("keun") && (word.startsWith("keu") || word.startsWith("seu"));
        if (split || word.startsWith("reuni") || word.startsWith("museum")) return word;
        return word.replace("eu", PEPET);
    }

    public static List<List<String>> syllables(String word) {
        List<String> u = new ArrayList<>();
        Matcher m = UNIT.matcher(word.toLowerCase(Locale.ROOT));
        while (m.find()) u.add(m.group());
        List<Integer> vowels = new ArrayList<>();
        for (int i = 0; i < u.size(); i++) if (isVowel(u.get(i))) vowels.add(i);
        List<List<String>> out = new ArrayList<>();
        int start = 0;
        for (int k = 0; k + 1 < vowels.size(); k++) {
            int gap = vowels.get(k + 1) - vowels.get(k) - 1;
            int cut = vowels.get(k) + 1 + (gap > 1 ? 1 : 0);
            out.add(u.subList(start, cut));
            start = cut;
        }
        if (!u.isEmpty()) out.add(u.subList(start, u.size()));
        return out;
    }

    public static List<Frame> frames(String message, Set<String> specialWords) {
        List<Frame> out = new ArrayList<>();
        Matcher words = WORD.matcher(normalize(message));
        while (words.find()) {
            if (!out.isEmpty()) out.add(new Frame(Viseme.DIAM, null, .5f));
            String word = words.group();
            if (specialWords.contains(word)) {
                out.add(new Frame(Viseme.DIAM, word, 1.5f));
                continue;
            }
            for (List<String> s : syllables(joinEu(word))) addSyllable(out, s);
        }
        return out;
    }

    private static void addSyllable(List<Frame> out, List<String> s) {
        int i = 0;
        while (i < s.size() && !isVowel(s.get(i))) i++;
        String end = s.get(s.size() - 1);
        if (i == s.size()) {
            out.add(new Frame(shape(end), null, 1f));
            return;
        }
        if (s.subList(0, i).stream().anyMatch(Speech::isLips)) out.add(new Frame(Viseme.MPB, null, .3f));
        else if (i > 0) out.add(new Frame(Viseme.LAIN, null, .2f));
        boolean coda = i < s.size() - 1 && (end.equals("ng") || isLips(end));
        String vowel = s.get(i);
        Viseme shape = shape(vowel);
        float open = vowel.equals(TALING) ? .7f : vowel.equals(PEPET) ? .4f : shape.open;
        out.add(new Frame(shape, null, coda ? .6f : 1f, open));
        if (coda) out.add(new Frame(shape(end), null, .5f));
    }

    private static boolean isVowel(String c) { return c.length() == 1 && "aiueoéê".contains(c); }

    private static boolean isLips(String c) { return c.length() == 1 && "mpb".contains(c); }

    private static Viseme shape(String c) {
        if (c.equals(TALING) || c.equals(PEPET)) return Viseme.E;
        if (isVowel(c)) return Viseme.valueOf(c.toUpperCase(Locale.ROOT));
        if (isLips(c)) return Viseme.MPB;
        return c.equals("ng") ? Viseme.NG : Viseme.LAIN;
    }
}
