package vocalmouth.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Simpan, muat, dan duplikat tampilan; impor dan ekspor model Blockbench. */
public final class PresetScreen extends VmScreen {
    private int preset, model;
    private String name = "", note = "", confirm = "";
    private List<String> presets = List.of(), models = List.of();

    public PresetScreen() {
        super(Component.literal("Simpan & Blockbench"));
    }

    private interface Task {
        String run() throws Exception;
    }

    private int top() {
        return Math.max(4, height / 2 - 112);
    }

    private Button add(String label, int x, int row, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .pos(x, top() + row * 22)
                .size(w, 20)
                .build());
    }

    private void label(String text, int x, int row, int w) {
        add(text, x, row, w, () -> {}).active = false;
    }

    private void run(Task task) {
        try {
            note = task.run();
        } catch (Exception e) {
            note = "Gagal: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        confirm = "";
        rebuildWidgets();
    }

    /** Aksi yang menimpa atau menghapus perlu diklik dua kali. */
    private void twice(String key, Task task) {
        if (confirm.equals(key)) {
            run(task);
            return;
        }
        confirm = key;
        rebuildWidgets();
    }

    private String selected() {
        return presets.isEmpty() ? "" : presets.get(Math.floorMod(preset, presets.size()));
    }

    private String file() {
        return models.isEmpty() ? "" : models.get(Math.floorMod(model, models.size()));
    }

    private void picker(String text, int x, int row, java.util.function.IntConsumer move) {
        label(text, x + 22, row, 156);
        add("<", x, row, 20, () -> {
            move.accept(-1);
            confirm = "";
            rebuildWidgets();
        });
        add(">", x + 180, row, 20, () -> {
            move.accept(1);
            confirm = "";
            rebuildWidgets();
        });
    }

    /** Memilih preset berdasarkan namanya setelah daftar berubah. */
    private void select(String wanted) {
        preset = Math.max(0, Library.presets().list().indexOf(wanted));
    }

    @Override
    protected void init() {
        presets = Library.presets().list();
        models = Library.presets().models();
        int left = width / 2 - 204, right = width / 2 + 4;

        label("Preset", left, 0, 200);
        picker(presets.isEmpty() ? "(belum ada)" : selected(), left, 1, d -> preset += d);
        EditBox box = new EditBox(font, left, top() + 2 * 22, 200, 20, Component.literal("Nama"));
        box.setMaxLength(32);
        box.setHint(Component.literal("nama baru"));
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        add(confirm.equals("save") ? "Yakin timpa?" : "Simpan", left, 3, 66, () -> {
            if (selected().isEmpty()) run(this::saveNew);
            else twice("save", () -> {
                Library.save(selected());
                return "Disimpan ke " + selected();
            });
        });
        add("Simpan sebagai baru", left + 68, 3, 132, () -> run(this::saveNew));
        add("Muat", left, 4, 99, () -> run(() -> {
            if (selected().isEmpty()) return "Belum ada preset";
            Library.load(selected());
            return "Dimuat: " + selected();
        }));
        add("Duplikat", left + 101, 4, 99, () -> run(() -> {
            if (selected().isEmpty()) return "Belum ada preset";
            var store = Library.presets();
            String copy = store.free(name.isBlank() ? selected() : name);
            store.duplicate(selected(), copy);
            select(copy);
            return "Disalin ke " + copy;
        }));
        add(confirm.equals("delete") ? "Yakin hapus?" : "Hapus preset", left, 5, 200, () -> {
            if (selected().isEmpty()) return;
            twice("delete", () -> {
                String gone = selected();
                Library.presets().delete(gone);
                preset = 0;
                return "Dihapus: " + gone;
            });
        });
        add("Buka folder preset", left, 6, 200, () -> run(() -> {
            Folders.open(Library.presets().presetFolder());
            return "Folder preset dibuka";
        }));

        label("Model Blockbench", right, 0, 200);
        picker(models.isEmpty() ? "(folder kosong)" : file(), right, 1, d -> model += d);
        add("Pakai model ini", right, 2, 200, () -> run(() -> {
            if (file().isEmpty()) return "Taruh file .bbmodel di folder model";
            Library.use(file());
            return "Dipakai: " + file() + " (mode Furry)";
        }));
        add("Ekspor model sekarang", right, 3, 200, () -> run(() -> "Diekspor: " + Library.export(name)));
        add("Edit moncong di Blockbench", right, 4, 200, () -> run(() -> {
            MuzzleModel.ensureFile();
            Folders.open(MuzzleModel.file());
            return "Simpan di Blockbench, model di game ikut berubah";
        }));
        add("Buka folder model", right, 5, 200, () -> run(() -> {
            Folders.open(Library.presets().modelFolder());
            return "Folder model dibuka";
        }));
        add("Muat ulang daftar", right, 6, 200, () -> run(() -> MuzzleModel.load()));

        label(note.isEmpty() ? MuzzleModel.status : note, left, 8, 408);
        add("Kembali", width / 2 - 75, 9, 150, this::onClose);
    }

    private String saveNew() throws Exception {
        String fresh = Library.presets().free(name);
        Library.save(fresh);
        select(fresh);
        name = "";
        return "Disimpan ke " + fresh;
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {}

    @Override
    public void onClose() {
        Compat.open(new SettingsScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
