package vocalmouth.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Pembaca JSON kecil, supaya inti mod bisa dites tanpa pustaka luar. */
public final class Json {
    private final String s;
    private int i, depth;

    private Json(String s) { this.s = s; }

    /** Hasilnya Map, List, String, Double, Boolean, atau null. */
    public static Object parse(String text) {
        Json j = new Json(text);
        Object value = j.value();
        j.space();
        if (j.i != text.length()) throw new IllegalArgumentException("JSON berlebih");
        return value;
    }

    private void space() { while (i < s.length() && (Character.isWhitespace(s.charAt(i)) || s.charAt(i) == '\uFEFF')) i++; }

    private char peek() {
        space();
        if (i >= s.length()) throw new IllegalArgumentException("JSON terpotong");
        return s.charAt(i);
    }

    private boolean eat(char c) {
        if (peek() != c) return false;
        i++;
        return true;
    }

    private void need(char c) {
        if (!eat(c)) throw new IllegalArgumentException("JSON salah di posisi " + i);
    }

    private Object value() {
        if (++depth > 64) throw new IllegalArgumentException("JSON terlalu dalam");
        Object out;
        char c = peek();
        if (c == '{') {
            i++;
            Map<String, Object> map = new LinkedHashMap<>();
            if (!eat('}')) {
                do {
                    String key = string();
                    need(':');
                    map.put(key, value());
                } while (eat(','));
                need('}');
            }
            out = map;
        } else if (c == '[') {
            i++;
            List<Object> list = new ArrayList<>();
            if (!eat(']')) {
                do list.add(value()); while (eat(','));
                need(']');
            }
            out = list;
        } else if (c == '"') {
            out = string();
        } else if (s.startsWith("true", i)) {
            i += 4;
            out = true;
        } else if (s.startsWith("false", i)) {
            i += 5;
            out = false;
        } else if (s.startsWith("null", i)) {
            i += 4;
            out = null;
        } else {
            int start = i;
            while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
            out = Double.parseDouble(s.substring(start, i));
        }
        depth--;
        return out;
    }

    private String string() {
        need('"');
        StringBuilder b = new StringBuilder();
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') return b.toString();
            if (c == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n' -> b.append('\n');
                    case 't' -> b.append('\t');
                    case 'r' -> b.append('\r');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'u' -> {
                        b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                    }
                    default -> b.append(e);
                }
            } else b.append(c);
        }
        throw new IllegalArgumentException("String tidak ditutup");
    }
}
