package vocalmouth.client;

import java.util.function.Supplier;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends Screen {
    private int row;

    public SettingsScreen() {
        super(Component.literal("VocalMouth"));
    }

    @Override
    protected void init() {
        row = 0;
        toggle(() -> "Gerak dari chat: " + onOff(Settings.chat), () -> Settings.chat = !Settings.chat);
        toggle(() -> "Gerak dari Voice Chat: " + onOff(Settings.voice), () -> Settings.voice = !Settings.voice);
        toggle(() -> "Set mulut: " + Settings.who, () -> {
            Settings.who = Settings.who.equals("cowo") ? "cewe" : "cowo";
            Mouths.load();
        });
        toggle(() -> "Di depan lapisan rambut/topi: " + onOff(Settings.front), () -> Settings.front = !Settings.front);
        step("Naik/turun", () -> "" + Settings.y * .25f, d -> Settings.y = clamp(Settings.y + d, -8, 8));
        step("Kiri/kanan", () -> "" + Settings.x * .25f, d -> Settings.x = clamp(Settings.x + d, -8, 8));
        step("Sensitivitas suara", () -> "" + Settings.sensitivity,
                d -> Settings.sensitivity = clamp(Settings.sensitivity + d, 1, 10));
        step("Lama per suku kata", () -> Settings.speed + " ms",
                d -> Settings.speed = clamp(Settings.speed + d * 20, 140, 500));
        toggle(this::micStatus, () -> {});
        add("Tes kalimat", width / 2 - 100, 100, () -> {
            var self = minecraft.player;
            if (self != null) Talking.say(self.getUUID(), "mama bangun pagi, bunga ungu");
            onClose();
        });
        add("Selesai", width / 2 + 2, 98, this::onClose);
    }

    private String micStatus() {
        if (Talking.lastHeard == 0) return "Mic: belum ada suara (klik untuk cek lagi)";
        return "Mic terakhir: " + Math.round(Talking.lastLevel * 100) + "% (klik untuk cek lagi)";
    }

    private int top() {
        return Math.max(4, height / 2 - 112);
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
        }).pos(width / 2 - 100, top() + row * 22).size(200, 20).build());
        row++;
    }

    private void step(String name, Supplier<String> value, java.util.function.IntConsumer change) {
        Button label = add(name + ": " + value.get(), width / 2 - 76, 152, () -> {});
        label.active = false;
        for (int direction : new int[] {-1, 1}) {
            add(direction < 0 ? "-" : "+", direction < 0 ? width / 2 - 100 : width / 2 + 78, 22, () -> {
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
