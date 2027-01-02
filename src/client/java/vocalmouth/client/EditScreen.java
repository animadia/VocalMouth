package vocalmouth.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import vocalmouth.core.Muzzle;
import vocalmouth.core.Speech;
import vocalmouth.core.Viseme;

/** Editor mulut pixel atau moncong furry, sesuai mode yang sedang dipakai. */
public final class EditScreen extends VmScreen {
    private static final int[] PALETTE = {0xFF1C0806, 0xFFEFE3CF, 0xFF8A1D0C, 0xFFE2737F, 0xFF8A4228, 0xFFC2524C, 0};
    private static final String[] SHAPES = {"A", "I", "U", "E", "O", "MPB", "NG", "LAIN", "DIAM"};

    private final boolean furry = Settings.furry;
    private final Deque<int[]> undo = new ArrayDeque<>();
    private int shape, part, side, color = PALETTE[0];
    private boolean moving, mirror = true, painting, changed;
    private int lastColumn, lastRow;
    private float turn;
    private boolean confirmFill;

    public EditScreen() {
        super(Component.literal(T.t(Settings.furry ? "edit.title.furry" : "edit.title.mouth")));
    }

    // ----- tata letak -----

    private int left() { return width / 2 - 232; }

    private int right() { return width / 2 + 82; }

    private int top() { return Math.max(14, height / 2 - 126); }

    private int gridY() { return top() + 46; }

    private int columns() { return furry ? cube().columns(side) : Mouths.W; }

    private int rows() { return furry ? cube().rows(side) : Mouths.H; }

    private int cell() { return Math.max(3, Math.min(150 / columns(), 96 / rows())); }

    private int paletteY() { return top() + 146; }

    private Muzzle.Cube cube() { return MuzzleModel.cubes.get(part); }

    private List<String> shapes() {
        List<String> all = new ArrayList<>(List.of(SHAPES));
        all.addAll(Mouths.words());
        return all;
    }

    private String shapeName() {
        List<String> all = shapes();
        return all.get(Math.floorMod(shape, all.size()));
    }

    private static String label(String shape) {
        return shape.equals("LAIN") ? T.t("shape.other") : shape.equals("DIAM") ? T.t("shape.idle") : shape;
    }

    // ----- piksel yang sedang diedit -----

    private int[] pixels() {
        return furry ? cube().faces[side] : Mouths.editable(shapeName());
    }

    private void store(int[] px) {
        changed = true;
        if (furry) {
            cube().faces[side] = px;
            MuzzleModel.rebuild();
        } else {
            Mouths.set(shapeName(), px);
        }
    }

    private void remember() {
        undo.push(pixels().clone());
        if (undo.size() > 50) undo.removeLast();
    }

    // ----- tombol -----

