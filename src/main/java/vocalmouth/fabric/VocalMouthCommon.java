package vocalmouth.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import vocalmouth.net.ProfilePayload;
import vocalmouth.net.Relay;

/** Jalan di client dan server: meneruskan tampilan antar pemain. */
public final class VocalMouthCommon implements ModInitializer {
    @Override
    public void onInitialize() {
        com.mojang.logging.LogUtils.getLogger().info("VocalMouth aktif (Fabric)");
        PayloadTypeRegistry.serverboundPlay().register(ProfilePayload.TYPE, ProfilePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ProfilePayload.TYPE, ProfilePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ProfilePayload.TYPE, (payload, context) ->
                Relay.receive(context.server(), context.player(), payload, (player, out) -> {
                    if (ServerPlayNetworking.canSend(player, ProfilePayload.TYPE)) ServerPlayNetworking.send(player, out);
                }));
    }
}
