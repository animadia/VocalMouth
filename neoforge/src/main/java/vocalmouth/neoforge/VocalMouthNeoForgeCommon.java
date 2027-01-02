package vocalmouth.neoforge;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import vocalmouth.client.Sync;
import vocalmouth.net.ProfilePayload;
import vocalmouth.net.Relay;

/** Jalan di client dan server: meneruskan tampilan antar pemain. */
@Mod("vocalmouth")
public final class VocalMouthNeoForgeCommon {
    public VocalMouthNeoForgeCommon(IEventBus modBus) {
        com.mojang.logging.LogUtils.getLogger().info("VocalMouth aktif (NeoForge)");
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional().playBidirectional(
                ProfilePayload.TYPE, ProfilePayload.CODEC,
                (payload, context) -> {
                    var sender = (ServerPlayer) context.player();
                    Relay.receive(sender.level().getServer(), sender, payload, (player, out) -> {
                        if (player.connection.hasChannel(ProfilePayload.TYPE)) PacketDistributor.sendToPlayer(player, out);
                    });
                },
                // hanya dijalankan di client
                (payload, context) -> Sync.receive(payload)));
    }
}