    private Button button(Supplier<String> label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            action.run();
            b.setMessage(Component.literal(label.get()));
        }).pos(x, y).size(w, 20).build());
    }

    private void stepper(Supplier<String> label, int x, int y, IntConsumer change) {
        Button middle = button(label, x + 22, y, 106, () -> {});
        middle.active = false;
        for (int direction : new int[] {-1, 1}) {
            button(() -> direction < 0 ? "-" : "+", direction < 0 ? x : x + 130, y, 20, () -> {
                change.accept(direction);
                middle.setMessage(Component.literal(label.get()));
            });
        }
    }

    /** Ganti bentuk, bagian, atau sisi: daftar urungkan milik gambar lama dibuang. */
    private void switched() {
        undo.clear();
        rebuildWidgets();
    }

    @Override
    protected void init() {
        Sync.editing = true;
        if (furry && MuzzleModel.cubes.isEmpty()) MuzzleModel.loadBuiltIn();
        int x = left(), y = top();
        if (furry) {
            stepper(() -> T.t("part", cube().name), x, y, d -> {
                part = Math.floorMod(part + d, MuzzleModel.cubes.size());
                switched();
            });
            stepper(() -> T.t("side", T.t("side." + side)), x, y + 22, d -> {
                side = Math.floorMod(side + d, 6);
                switched();
            });
        } else {
            stepper(() -> T.t("shape", label(shapeName())), x, y, d -> {
                shape = Math.floorMod(shape + d, shapes().size());
                switched();
            });
            button(() -> T.t("set", T.t("who." + Settings.who)), x, y + 22, 150, () -> {
                saveAll();
                Settings.who = Settings.who.equals("cowo") ? "cewe" : "cowo";
                Settings.save();
                Mouths.load();
                switched();
            });
        }

        int tools = paletteY() + 22;
        button(() -> moving ? T.t("tool.move") : T.t("tool.paint"), x, tools, 74, () -> moving = !moving);
        button(() -> T.t("mirror", T.t(mirror ? "yes" : "no")), x + 76, tools, 74, () -> mirror = !mirror);
        button(() -> T.t("undo"), x, tools + 22, 74, () -> {
            if (!undo.isEmpty()) store(undo.pop());
        });
        button(() -> T.t("clear"), x + 76, tools + 22, 74, () -> {
            remember();
            store(new int[columns() * rows()]);
        });
        if (furry) {
            button(() -> confirmFill ? T.t("confirm") : T.t("fill_all"), x, tools + 44, 150, () -> {
                confirmFill = !confirmFill;
                if (confirmFill) return;
                changed = true;
                for (int[] face : cube().faces) java.util.Arrays.fill(face, color);
                MuzzleModel.rebuild();
            });
        } else {
            button(() -> T.t("builtin_shape"), x, tools + 44, 150, () -> {
                changed = true;
                Mouths.reset(shapeName());
                undo.clear();
            });
        }

        // tengah: putar preview, warna sendiri
        int mid = width / 2 - 70;
        addRenderableWidget(new SettingSlider(mid, y + 132, 140, Math.round(turn), -10, 10, 1,
                v -> T.t("turn", v), v -> turn = v));
        if (furry) {
            addRenderableWidget(new SettingSlider(mid, y + 154, 140, Math.round(Talking.previewOpen * 10), 0, 10, 1,
                    v -> T.t("open_mouth", v * 10), v -> Talking.previewOpen = v / 10f));
        }
        button(() -> T.t("pick_color"), mid, y + 176, 140,
                () -> Compat.open(new ColorScreen(this, color, picked -> color = picked)));
        button(() -> T.t("save"), mid, y + 210, 140, () -> Compat.open(new PresetScreen(new EditScreen())));
        button(() -> T.t("back"), mid, y + 232, 140, this::onClose);

        if (furry) furryColumn(right(), y);
        else pixelColumn(right(), y);
    }

    private void pixelColumn(int x, int y) {
        stepper(() -> T.t("up_down") + ": " + Settings.y * .25f, x, y, d -> Settings.y = clamp(Settings.y + d, -8, 8));
        stepper(() -> T.t("left_right") + ": " + Settings.x * .25f, x, y + 22, d -> Settings.x = clamp(Settings.x + d, -8, 8));
        EditBox word = new EditBox(font, x, y + 56, 150, 20, Component.literal(T.t("word")));
        word.setMaxLength(8);
        word.setHint(Component.literal(T.t("word.hint")));
        addRenderableWidget(word);
        button(() -> T.t("word.add"), x, y + 78, 150, () -> {
            String value = word.getValue().strip().toLowerCase(Locale.ROOT);
            if (!value.matches("[a-z]{1,8}") || value.equals("diam") || value.equals("lain")) return;
            changed = true;
            Mouths.addWord(value);
            Mouths.set(value, Mouths.editable(value));
            shape = shapes().indexOf(value);
            switched();
        });
        addRenderableWidget(new SettingSlider(x, y + 134, 150, Settings.size, 30, 150, 5,
                v -> T.t("size", v), v -> Settings.size = v));
        button(() -> T.t("word.delete"), x, y + 100, 150, () -> {
            String name = shapeName();
            if (!Mouths.words().contains(name)) return;
            changed = true;
            Mouths.removeWord(name);
            shape = 0;
            switched();
        });
    }

    private void furryColumn(int x, int y) {
        String[] names = {"X", "Y", "Z", T.t("width"), T.t("height"), T.t("depth")};
        for (int i = 0; i < 6; i++) {
            int axis = i;
            stepper(() -> names[axis] + ": " + value(axis), x, y + i * 22, d -> nudge(axis, d * .25));
        }
        button(() -> T.t("upper_width"), x, y + 134, 150, this::toggleWidth);
        slider(x, y + 156, T.t("scale.ie"), Settings.ie, v -> Settings.ie = v);
        slider(x, y + 178, T.t("scale.uo"), Settings.uo, v -> Settings.uo = v);
        slider(x, y + 200, T.t("scale.m"), Settings.m, v -> Settings.m = v);
        slider(x, y + 222, T.t("scale.ng"), Settings.ng, v -> Settings.ng = v);
        button(() -> T.t("builtin_model"), left(), paletteY() + 90, 150, () -> {
            changed = true;
            MuzzleModel.loadBuiltIn();
            part = 0;
            switched();
        });
    }

    private void slider(int x, int y, String name, int start, IntConsumer change) {
        addRenderableWidget(new SettingSlider(x, y, 150, start, 0, 40, 1, v -> name + ": " + v + "%", change));
    }

    private double value(int axis) {
        Muzzle.Cube c = cube();
        return switch (axis) {
            case 0 -> c.x;
            case 1 -> c.y;
            case 2 -> c.z;
            case 3 -> c.w;
            case 4 -> c.h;
            default -> c.d;
        };
    }

    private void nudge(int axis, double delta) {
        Muzzle.Cube c = cube();
        changed = true;
        if (axis == 0) c.x = Math.max(-16, Math.min(16, c.x + delta));
        else if (axis == 1) c.y = Math.max(-16, Math.min(16, c.y + delta));
        else if (axis == 2) c.z = Math.max(-16, Math.min(16, c.z + delta));
        else {
            double size = Math.max(.25, Math.min(8, value(axis) + delta));
            c.resize(axis == 3 ? size : c.w, axis == 4 ? size : c.h, axis == 5 ? size : c.d);
            undo.clear();
        }
        MuzzleModel.rebuild();
    }

    private void toggleWidth() {
        for (Muzzle.Cube c : MuzzleModel.cubes) {
            boolean upper = c.name.equals("atas"), teeth = c.name.equals("gigi_atas");
            if (!upper && !teeth) continue;
            double center = c.x + c.w / 2;
            double wide = c.w > (upper ? 3.5 : 2.45) ? (upper ? 3 : 2.1) : (upper ? 4 : 2.8);
            c.resize(wide, c.h, c.d);
            c.x = center - wide / 2;
            changed = true;
        }
        undo.clear();
        MuzzleModel.rebuild();
    }

    // ----- melukis -----

    private boolean inGrid(double x, double y) {
        return x >= left() && y >= gridY() && x < left() + columns() * cell() && y < gridY() + rows() * cell();
    }

    private void paint(int column, int row) {
        int[] px = pixels();
        if (moving) {
            int dx = column - lastColumn, dy = row - lastRow;
            if (dx == 0 && dy == 0) return;
            int[] out = new int[px.length];
            for (int r = 0; r < rows(); r++) {
                for (int c = 0; c < columns(); c++) {
                    // gambar berputar di tepi, jadi tidak ada piksel yang hilang
                    out[Math.floorMod(r + dy, rows()) * columns() + Math.floorMod(c + dx, columns())] = px[r * columns() + c];
                }
            }
            store(out);
        } else {
            px = px.clone();
            px[row * columns() + column] = color;
            if (mirror) px[row * columns() + columns() - 1 - column] = color;
            store(px);
        }
        lastColumn = column;
        lastRow = row;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        for (int i = 0; i < PALETTE.length; i++) {
            int px = left() + i * 21;
            if (x >= px && x < px + 18 && y >= paletteY() && y < paletteY() + 18) {
                color = PALETTE[i];
                return true;
            }
        }
        if (inGrid(x, y)) {
            remember();
            painting = true;
            lastColumn = (int) (x - left()) / cell();
            lastRow = (int) (y - gridY()) / cell();
            if (!moving) paint(lastColumn, lastRow);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (!painting) return super.mouseDragged(event, dragX, dragY);
        if (inGrid(event.x(), event.y())) {
            paint((int) (event.x() - left()) / cell(), (int) (event.y() - gridY()) / cell());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        painting = false;
        return super.mouseReleased(event);
    }

    // ----- gambar -----

    @Override
    protected void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Workspace.header(graphics, font, width);
        int[] px = pixels();
        int size = cell();
        for (int i = 0; i < px.length; i++) {
            int x = left() + i % columns() * size, y = gridY() + i / columns() * size;
            int empty = (i % columns() + i / columns()) % 2 == 0 ? 0xFF8A8A8A : 0xFF9C9C9C;
            graphics.fill(x, y, x + size, y + size, px[i] == 0 ? empty : px[i]);
        }
        for (int i = 0; i < PALETTE.length; i++) {
            int x = left() + i * 21, y = paletteY();
            graphics.fill(x - 1, y - 1, x + 19, y + 19, PALETTE[i] == color ? 0xFFFFFFFF : 0xFF000000);
            graphics.fill(x, y, x + 18, y + 18, PALETTE[i] == 0 ? 0xFF9C9C9C : PALETTE[i]);
            // penghapus ditandai garis merah
            if (PALETTE[i] == 0) graphics.fill(x + 3, y + 8, x + 15, y + 10, 0xFFCC2222);
        }
        int mid = width / 2;
        graphics.fill(mid - 70, top(), mid + 70, top() + 128, 0xC0101010);
        graphics.fill(mid + 74, top() + 176, mid + 78, top() + 196, color == 0 ? 0xFF9C9C9C : color);

        var self = minecraft.player;
        if (self == null) return;
        String name = furry ? "A" : shapeName();
        boolean word = !furry && Mouths.words().contains(name);
        Viseme viseme = word ? Viseme.DIAM : Viseme.valueOf(name);
        Talking.previewPlayer = self.getUUID();
        Talking.previewFrame = new Speech.Frame(viseme, word ? name : null, 1f);
        // kotak sempit dan skala besar supaya hanya kepala yang terlihat
        preview(graphics, mid - 70, top(), mid + 70, top() + 128,
                210, .76f, mid - turn * 20, top() + 64, self);
    }

    private boolean saveAll() {
        Settings.save();
        boolean ok = furry ? MuzzleModel.save() : Mouths.save();
        if (ok) changed = false;
        return ok;
    }

    /** Perubahan disimpan otomatis saat layar ditutup. */
    @Override
    public void removed() {
        Sync.editing = false;
        if (changed) saveAll();
        else Settings.save();
        Talking.stopPreview();
    }

    @Override
    public void onClose() {
        Compat.open(new SettingsScreen());
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
