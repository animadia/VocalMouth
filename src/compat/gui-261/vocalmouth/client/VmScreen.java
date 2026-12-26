package vocalmouth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/** Dasar layar VocalMouth untuk Minecraft 26.1 sampai 26.3. */
abstract class VmScreen extends Screen {
    protected VmScreen(Component title) {
        super(title);
    }

    protected abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        draw(graphics, mouseX, mouseY);
    }

    static void preview(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int scale, float offsetY,
            float lookX, float lookY, LivingEntity entity) {
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x1, y1, x2, y2, scale, offsetY, lookX, lookY, entity);
    }
}
