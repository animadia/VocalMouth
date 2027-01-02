package vocalmouth.client;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import vocalmouth.core.Look;
import vocalmouth.net.ProfilePayload;

/** Sisi client: kirim tampilan sendiri, simpan tampilan pemain lain. */
public final class Sync {
    private static final Map<UUID, Look> REMOTE = new HashMap<>();
    private static BooleanSupplier canSend = () -> false;
    private static Consumer<ProfilePayload> sender = payload -> {};
    private static Object connection;
    private static byte[] sent;
    private static int wait;
    /** true selama layar Edit terbuka: perubahan dikirim setelah disimpan. */
    static boolean editing;

    private Sync() {}

    public static void connect(BooleanSupplier can, Consumer<ProfilePayload> send) {
        canSend = can;
        sender = send;
    }

    static Look remote(UUID player) {
        return REMOTE.get(player);
    }

    /** Kata khusus milik pemain itu, supaya gambar khususnya ikut muncul. */
    static Set<String> words(UUID player) {
        Look look = REMOTE.get(player);
        return look != null ? look.words : Mouths.words();
    }

    static String status() {
        if (Minecraft.getInstance().getConnection() == null) return "";
        return canSend.getAsBoolean() ? "" : " " + T.t("no_server");
    }

    static void tick() {
        var client = Minecraft.getInstance();
        var current = client.getConnection();
        if (current != connection) {
            connection = current;
            REMOTE.clear();
            sent = null;
            wait = 0;
        }
        if (current == null || client.player == null || editing || --wait > 0) return;
        wait = 20; // sekali per detik
        if (!canSend.getAsBoolean()) return;
        var self = client.player.getUUID();
        if (!Settings.share) {
            REMOTE.clear();
            if (sent != null) sender.accept(new ProfilePayload(self, false, new byte[0]));
            sent = null;
            return;
        }
        byte[] data = local().encode();
        if (!Arrays.equals(data, sent)) {
            sender.accept(new ProfilePayload(self, sent == null, data));
            sent = data;
        }
    }

    public static void receive(ProfilePayload payload) {
        var self = Minecraft.getInstance().player;
        if (!Settings.share || (self != null && self.getUUID().equals(payload.player()))) return;
        if (payload.data().length == 0) {
            REMOTE.remove(payload.player());
            return;
        }
        if (REMOTE.size() > 500) REMOTE.clear();
        try {
            REMOTE.put(payload.player(), Look.decode(payload.data()));
        } catch (Exception broken) {
            REMOTE.remove(payload.player());
        }
    }

    /** Tampilan milik sendiri dari pengaturan saat ini. */
    static Look local() {
        var look = new Look();
        look.furry = Settings.furry;
        look.front = Settings.front;
        look.x = Settings.x;
        look.y = Settings.y;
        look.size = Settings.size;
        look.upper = Settings.upper;
        look.lower = Settings.lower;
        look.z1 = Settings.z1;
        look.z2 = Settings.z2;
        look.ie = Settings.ie;
        look.uo = Settings.uo;
        look.m = Settings.m;
        look.ng = Settings.ng;
        look.offsetX = Mouths.offsetX;
        look.offsetY = Mouths.offsetY;
        look.shapes = Mouths.own();
        look.words = Mouths.words();
        look.cubes = MuzzleModel.cubes;
        look.quads = MuzzleModel.quads;
        return look;
    }
}
