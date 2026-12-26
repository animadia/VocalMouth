package vocalmouth.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import vocalmouth.client.MouthLayer;
import vocalmouth.client.VocalMouth;

public final class VocalMouthFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        VocalMouth.init(FabricLoader.getInstance().getConfigDir());

        var category = KeyMapping.Category.register(VocalMouth.id("main"));
        var menu = KeyMappingHelper.registerKeyMapping(VocalMouth.menuKey(category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> VocalMouth.tick(menu));

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new MouthLayer(avatar));
        });

        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, bound, time) -> {
            if (sender != null && signed != null) VocalMouth.chat(sender.id(), signed.signedContent());
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(VocalMouth.<FabricClientCommandSource>command(FabricClientCommandSource::sendFeedback)));
    }
}
