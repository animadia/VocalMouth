package vocalmouth.client;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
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

/** Dasar layar VocalMouth. Cara menggambar layar berbeda antara 26.1-26.3 dan 26.4. */
abstract class VmScreen extends Screen {
    // hanya ada di 26.4 ke atas
    private static final MethodHandle NEW_SUPER = Compat.superMethod(MethodHandles.lookup(), Screen.class,
            "extractRenderState", MethodType.methodType(void.class, GuiGraphicsExtractor.class));

    protected VmScreen(Component title) {
        super(title);
    }

    protected abstract void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    // dipanggil oleh 26.1-26.3
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        draw(graphics, mouseX, mouseY);
    }

    // dipanggil oleh 26.4 ke atas
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        try {
            NEW_SUPER.invoke(this, graphics);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
        draw(graphics, mouse(graphics, "mouseX"), mouse(graphics, "mouseY"));
    }

    private static int mouse(GuiGraphicsExtractor graphics, String name) {
        return (int) Compat.call(Compat.find(GuiGraphicsExtractor.class, name), graphics);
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
