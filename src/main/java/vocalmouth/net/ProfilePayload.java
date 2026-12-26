package vocalmouth.net;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import vocalmouth.core.Look;

/**
 * Dipakai dua arah. Client ke server: player diabaikan, hello = minta tampilan semua pemain.
 * Server ke client: player = pemilik data. Data kosong = tidak membagikan lagi.
 */
public record ProfilePayload(UUID player, boolean hello, byte[] data) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ProfilePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("vocalmouth", "profile"));

    public static final StreamCodec<FriendlyByteBuf, ProfilePayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.player);
                buf.writeBoolean(payload.hello);
                buf.writeByteArray(payload.data);
            },
            buf -> new ProfilePayload(buf.readUUID(), buf.readBoolean(), buf.readByteArray(Look.MAX_BYTES)));

    @Override
    public CustomPacketPayload.Type<ProfilePayload> type() {
        return TYPE;
    }
}
