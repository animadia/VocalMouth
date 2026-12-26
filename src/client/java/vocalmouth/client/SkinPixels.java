package vocalmouth.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** Membaca piksel skin pemain sendiri untuk pipet warna. */
final class SkinPixels {
    private SkinPixels() {}

    /** 64x64 nilai ARGB, atau null kalau skin belum bisa dibaca. */
    static int[] read() {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return null;
        var path = minecraft.player.getSkin().body().texturePath();
        try {
            // skin unduhan disimpan sebagai DynamicTexture, skin bawaan ada di resource
            if (minecraft.getTextureManager().getTexture(path) instanceof DynamicTexture texture) {
                return copy(texture.getPixels());
            }
            try (InputStream in = minecraft.getResourceManager().open(path); NativeImage image = NativeImage.read(in)) {
                return copy(image);
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static int[] copy(NativeImage image) {
        if (image == null || image.getWidth() < 64 || image.getHeight() < 32) return null;
        int unit = image.getWidth() / 64;
        int[] out = new int[64 * 64];
        for (int y = 0; y < 64 && y * unit < image.getHeight(); y++) {
            for (int x = 0; x < 64; x++) out[y * 64 + x] = image.getPixel(x * unit, y * unit);
        }
        return out;
    }
}
