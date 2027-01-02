package vocalmouth.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mengubah pesan chat bahasa Indonesia menjadi urutan bentuk mulut per suku kata.
 * é è ë ē = e taling (terbuka), ê ě ə dan "eu" = e pepet (lebih sempit), e biasa di tengahnya.
 */
public final class Speech {
    /** length dalam satuan "satu suku kata". special = null kalau bukan kata khusus. open = bukaan 0..1. */
    public record Frame(Viseme viseme, String special, float length, float open) {
        public Frame(Viseme viseme, String special, float length) {
            this(viseme, special, length, viseme.open);
        }
    }

    private static final String TALING = "é", PEPET = "ê";
    private static final Pattern WORD = Pattern.compile("[a-zéê]+|[0-9]+");
    private static final Pattern UNIT = Pattern.compile("ng|ny|sy|kh|[a-zéê]");
    private static final Pattern THOUSANDS = Pattern.compile("(?<=[0-9])\\.(?=[0-9]{3}(?![0-9]))");
    private static final int MAX_FRAMES = 600;

    private static final Map<String, String> SHORT = Map.ofEntries(
            Map.entry("yg", "yang"), Map.entry("dgn", "dengan"), Map.entry("gk", "gak"), Map.entry("tdk", "tidak"),
            Map.entry("sdh", "sudah"), Map.entry("udh", "udah"), Map.entry("blm", "belum"), Map.entry("krn", "karena"),
            Map.entry("utk", "untuk"), Map.entry("bgt", "banget"), Map.entry("jgn", "jangan"), Map.entry("sy", "saya"),
            Map.entry("org", "orang"), Map.entry("bs", "bisa"), Map.entry("tp", "tapi"), Map.entry("jd", "jadi"),
            Map.entry("gmn", "gimana"), Map.entry("knp", "kenapa"), Map.entry("lg", "lagi"), Map.entry("sm", "sama"),
            Map.entry("aj", "aja"), Map.entry("bkn", "bukan"), Map.entry("trs", "terus"), Map.entry("dl", "dulu"));

    /** Nama huruf, untuk singkatan tanpa vokal seperti "tv" atau "wkwk". */
    private static final String[] LETTERS = {
        "a", "be", "ce", "de", "e", "ef", "ge", "ha", "i", "je", "ka", "el", "em",
        "en", "o", "pe", "ki", "er", "es", "te", "u", "fe", "we", "eks", "ye", "zet"
    };
    private static final String[] DIGITS = {
        "nol", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"
    };

    private Speech() {}

