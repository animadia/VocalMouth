package vocalmouth.client;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Pemilih warna: kotak warna, slider RGB, kode HEX, dan pipet dari skin. */
final class ColorScreen extends VmScreen {
    private static final int BOX = 128;

    private final Screen parent;
    private final IntConsumer done;
    private int color;
    private float hue, saturation, value;
    private int[] skin;
    private EditBox hex;
    private boolean syncing;
    private int dragging; // 0 tidak, 1 kotak, 2 pelangi, 3 skin, 4 muka

    ColorScreen(Screen parent, int start, IntConsumer done) {
        super(Component.literal(T.t("color")));
        this.parent = parent;
        this.done = done;
        color = start == 0 ? 0xFF8A1D0C : start;
        fromColor();
    }

    private int boxX() { return width / 2 - 228; }

    private int sliderX() { return width / 2 - 62; }

    private int skinX() { return width / 2 + 90; }

    private int top() { return Math.max(28, height / 2 - 112); }

    private int faceY() { return top() + BOX + 8; }

    @Override
    protected void init() {
        skin = SkinPixels.read();
        String[] names = {T.t("red"), T.t("green"), T.t("blue")};
        for (int i = 0; i < 3; i++) {
            int shift = 16 - i * 8;
            String name = names[i];
            addRenderableWidget(new SettingSlider(sliderX(), top() + i * 22, 140, (color >> shift) & 255, 0, 255, 1,
                    v -> name + ": " + v, v -> {
                        color = (color & ~(255 << shift)) | (v << shift);
                        fromColor();
                        showHex();
                    }));
        }
        hex = new EditBox(font, sliderX(), top() + 70, 140, 20, Component.literal("HEX"));
        hex.setMaxLength(7);
        showHex();
        hex.setResponder(text -> {
            if (syncing || !text.matches("#?[0-9a-fA-F]{6}")) return;
            color = 0xFF000000 | Integer.parseInt(text.replace("#", ""), 16);
            fromColor();
            rebuildLater = true;
        });
        addRenderableWidget(hex);
        addRenderableWidget(Button.builder(Component.literal(T.t("color.use")), b -> {
            done.accept(color);
            onClose();
        }).pos(sliderX(), top() + 150).size(140, 20).build());
        addRenderableWidget(Button.builder(Component.literal(T.t("cancel")), b -> onClose())
                .pos(sliderX(), top() + 172).size(140, 20).build());
    }

    private boolean rebuildLater;

    private void showHex() {
        syncing = true;
        if (hex != null) hex.setValue(String.format("#%06X", color & 0xFFFFFF));
        syncing = false;
    }

    private void fromColor() {
        float r = ((color >> 16) & 255) / 255f, g = ((color >> 8) & 255) / 255f, b = (color & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), span = max - Math.min(r, Math.min(g, b));
        value = max;
        saturation = max == 0 ? 0 : span / max;
        if (span == 0) return; // abu-abu: hue lama dipertahankan
        float h = max == r ? (g - b) / span : max == g ? 2 + (b - r) / span : 4 + (r - g) / span;
        hue = ((h / 6) % 1 + 1) % 1;
    }

    private static int hsv(float h, float s, float v) {
        int rgb = 0;
        for (int i = 0; i < 3; i++) {
            float k = ((5 - i * 2) + h * 6) % 6;
            float c = v - v * s * Math.max(0, Math.min(1, Math.min(k, 4 - k)));
            rgb = rgb << 8 | Math.round(c * 255);
        }
        return 0xFF000000 | rgb;
    }

