package vocalmouth.client;

import net.minecraft.network.chat.Component;

/** Teks menu mengikuti bahasa Minecraft (assets/vocalmouth/lang). */
final class T {
    private T() {}

    static String t(String key, Object... args) {
        return Component.translatable("vocalmouth." + key, args).getString();
    }

    /** Pesan kesalahan dari mod berupa kunci "error.*"; pesan lain ditampilkan apa adanya. */
    static String error(Exception e) {
        String message = e.getMessage();
        if (message == null) return e.getClass().getSimpleName();
        return message.startsWith("error.") ? t(message) : message;
    }
}
