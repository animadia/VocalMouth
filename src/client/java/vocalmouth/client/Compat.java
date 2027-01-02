package vocalmouth.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/**
 * Bagian yang berbeda antar versi 26.x, dipilih saat game berjalan supaya satu jar cukup.
 * Nama Minecraft tidak diacak sejak 26.1, jadi bisa dicari langsung lewat namanya.
 */
final class Compat {
    private Compat() {}

    /** 26.2+: gui.setScreen. 26.1: Minecraft.setScreen. */
    static void open(Screen screen) {
        Minecraft minecraft = Minecraft.getInstance();
        Method method = find(minecraft.gui.getClass(), "setScreen", Screen.class);
        if (method != null) call(method, minecraft.gui, screen);
        else call(find(Minecraft.class, "setScreen", Screen.class), minecraft, screen);
    }

    /** 26.3+: Blaze3D.openPath. 26.1 dan 26.2: Util.getPlatform().openPath. */
    static void openPath(Path path) {
        try {
            Method method = find(Class.forName("com.mojang.blaze3d.Blaze3D"), "openPath", Path.class);
            if (method != null) {
                call(method, null, path);
                return;
            }
        } catch (ClassNotFoundException e) {
            // versi tanpa Blaze3D: pakai cara lama
        }
        Util.getPlatform().openPath(path);
    }

    /** Kode tombol dibaca saat berjalan: 26.3+ memakai angka yang berbeda dari 26.1 dan 26.2. */
    static int key(String name) {
        try {
            return Class.forName("com.mojang.blaze3d.platform.InputConstants").getField(name).getInt(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Kode tombol tidak ditemukan: " + name, e);
        }
    }

    /** Method milik versi induk yang hanya ada di sebagian versi, atau null. */
    static MethodHandle superMethod(MethodHandles.Lookup lookup, Class<?> parent, String name, MethodType type) {
        try {
            return lookup.findSpecial(parent, name, type, lookup.lookupClass());
        } catch (NoSuchMethodException e) {
            return null;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static Method find(Class<?> owner, String name, Class<?>... parameters) {
        try {
            return owner.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    static Object call(Method method, Object target, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
