package vocalmouth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Membuka semua layar dan menggerakkan mulut di dalam game, lalu mengambil gambar. */
public final class SelfTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.waitTicks(60);
            context.getInput().pressKey(InputConstants.KEY_K);
            context.waitForScreen(SettingsScreen.class);
            shot(context, "1-menu");
            context.setScreen(EditScreen::new);
            shot(context, "2-edit");
            context.setScreen(() -> new PresetScreen(new SettingsScreen()));
            shot(context, "3-preset");
            context.setScreen(BlockbenchScreen::new);
            shot(context, "4-blockbench");
            context.setScreen(() -> new ColorScreen(new SettingsScreen(), 0xFF884422, color -> {}));
            shot(context, "5-warna");
            context.setScreen(() -> null);
            for (boolean furry : new boolean[] {false, true}) {
                context.runOnClient(minecraft -> {
                    Settings.furry = furry;
                    minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                    Talking.say(minecraft.player.getUUID(), "aaaa apa tempe bereskeun");
                });
                context.waitTicks(3);
                context.takeScreenshot(furry ? "7-moncong" : "6-mulut");
            }
        }
    }

    private static void shot(ClientGameTestContext context, String name) {
        context.waitTicks(10);
        context.takeScreenshot(name);
    }
}
