package vocalmouth.client;

import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends Screen {
    private int row, column;

    public SettingsScreen() {
        super(Component.literal("VocalMouth"));
    }

    @Override
    protected void init() {
        column = 0;
        row = 0;
        toggle(() -> "Gerak dari chat: " + onOff(Settings.chat), () -> Settings.chat = !Settings.chat);
        toggle(() -> "Gerak dari Voice Chat: " + onOff(Settings.voice), () -> Settings.voice = !Settings.voice);
        toggle(() -> "Set mulut: " + Settings.who, () -> {
            Settings.who = Settings.who.equals("cowo") ? "cewe" : "cowo";
            Mouths.load();
        });
        toggle(() -> "Di depan lapisan luar: " + onOff(Settings.front), () -> Settings.front = !Settings.front);
        step("Naik/turun", () -> "" + Settings.y * .25f, d -> Settings.y = clamp(Settings.y + d, -8, 8));
        step("Kiri/kanan", () -> "" + Settings.x * .25f, d -> Settings.x = clamp(Settings.x + d, -8, 8));
        step("Sensitivitas", () -> "" + Settings.sensitivity,
                d -> Settings.sensitivity = clamp(Settings.sensitivity + d, 1, 10));
        step("Suku kata", () -> Settings.speed + " ms", d -> Settings.speed = clamp(Settings.speed + d * 20, 140, 500));
        toggle(this::micStatus, () -> {});

        // kolom kanan: moncong furry
        column = 1;
        row = 0;
        toggle(() -> "Mode: " + (Settings.furry ? "Furry" : "Pixel"), () -> Settings.furry = !Settings.furry);
        step("Buka atas", () -> Settings.upper + "\u00b0", d -> Settings.upper = clamp(Settings.upper + d, 0, 12));
        step("Buka bawah", () -> Settings.lower + "\u00b0", d -> Settings.lower = clamp(Settings.lower + d * 5, 0, 90));
        step("Maju atas", () -> "" + Settings.z1 * .25f, d -> Settings.z1 = clamp(Settings.z1 + d, -8, 8));
        step("Maju bawah", () -> "" + Settings.z2 * .25f, d -> Settings.z2 = clamp(Settings.z2 + d, -8, 8));
        toggle(() -> MuzzleModel.status.replace("Moncong: ", "Model: "), MuzzleModel::load);

        row = 7;
        add("Tes kalimat", left(), 150, () -> {
            var self = minecraft.player;
            if (self != null) Talking.say(self.getUUID(), "mama bangun pagi, bunga ungu");
            onClose();
        });
        row = 8;
        add("Selesai", left(), 150, this::onClose);
    }

    private String micStatus() {
        if (Talking.lastHeard == 0) return "Mic: belum ada suara";
        return "Mic terakhir: " + Math.round(Talking.lastLevel * 100) + "%";
    }

    private int top() {
        return Math.max(4, height / 2 - 100);
    }

    private int left() {
        return width / 2 - 154 + column * 158;
    }

    private Button add(String label, int x, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .pos(x, top() + row * 22)
                .size(w, 20)
                .build());
    }

    private void toggle(Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            Settings.save();
            b.setMessage(Component.literal(label.get()));
        }).pos(left(), top() + row * 22).size(150, 20).build());
        row++;
    }

    private void step(String name, Supplier<String> value, java.util.function.IntConsumer change) {
        Button label = add(name + ": " + value.get(), left() + 22, 106, () -> {});
        label.active = false;
        for (int direction : new int[] {-1, 1}) {
            add(direction < 0 ? "-" : "+", direction < 0 ? left() : left() + 130, 20, () -> {
                change.accept(direction);
                Settings.save();
                label.setMessage(Component.literal(name + ": " + value.get()));
            });
        }
        row++;
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static String onOff(boolean b) {
        return b ? "Nyala" : "Mati";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