    /** Huruf kecil; tanda pada e dipertahankan artinya, tanda pada huruf lain dibuang. */
    static String normalize(String message) {
        String text = Normalizer.normalize(message, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        text = text.replaceAll("[éèëēẽ]", "\u0001").replaceAll("[êěə]", "\u0002");
        text = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        text = text.replace("\u0001", TALING).replace("\u0002", PEPET);
        text = text.replaceAll("(?<=[a-zéê])['’](?=[a-zéê])", "");
        return THOUSANDS.matcher(text).replaceAll("");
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

    /** Bilangan dalam kata; angka yang sangat panjang dibaca satu per satu. */
    static String number(String digits) {
        if (digits.length() > 12 || (digits.length() > 1 && digits.charAt(0) == '0')) {
            StringBuilder out = new StringBuilder();
            for (char c : digits.toCharArray()) out.append(DIGITS[c - '0']).append(' ');
            return out.toString().strip();
        }
        long value = Long.parseLong(digits);
        return value == 0 ? DIGITS[0] : spoken(value);
    }

    private static String spoken(long n) {
        if (n == 0) return "";
        if (n < 12) return DIGITS[(int) n];
        if (n < 20) return DIGITS[(int) n - 10] + " belas";
        if (n < 100) return (DIGITS[(int) (n / 10)] + " puluh " + spoken(n % 10)).strip();
        if (n < 200) return ("seratus " + spoken(n - 100)).strip();
        if (n < 1000) return (DIGITS[(int) (n / 100)] + " ratus " + spoken(n % 100)).strip();
        if (n < 2000) return ("seribu " + spoken(n - 1000)).strip();
        if (n < 1_000_000) return (spoken(n / 1000) + " ribu " + spoken(n % 1000)).strip();
        if (n < 1_000_000_000) return (spoken(n / 1_000_000) + " juta " + spoken(n % 1_000_000)).strip();
        return (spoken(n / 1_000_000_000) + " miliar " + spoken(n % 1_000_000_000)).strip();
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
        while (words.find() && out.size() < MAX_FRAMES) {
            String word = words.group();
            if (!Character.isDigit(word.charAt(0))) {
                word(out, word, specialWords);
                continue;
            }
            for (String part : number(word).split(" ")) word(out, part, specialWords);
        }
        return out;
    }

    private static void word(List<Frame> out, String word, Set<String> specialWords) {
        if (!out.isEmpty()) out.add(new Frame(Viseme.DIAM, null, .5f));
        if (specialWords.contains(word)) {
            out.add(new Frame(Viseme.DIAM, word, 1.5f));
            return;
        }
        // huruf yang dipanjangkan (iyaaaa) dibaca sekali tetapi lebih lama
        float stretch = 0;
        Matcher long_ = Pattern.compile("(.)\\1{2,}").matcher(word);
        if (long_.find()) {
            stretch = Math.min(1.5f, (long_.end() - long_.start() - 1) * .3f);
            word = word.replaceAll("(.)\\1{2,}", "$1");
        }
        word = SHORT.getOrDefault(word, word);
        if (word.matches("h?m+")) {
            out.add(new Frame(Viseme.MPB, null, 1.5f + stretch));
            return;
        }
        word = joinEu(word);
        if (word.length() <= 6 && word.chars().noneMatch(c -> "aiueoéê".indexOf(c) >= 0)) {
            for (char c : word.toCharArray()) {
                for (List<String> s : syllables(LETTERS[c - 'a'])) addSyllable(out, s);
            }
            return;
        }
        List<List<String>> parts = syllables(word);
        for (int i = 0; i < parts.size(); i++) {
            // diftong di akhir kata (pantai, pulau): vokal kedua hanya singkat
            List<String> s = parts.get(i);
            boolean glide = i > 0 && i == parts.size() - 1 && s.size() == 1 && (s.get(0).equals("i") || s.get(0).equals("u"))
                    && isOpenBefore(parts.get(i - 1), s.get(0));
            if (glide) out.add(new Frame(shape(s.get(0)), null, .5f));
            else addSyllable(out, s);
        }
        if (stretch > 0) lengthen(out, stretch);
    }

    private static boolean isOpenBefore(List<String> previous, String glide) {
        String last = previous.get(previous.size() - 1);
        return glide.equals("i") ? last.equals("a") || last.equals("o") : last.equals("a");
    }

    /** Memperpanjang vokal terakhir yang terbuka. */
    private static void lengthen(List<Frame> out, float extra) {
        for (int i = out.size() - 1; i >= 0; i--) {
            Frame f = out.get(i);
            if (f.viseme() == Viseme.A || f.viseme() == Viseme.I || f.viseme() == Viseme.U
                    || f.viseme() == Viseme.E || f.viseme() == Viseme.O) {
                out.set(i, new Frame(f.viseme(), f.special(), f.length() + extra, f.open()));
                return;
            }
        }
    }

    private static void addSyllable(List<Frame> out, List<String> s) {
        int i = 0;
        while (i < s.size() && !isVowel(s.get(i))) i++;
        String end = s.get(s.size() - 1);
        if (i == s.size()) {
            out.add(new Frame(shape(end), null, isLips(end) ? .5f : .4f));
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
