package vocalmouth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Cara membuka layar berbeda antar versi Minecraft. */
final class Compat {
    private Compat() {}

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
