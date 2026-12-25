package vocalmouth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public final class MouthLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("vocalmouth", "textures/white.png");

    public MouthLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
            float limbAngle, float limbDistance) {
        UUID id = ((FabricRenderState) state).getData(VocalMouthClient.PLAYER_ID);
        if (id == null) return;
        var frame = Talking.current(id);
        if (frame == null) return;
        var self = Minecraft.getInstance().player;
        boolean own = self != null && self.getUUID().equals(id);
        int[] px = Mouths.pixels(frame, own);
        if (px == null) return;
        // Kisi: kiri = -3, atas = 3 pixel di atas dagu (y model ke bawah, dagu = 0).
        float left = -3 + (own ? Mouths.offsetX + Settings.x * .25f : 0);
        float top = -3 - (own ? Mouths.offsetY + Settings.y * .25f : 0);
        // wajah ada di z = -4, lapisan rambut/topi di z = -4.5
        float depth = Settings.front ? -4.52f : -4.02f;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(WHITE), (pose, out) -> {
            for (int i = 0; i < px.length; i++) {
                if (px[i] == 0) continue;
                float x = left + (i % Mouths.W) * .5f;
                float y = top + (i / Mouths.W) * .5f;
                if (y >= 0) continue; // jangan lewat dagu
                quad(pose, out, x / 16, y / 16, (x + .5f) / 16, (y + .5f) / 16, px[i], light, depth);
            }
        });
        poseStack.popPose();
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, float x1, float y1, float x2, float y2,
            int argb, int light, float depth) {
        vertex(pose, out, x1, y1, argb, light, depth);
        vertex(pose, out, x1, y2, argb, light, depth);
        vertex(pose, out, x2, y2, argb, light, depth);
        vertex(pose, out, x2, y1, argb, light, depth);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, int argb, int light, float depth) {
        out.addVertex(pose, x, y, depth / 16)
                .setColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, 255)
                .setUv(.5f, .5f)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 0, -1);
    }
}
