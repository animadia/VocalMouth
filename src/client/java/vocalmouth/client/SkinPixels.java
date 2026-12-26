package vocalmouth.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.net.URI;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset;

/** Membaca piksel skin pemain sendiri untuk pipet warna. */
final class SkinPixels {
    private static String key;
    private static CompletableFuture<int[]> pending;

    private SkinPixels() {}

    /** 64x64 nilai ARGB, atau null kalau skin belum (atau tidak bisa) dibaca. */
    static int[] read() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return null;
        var texture = minecraft.player.getSkin().body();
        String wanted = texture.texturePath().toString();
        if (!wanted.equals(key)) {
            key = wanted;
            if (texture instanceof ClientAsset.DownloadedTexture downloaded) {
                // skin akun: ambil dari alamat yang sama dengan yang dipakai game
                String url = downloaded.url();
                pending = CompletableFuture.supplyAsync(() -> {
                    try (InputStream in = URI.create(url).toURL().openStream()) {
                        return copy(NativeImage.read(in));
                    } catch (Exception e) {
                        return null;
                    }
                });
            } else {
                // skin bawaan ada di resource game
                try (InputStream in = minecraft.getResourceManager().open(texture.texturePath())) {
                    pending = CompletableFuture.completedFuture(copy(NativeImage.read(in)));
                } catch (Exception e) {
                    pending = CompletableFuture.completedFuture(null);
                }
            }
        }
        return pending.getNow(null);
    }

    private static int[] copy(NativeImage image) {
        try (image) {
            if (image.getWidth() < 64 || image.getHeight() < 32) return null;
            int unit = image.getWidth() / 64;
            int[] out = new int[64 * 64];
            for (int y = 0; y < 64 && y * unit < image.getHeight(); y++) {
                for (int x = 0; x < 64; x++) out[y * 64 + x] = image.getPixel(x * unit, y * unit);
            }
            return out;
        }
    }
}
