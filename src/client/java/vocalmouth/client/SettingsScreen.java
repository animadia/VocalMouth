package vocalmouth.client;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends VmScreen {
    private int row, column;

    public SettingsScreen() {
        super(Component.literal("VocalMouth"));
    }

    private boolean confirmDefault;
    private Button mic;

    @Override
    protected void init() {
        column = 0;
        row = 0;
        // kolom kiri: berlaku untuk kedua mode
        toggle(() -> "Mode: " + (Settings.furry ? "Furry" : "Mulut"), () -> {
            Settings.furry = !Settings.furry;
            Settings.save();
            confirmDefault = false;
            rebuildWidgets();
        });
        toggle(() -> "Gerak dari chat: " + onOff(Settings.chat), () -> Settings.chat = !Settings.chat);
        toggle(() -> "Gerak dari Voice Chat: " + onOff(Settings.voice), () -> Settings.voice = !Settings.voice);
        slider(Settings.sensitivity, 1, 10, 1, v -> "Sensitivitas: " + v, v -> Settings.sensitivity = v);
        slider(Settings.speed, 140, 500, 20, v -> "Suku kata: " + v + " ms", v -> Settings.speed = v);
        toggle(() -> "Bagikan ke pemain: " + onOff(Settings.share) + Sync.status(), () -> Settings.share = !Settings.share);
        mic = add(micStatus(), left(), 150, () -> {
            Settings.vowels = !Settings.vowels;
            Settings.save();
        });
        row++;

        // kolom kanan: hanya fitur mode yang sedang dipakai
        column = 1;
        row = 0;
        if (Settings.furry) {
            slider(Settings.upper, 0, 12, 1, v -> "Buka atas: " + v + "\u00b0", v -> Settings.upper = v);
            slider(Settings.lower, 0, 90, 5, v -> "Buka bawah: " + v + "\u00b0", v -> Settings.lower = v);
            step("Maju atas", () -> "" + Settings.z1 * .25f, d -> Settings.z1 = clamp(Settings.z1 + d, -8, 8));
            step("Maju bawah", () -> "" + Settings.z2 * .25f, d -> Settings.z2 = clamp(Settings.z2 + d, -8, 8));
            add("Edit Furry", left(), 150, () -> Compat.open(new EditScreen()));
            row++;
            add("Blockbench", left(), 150, () -> Compat.open(new BlockbenchScreen()));
        } else {
            toggle(() -> "Set mulut: " + Settings.who, () -> {
                Settings.who = Settings.who.equals("cowo") ? "cewe" : "cowo";
                Mouths.load();
            });
            step("Naik/turun", () -> "" + Settings.y * .25f, d -> Settings.y = clamp(Settings.y + d, -8, 8));
            step("Kiri/kanan", () -> "" + Settings.x * .25f, d -> Settings.x = clamp(Settings.x + d, -8, 8));
            toggle(() -> "Di depan lapisan luar: " + onOff(Settings.front), () -> Settings.front = !Settings.front);
            add("Edit Mulut", left(), 150, () -> Compat.open(new EditScreen()));
        }

        row = 7;
        column = 0;
        add("Save", left(), 150, () -> Compat.open(new PresetScreen(new SettingsScreen())));
        column = 1;
        add(confirmDefault ? "Yakin? Klik lagi" : "Default " + (Settings.furry ? "Furry" : "Mulut"), left(), 150, () -> {
            if (confirmDefault) {
                Settings.defaults();
                if (Settings.furry) {
                    MuzzleModel.loadBuiltIn();
                    MuzzleModel.save();
                } else {
                    Mouths.defaults();
                }
            }
            confirmDefault = !confirmDefault;
            rebuildWidgets();
        });

        // baris bawah: teks tes
        int wide = width / 2 - 203;
        EditBox input = new EditBox(font, wide, top() + 9 * 22, 406, 20, Component.literal("Teks tes"));
        input.setMaxLength(200);
        input.setValue(Settings.text);
        input.setResponder(value -> Settings.text = value);
        addRenderableWidget(input);
        row = 10;
        add("Tes", wide, 132, () -> {
            var self = minecraft.player;
            if (self != null) Talking.say(self.getUUID(), Settings.text);
        });
        add("Kirim ke chat", wide + 137, 132, () -> {
            var self = minecraft.player;
            String message = Settings.text.strip();
            if (self == null || message.isEmpty() || message.startsWith("/")) return;
            self.connection.sendChat(message);
            Talking.say(self.getUUID(), message);
        });
        add("Selesai", wide + 274, 132, this::onClose);
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Workspace.header(graphics, font, width);
        // diperbarui terus supaya vokal yang terdengar bisa dicek sambil bicara
        mic.setMessage(Component.literal(micStatus()));
        var self = minecraft.player;
        if (self == null) return;
        // preview kepala: kepala mengikuti kursor
        int x1 = width / 2 - 49, x2 = width / 2 + 49, y1 = top(), y2 = top() + 9 * 22 - 2;
        graphics.fill(x1, y1, x2, y2, 0xC0101010);
        preview(graphics, x1, y1, x2, y2, 130, .72f, mouseX, mouseY, self);
    }

    @Override
    public void removed() {
        Settings.save();
    }

    private String micStatus() {
        String mode = "Vokal suara: " + onOff(Settings.vowels);
        var self = minecraft.player;
        if (Talking.lastHeard == 0 || self == null) return mode;
        var shape = Talking.voiceShape(self.getUUID());
        String heard = shape == null ? "-" : shape == vocalmouth.core.Viseme.LAIN ? "..." : shape.name();
        return mode + " [" + heard + " " + Math.round(Talking.lastLevel * 100) + "%]";
    }

    private int top() {
        return Math.max(16, height / 2 - 120);
    }

    private int left() {
        return width / 2 - 203 + column * 256;
    }

    private Button add(String label, int x, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .pos(x, top() + row * 22)
                .size(w, 20)
                .build());
    }

    private void slider(int start, int min, int max, int step, IntFunction<String> label, IntConsumer change) {
        addRenderableWidget(new SettingSlider(left(), top() + row * 22, 150, start, min, max, step, label, change));
        row++;
    }

    private void toggle(Supplier<String> label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            Settings.save();
            b.setMessage(Component.literal(label.get()));
        }).pos(left(), top() + row * 22).size(150, 20).build());
        row++;
    }

    private void step(String name, Supplier<String> value, IntConsumer change) {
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
