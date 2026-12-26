package vocalmouth.client;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Halaman Blockbench: edit, impor, dan ekspor model moncong. */
final class BlockbenchScreen extends VmScreen {
    private int model;
    private String name = "", note = "";
    private List<String> models = List.of();

    BlockbenchScreen() {
        super(Component.literal("Blockbench"));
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
            note = "Gagal: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
        rebuildWidgets();
    }

    private String file() {
        return models.isEmpty() ? "" : models.get(Math.floorMod(model, models.size()));
    }

    @Override
    protected void init() {
        models = Library.presets().models();
        int x = width / 2 - 100;

        add("Edit moncong di Blockbench", x, 0, 200, () -> run(() -> {
            MuzzleModel.ensureFile();
            Folders.open(MuzzleModel.file());
            return "Simpan di Blockbench, model di game ikut berubah";
        }));

        add(models.isEmpty() ? "(folder model kosong)" : file(), x + 22, 1, 156, () -> {}).active = false;
        add("<", x, 1, 20, () -> {
            model--;
            rebuildWidgets();
        });
        add(">", x + 180, 1, 20, () -> {
            model++;
            rebuildWidgets();
        });
        add("Pakai model ini", x, 2, 200, () -> run(() -> {
            if (file().isEmpty()) return "Taruh file .bbmodel di folder model";
            Library.use(file());
            return "Dipakai: " + file();
        }));
        add("Buka folder model", x, 3, 99, () -> run(() -> {
            Folders.open(Library.presets().modelFolder());
            return "Folder model dibuka";
        }));
        add("Muat ulang", x + 101, 3, 99, () -> run(() -> MuzzleModel.load()));

        EditBox box = new EditBox(font, x, top() + 4 * 22 + 6, 200, 20, Component.literal("Nama ekspor"));
        box.setMaxLength(32);
        box.setHint(Component.literal("nama file ekspor"));
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        add("Ekspor model sekarang", x, 6, 200, () -> run(() -> "Diekspor: " + Library.export(name)));

        add(note.isEmpty() ? MuzzleModel.status : note, x - 50, 7, 300, () -> {}).active = false;
        add("Kembali", x + 25, 8, 150, this::onClose);
    }

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Workspace.header(graphics, font, width);
    }

    @Override
    public void onClose() {
        Compat.open(new SettingsScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
