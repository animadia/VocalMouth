package vocalmouth.core;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Folder di config/vocalmouth/:
 * preset/&lt;nama&gt;/ berisi salinan tampilan, model/ berisi file .bbmodel dari Blockbench.
 */
public final class Presets {
    public static final String MOUTH = "mulut.json", MODEL = "moncong.bbmodel", LOOK = "setelan.properties";
    private static final String[] FILES = {MOUTH, MODEL, LOOK};

    private final Path presets, models;

    public Presets(Path root) {
        presets = root.resolve("preset");
        models = root.resolve("model");
    }

    public Path presetFolder() throws IOException {
        return Files.createDirectories(presets);
    }

    public Path modelFolder() throws IOException {
        return Files.createDirectories(models);
    }

    /** Nama aman untuk dipakai sebagai nama file di semua sistem; kosong kalau tidak ada yang tersisa. */
    public static String clean(String name) {
        String out = name.replaceAll("[^\\p{L}\\p{N} _-]", "").strip();
        if (out.length() > 32) out = out.substring(0, 32).strip();
        return out.matches("(?i)con|prn|aux|nul|com[0-9]|lpt[0-9]") ? out + "_" : out;
    }

    public List<String> list() {
        List<String> out = new ArrayList<>();
        try (DirectoryStream<Path> found = Files.newDirectoryStream(presets, Files::isDirectory)) {
            for (Path p : found) {
                String name = p.getFileName().toString();
                if (name.equals(clean(name))) out.add(name);
            }
        } catch (IOException none) {
            return out;
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public List<String> models() {
        List<String> out = new ArrayList<>();
        try (DirectoryStream<Path> found = Files.newDirectoryStream(models, Files::isRegularFile)) {
            for (Path p : found) {
                String name = p.getFileName().toString();
                if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".bbmodel")) out.add(name);
            }
        } catch (IOException none) {
            return out;
        }
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public Path model(String file) {
        return models.resolve(file);
    }

    public Path preset(String name) throws IOException {
        String safe = clean(name);
        if (safe.isEmpty()) throw new IOException("nama kosong");
        return presets.resolve(safe);
    }

    public boolean exists(String name) {
        String safe = clean(name);
        return !safe.isEmpty() && Files.isDirectory(presets.resolve(safe));
    }

    /** Nama yang belum terpakai: "nama", "nama 2", "nama 3", ... */
    public String free(String name) {
        String base = clean(name);
        if (base.isEmpty()) base = "preset";
        String candidate = base;
        for (int n = 2; exists(candidate); n++) {
            String tail = " " + n;
            candidate = base.substring(0, Math.min(base.length(), 32 - tail.length())).strip() + tail;
        }
        return candidate;
    }

    public void duplicate(String from, String to) throws IOException {
        Path source = preset(from), target = preset(to);
        if (!Files.isDirectory(source)) throw new IOException("preset tidak ada");
        if (Files.exists(target)) throw new IOException("nama sudah dipakai");
        Files.createDirectories(target);
        for (String file : FILES) {
            if (Files.isRegularFile(source.resolve(file))) Files.copy(source.resolve(file), target.resolve(file));
        }
    }

    /** Hanya menghapus file milik mod; folder tetap ada kalau pemain menaruh file lain di dalamnya. */
    public void delete(String name) throws IOException {
        Path folder = preset(name);
        for (String file : FILES) Files.deleteIfExists(folder.resolve(file));
        try (DirectoryStream<Path> left = Files.newDirectoryStream(folder)) {
            if (left.iterator().hasNext()) throw new IOException("folder berisi file lain, tidak dihapus");
        }
        Files.delete(folder);
    }

    /** Menyalin file preset ke file aktif. File aktif lama disimpan sebagai .bak. */
    public static void restore(Path from, Path active) throws IOException {
        if (!Files.isRegularFile(from)) return;
        if (Files.size(from) > 4_000_000) throw new IOException("file lebih dari 4 MB");
        if (Files.exists(active)) {
            Files.copy(active, active.resolveSibling(active.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        }
        Files.copy(from, active, StandardCopyOption.REPLACE_EXISTING);
    }
}
