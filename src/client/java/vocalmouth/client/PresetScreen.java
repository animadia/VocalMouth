package vocalmouth.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Halaman Save: simpan, muat, duplikat, dan hapus preset. */
final class PresetScreen extends VmScreen {
    private final Screen parent;
    private int preset = -1;
    private String name = "", note = "", confirm = "";
    private List<String> presets = List.of();

    PresetScreen(Screen parent) {
        super(Component.literal(T.t("save")));
        this.parent = parent;
    }

    private interface Task {
        String run() throws Exception;
    }

    private int top() {
        return Math.max(16, height / 2 - 100);
    }

    private Button add(String label, int x, int row, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .pos(x, top() + row * 22)
                .size(w, 20)
                .build());
    }

    private void run(Task task) {
        try {
            note = task.run();
        } catch (Exception e) {
            note = T.t("failed", T.error(e));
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

    private void move(int direction) {
        preset += direction;
        confirm = "";
        rebuildWidgets();
    }

    /** Memilih preset berdasarkan namanya setelah daftar berubah. */
    private void select(String wanted) {
        preset = Math.max(0, Library.presets().list().indexOf(wanted));
    }

    @Override
    protected void init() {
        presets = Library.presets().list();
        if (preset < 0) select(Settings.preset);
        int x = width / 2 - 100;

        add(presets.isEmpty() ? T.t("preset.empty") : selected(), x + 22, 0, 156, () -> {}).active = false;
        add("<", x, 0, 20, () -> move(-1));
        add(">", x + 180, 0, 20, () -> move(1));
        add(T.t("load"), x, 1, 99, () -> run(() -> {
            if (selected().isEmpty()) return T.t("preset.missing");
            Library.load(selected());
            return T.t("loaded", selected());
        }));
        add(confirm.equals("save") ? T.t("overwrite") : T.t("store"), x + 101, 1, 99, () -> {
            if (selected().isEmpty()) run(this::saveNew);
            else twice("save", () -> {
                Library.save(selected());
                return T.t("saved_to", selected());
            });
        });

        EditBox box = new EditBox(font, x, top() + 2 * 22 + 6, 200, 20, Component.literal(T.t("name")));
        box.setMaxLength(32);
        box.setHint(Component.literal(T.t("name.hint")));
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        add(T.t("save_new"), x, 4, 200, () -> run(this::saveNew));
        add(T.t("duplicate"), x, 5, 99, () -> run(() -> {
            if (selected().isEmpty()) return T.t("preset.missing");
            var store = Library.presets();
            String copy = store.free(name.isBlank() ? selected() : name);
            store.duplicate(selected(), copy);
            select(copy);
            return T.t("copied", copy);
        }));
        add(confirm.equals("delete") ? T.t("delete.confirm") : T.t("delete"), x + 101, 5, 99, () -> {
            if (selected().isEmpty()) return;
            twice("delete", () -> {
                String gone = selected();
                Library.presets().delete(gone);
                if (gone.equals(Settings.preset)) Workspace.forget();
                preset = 0;
                return T.t("deleted", gone);
            });
        });
        add(T.t("folder.preset"), x, 6, 200, () -> run(() -> {
            Compat.openPath(Library.presets().presetFolder());
            return T.t("folder.preset.opened");
        }));

        if (!note.isEmpty()) add(note, x - 50, 7, 300, () -> {}).active = false;
        add(T.t("back"), x + 25, 8, 150, this::onClose);
    }

    private String saveNew() throws Exception {
        String fresh = Library.presets().free(name);
        Library.save(fresh);
        select(fresh);
        name = "";
        return T.t("saved_to", fresh);
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Workspace.header(graphics, font, width);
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
