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
            note = T.t("failed", T.error(e));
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

        add(T.t("bb.edit"), x, 0, 200, () -> run(() -> {
            MuzzleModel.ensureFile();
            Compat.openPath(MuzzleModel.file());
            return T.t("bb.saved_hint");
        }));

        add(models.isEmpty() ? T.t("bb.empty") : file(), x + 22, 1, 156, () -> {}).active = false;
        add("<", x, 1, 20, () -> {
            model--;
            rebuildWidgets();
        });
        add(">", x + 180, 1, 20, () -> {
            model++;
            rebuildWidgets();
        });
        add(T.t("bb.use"), x, 2, 200, () -> run(() -> {
            if (file().isEmpty()) return T.t("bb.put");
            Library.use(file());
            return T.t("bb.using", file());
        }));
        add(T.t("bb.folder"), x, 3, 99, () -> run(() -> {
            Compat.openPath(Library.presets().modelFolder());
            return T.t("bb.folder.opened");
        }));
        add(T.t("bb.reload"), x + 101, 3, 99, () -> run(() -> T.t(MuzzleModel.load())));

        EditBox box = new EditBox(font, x, top() + 4 * 22 + 6, 200, 20, Component.literal(T.t("bb.export_name")));
        box.setMaxLength(32);
        box.setHint(Component.literal(T.t("bb.export_hint")));
        box.setValue(name);
        box.setResponder(value -> name = value);
        addRenderableWidget(box);
        add(T.t("bb.export"), x, 6, 200, () -> run(() -> T.t("bb.exported", Library.export(name))));

        add(note.isEmpty() ? T.t(MuzzleModel.status) : note, x - 50, 7, 300, () -> {}).active = false;
        add(T.t("back"), x + 25, 8, 150, this::onClose);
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
