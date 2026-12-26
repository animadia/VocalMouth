package vocalmouth.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import vocalmouth.core.Muzzle;
import vocalmouth.core.Presets;

/** Preset dan file Blockbench di folder config/vocalmouth/. */
final class Library {
    private Library() {}

    static Presets presets() {
        return new Presets(VocalMouth.configDir.resolve("vocalmouth"));
    }

    private static Path mouths() {
        return VocalMouth.configDir.resolve("vocalmouth.json");
    }

    /** Menyimpan tampilan yang sedang dipakai; preset dengan nama sama ditimpa. */
    static void save(String name) throws IOException {
        Path folder = presets().preset(name);
        Files.createDirectories(folder);
        Settings.save();
        if (!Mouths.save()) throw new IOException("mulut tidak bisa ditulis");
        Files.copy(mouths(), folder.resolve(Presets.MOUTH), StandardCopyOption.REPLACE_EXISTING);
        Path model = folder.resolve(Presets.MODEL);
        if (Files.exists(MuzzleModel.file())) {
            Files.copy(MuzzleModel.file(), model, StandardCopyOption.REPLACE_EXISTING);
        } else {
            Files.writeString(model, Muzzle.save(MuzzleModel.cubes));
        }
        Settings.savePreset(folder.resolve(Presets.LOOK));
        Workspace.mark(folder.getFileName().toString());
    }

    static void load(String name) throws IOException {
        Path folder = presets().preset(name);
        if (!Files.isDirectory(folder)) throw new IOException("preset tidak ada");
        Path model = folder.resolve(Presets.MODEL);
        if (Files.isRegularFile(model)) MuzzleModel.check(model);
        Settings.loadPreset(folder.resolve(Presets.LOOK));
        Presets.restore(folder.resolve(Presets.MOUTH), mouths());
        Presets.restore(model, MuzzleModel.file());
        Mouths.load();
        MuzzleModel.load();
        Workspace.mark(folder.getFileName().toString());
    }

    /** Memakai file dari folder model sebagai moncong. */
    static void use(String file) throws IOException {
        Path source = presets().model(file);
        MuzzleModel.check(source);
        Presets.restore(source, MuzzleModel.file());
        MuzzleModel.load();
        Settings.furry = true;
        Settings.save();
    }

    /** Menulis model sekarang ke folder model tanpa menimpa file lain. Mengembalikan nama filenya. */
    static String export(String name) throws IOException {
        String base = Presets.clean(name);
        if (base.isEmpty()) base = "moncong";
        Path folder = presets().modelFolder();
        Path target = folder.resolve(base + ".bbmodel");
        for (int n = 2; Files.exists(target); n++) target = folder.resolve(base + " " + n + ".bbmodel");
        if (Files.exists(MuzzleModel.file())) {
            Files.copy(MuzzleModel.file(), target);
        } else {
            Files.writeString(target, Muzzle.save(MuzzleModel.cubes));
        }
        return target.getFileName().toString();
    }
}
