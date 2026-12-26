package vocalmouth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Dasar layar VocalMouth untuk Minecraft 26.4. */
abstract class VmScreen extends Screen {
    protected VmScreen(Component title) {
        super(title);
    }

    protected abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        draw(graphics, graphics.mouseX(), graphics.mouseY());
    }

    // sama dengan preview inventory bawaan, tetapi arah pandangnya bisa ditentukan sendiri
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void preview(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int scale, float offsetY,
            float lookX, float lookY, LivingEntity entity) {
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1f);
        state.lightCoords = 15728880;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        float turnX = (float) Math.atan(((x1 + x2) / 2f - lookX) / 40f);
        float turnY = (float) Math.atan(((y1 + y2) / 2f - lookY) / 40f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(turnY * 20 * (float) (Math.PI / 180));
        rotation.mul(camera);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180 + turnX * 20;
            living.yRot = turnX * 20;
            living.xRot = -turnY * 20;
        }
        Vector3f move = new Vector3f(0, state.boundingBoxHeight / 2 + offsetY, 0);
        graphics.entity(state, scale, move, rotation, camera, x1, y1, x2, y2);
    }
}
