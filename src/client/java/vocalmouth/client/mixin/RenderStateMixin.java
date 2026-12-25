package vocalmouth.client.mixin;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vocalmouth.client.VocalMouthClient;

/** Menyimpan UUID pemain di render state supaya lapisan mulut tahu siapa yang digambar. */
@Mixin(LivingEntityRenderer.class)
abstract class RenderStateMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void vocalmouth$remember(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        ((FabricRenderState) state).setData(VocalMouthClient.PLAYER_ID, entity.getUUID());
    }
}
