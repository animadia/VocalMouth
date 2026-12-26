package vocalmouth.net;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Sisi server: menyimpan tampilan pemain yang online dan meneruskannya. Panggil di thread server. */
public final class Relay {
    private static final Map<UUID, byte[]> LOOKS = new HashMap<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Relay() {}

    /** send harus melewati pemain yang tidak memasang mod. */
    public static void receive(MinecraftServer server, ServerPlayer sender, ProfilePayload payload,
            BiConsumer<ServerPlayer, ProfilePayload> send) {
        var list = server.getPlayerList();
        UUID id = sender.getUUID();
        if (payload.hello()) {
            LOOKS.keySet().removeIf(other -> list.getPlayer(other) == null);
            LAST.keySet().removeIf(other -> list.getPlayer(other) == null);
            LOOKS.forEach((other, data) -> {
                if (!other.equals(id)) send.accept(sender, new ProfilePayload(other, false, data));
            });
        } else {
            // batasi pengiriman beruntun supaya tidak membanjiri pemain lain
            long now = System.currentTimeMillis();
            Long last = LAST.get(id);
            if (last != null && now - last < 500) return;
            LAST.put(id, now);
        }
        byte[] data = payload.data();
        byte[] old = data.length == 0 ? LOOKS.remove(id) : LOOKS.put(id, data);
        if (data.length == 0 ? old == null : Arrays.equals(old, data)) {
            if (!payload.hello()) return;
        }
        var update = new ProfilePayload(id, false, data);
        for (ServerPlayer other : list.getPlayers()) {
            if (!other.getUUID().equals(id)) send.accept(other, update);
        }
    }
}