    private void take(int kind, double mx, double my) {
        if (kind == 1) {
            saturation = clamp((float) (mx - boxX()) / (BOX - 1));
            value = 1 - clamp((float) (my - top()) / (BOX - 1));
            color = hsv(hue, saturation, value);
        } else if (kind == 2) {
            hue = clamp((float) (my - top()) / BOX) * .999f;
            color = hsv(hue, saturation, value);
        } else {
            int x, y;
            if (kind == 3) {
                x = (int) (mx - skinX()) / 2;
                y = (int) (my - top()) / 2;
            } else {
                x = 8 + (int) (mx - skinX()) / 8;
                y = 8 + (int) (my - faceY()) / 8;
            }
            if (skin == null || x < 0 || y < 0 || x > 63 || y > 63) return;
            int picked = kind == 4 ? face(x - 8, y - 8) : skin[y * 64 + x];
            if ((picked >>> 24) == 0) return;
            color = 0xFF000000 | picked;
            fromColor();
        }
        rebuildLater = true;
    }

    /** Muka 8x8 dengan lapisan topi di atasnya. */
    private int face(int x, int y) {
        int hat = skin[(8 + y) * 64 + 40 + x];
        return (hat >>> 24) > 127 ? hat : skin[(8 + y) * 64 + 8 + x];
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        dragging = inside(x, y, boxX(), top(), BOX, BOX) ? 1
                : inside(x, y, boxX() + BOX + 6, top(), 14, BOX) ? 2
                : inside(x, y, skinX(), top(), 128, 128) ? 3
                : inside(x, y, skinX(), faceY(), 64, 64) ? 4 : 0;
        if (dragging == 0) return super.mouseClicked(event, doubleClick);
        take(dragging, x, y);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging == 0) return super.mouseDragged(event, dragX, dragY);
        take(dragging, event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = 0;
        return super.mouseReleased(event);
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (rebuildLater) {
            rebuildLater = false;
            rebuildWidgets();
        }
        Workspace.header(graphics, font, width);
        for (int y = 0; y < BOX; y += 4) {
            for (int x = 0; x < BOX; x += 4) {
                graphics.fill(boxX() + x, top() + y, boxX() + x + 4, top() + y + 4,
                        hsv(hue, x / (BOX - 4f), 1 - y / (BOX - 4f)));
            }
            graphics.fill(boxX() + BOX + 6, top() + y, boxX() + BOX + 20, top() + y + 4, hsv(y / (float) BOX, 1, 1));
        }
        int cx = boxX() + Math.round(saturation * (BOX - 1)), cy = top() + Math.round((1 - value) * (BOX - 1));
        graphics.fill(cx - 3, cy - 3, cx + 4, cy + 4, value > .5f ? 0xFF000000 : 0xFFFFFFFF);
        graphics.fill(cx - 2, cy - 2, cx + 3, cy + 3, color);
        int hy = top() + Math.round(hue * BOX);
        graphics.fill(boxX() + BOX + 4, hy - 1, boxX() + BOX + 22, hy + 1, 0xFFFFFFFF);

        graphics.fill(sliderX(), top() + 96, sliderX() + 140, top() + 140, color);

        graphics.text(font, T.t("skin.pick"), skinX(), top() - 12, 0xFFFFFFFF, true);
        if (skin == null) skin = SkinPixels.read(); // skin unduhan datang belakangan
        if (skin == null) {
            graphics.text(font, T.t("skin.missing"), skinX(), top() + 4, 0xFFFF8080, true);
            return;
        }
        graphics.fill(skinX(), top(), skinX() + 128, top() + 128, 0xFF606060);
        for (int i = 0; i < skin.length; i++) {
            if ((skin[i] >>> 24) == 0) continue;
            int x = skinX() + i % 64 * 2, y = top() + i / 64 * 2;
            graphics.fill(x, y, x + 2, y + 2, 0xFF000000 | skin[i]);
        }
        for (int i = 0; i < 64; i++) {
            int x = skinX() + i % 8 * 8, y = faceY() + i / 8 * 8;
            graphics.fill(x, y, x + 8, y + 8, 0xFF000000 | face(i % 8, i / 8));
        }
    }

    @Override
    public void onClose() {
        Compat.open(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
