package vocalmouth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import vocalmouth.core.Look;
import vocalmouth.core.Muzzle;
import vocalmouth.core.MuzzlePose;
import vocalmouth.core.Viseme;

public final class MouthLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = VocalMouth.id("textures/white.png");

    public MouthLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
            float limbAngle, float limbDistance) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(state.id) instanceof Player player)) return;
        UUID id = player.getUUID();
        var self = Minecraft.getInstance().player;
        boolean own = self != null && self.getUUID().equals(id);
        // sendiri: dari pengaturan; pemain lain: kiriman server, kalau ada
        Look look = own ? Sync.local() : Sync.remote(id);
        boolean shared = look != null;
        if (!shared) {
            look = new Look();
            look.front = Settings.front;
        }
        if (look.furry) {
            muzzle(poseStack, collector, light, id, look, !own && look.quads.isEmpty() ? MuzzleModel.builtIn() : look.quads);
            return;
        }
        var frame = Talking.current(id);
        if (frame == null) return;
        int[] px = Mouths.pixels(frame, look.shapes);
        if (px == null) return;
        // Kisi: kiri = -3, atas = 3 pixel di atas dagu (y model ke bawah, dagu = 0).
        float left = -3 + look.offsetX + look.x * .25f;
        float top = -3 - (look.offsetY + look.y * .25f);
        // wajah ada di z = -4, lapisan rambut/topi di z = -4.5
        float depth = look.front ? -4.52f : -4.02f;

        // ukuran global: diperbesar/diperkecil dari titik tengah mulut
        float scale = look.size / 100f;
        float centerX = left + 3, centerY = top + 1.5f;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(WHITE), (pose, out) -> {
            for (int i = 0; i < px.length; i++) {
                if (px[i] == 0) continue;
                float x = left + (i % Mouths.W) * .5f;
                float y = top + (i / Mouths.W) * .5f;
                if (y >= 0) continue; // jangan lewat dagu
                float x1 = centerX + (x - centerX) * scale, y1 = centerY + (y - centerY) * scale;
                float side = .5f * scale;
                quad(pose, out, x1 / 16, y1 / 16, (x1 + side) / 16, (y1 + side) / 16, px[i], light, depth);
            }
        });
        poseStack.popPose();
    }

    /** Gerak halus moncong, disimpan per pemain. */
    private static final class Motion {
        float open;
        long last;
    }

    private final Map<UUID, Motion> motions = new HashMap<>();

    private void muzzle(PoseStack poseStack, SubmitNodeCollector collector, int light, UUID id, Look look,
            List<Muzzle.Quad> quads) {
        var frame = Talking.current(id);
        float voice = Talking.voiceLevel(id);
        Viseme heard = voice >= 0 && Settings.vowels ? Talking.voiceShape(id) : null;
        Viseme shape = voice >= 0 ? heard != null ? heard : Viseme.A : frame != null ? frame.viseme() : Viseme.DIAM;
        // bukaan mengikuti volume, lalu disesuaikan dengan vokalnya (A paling lebar, U paling sempit)
        float spoken = heard == null ? voice : voice * switch (heard) {
            case A -> 1f;
            case O -> .85f;
            case E -> .7f;
            case I -> .55f;
            case U -> .5f;
            default -> .3f;
        };
        float target = voice >= 0 ? spoken : id.equals(Talking.previewPlayer) ? Talking.previewOpen
                : frame != null ? frame.open() : shape.open;
        long now = System.currentTimeMillis();
        Motion motion = motions.computeIfAbsent(id, key -> new Motion());
        motion.open += (target - motion.open) * (float) (1 - Math.exp(-(now - motion.last) / (voice >= 0 ? 25.0 : 50.0)));
        motion.last = now;
        MuzzlePose pose = MuzzlePose.of(shape, motion.open, look.upper, look.lower,
                new MuzzlePose.Scales(look.ie, look.uo, look.m, look.ng));
        float z1 = look.z1 * .25f, z2 = look.z2 * .25f;

        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        collector.order(1).submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(WHITE), (matrix, out) -> {
            // bagian dalam mulut
            if (pose.lowerDeg() > .5f) {
                quad(matrix, out, -1.3f / 16, -1.8f / 16, 1.3f / 16, 0, 0xFF3A0D0A, light, -4.55f);
            }
            for (var q : quads) {
                float[] n = q.normal();
                for (int i = 0; i < 4; i++) {
                    float[] p = Muzzle.move(q.group(), q.points()[i * 3], q.points()[i * 3 + 1], q.points()[i * 3 + 2],
                            pose, z1, z2);
                    out.addVertex(matrix, p[0] / 16, p[1] / 16, p[2] / 16)
                            .setColor((q.argb() >> 16) & 255, (q.argb() >> 8) & 255, q.argb() & 255, 255)
                            .setUv(.5f, .5f)
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(light)
                            .setNormal(matrix, n[0], n[1], n[2]);
                }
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
