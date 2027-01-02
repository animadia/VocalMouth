package vocalmouth.forge;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import vocalmouth.client.Sync;
import vocalmouth.net.ProfilePayload;
import vocalmouth.net.Relay;

@Mod("vocalmouth")
public final class VocalMouthForge {
    static final Channel<CustomPacketPayload> CHANNEL = ChannelBuilder
            .named(ProfilePayload.TYPE.id())
            .optional()
            .payloadChannel()
            .any()
            .bidirectional()
            .add(ProfilePayload.TYPE, ProfilePayload.CODEC, VocalMouthForge::receive)
            .build();

    public VocalMouthForge() {
        com.mojang.logging.LogUtils.getLogger().info("VocalMouth aktif (Forge)");
        if (FMLEnvironment.dist == Dist.CLIENT) VocalMouthForgeClient.init();
    }

    private static void receive(ProfilePayload payload, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            if (context.isClientSide()) {
                Sync.receive(payload);
                return;
            }
            var sender = context.getSender();
            if (sender == null) return;
            Relay.receive(sender.level().getServer(), sender, payload, (player, out) -> {
                if (CHANNEL.isRemotePresent(player.connection.getConnection())) {
                    CHANNEL.send(out, PacketDistributor.PLAYER.with(player));
                }
            });
        });
        context.setPacketHandled(true);
    }
}
