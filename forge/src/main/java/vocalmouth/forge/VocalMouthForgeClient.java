package vocalmouth.forge;

import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import vocalmouth.client.MouthLayer;
import vocalmouth.client.Sync;
import vocalmouth.client.VocalMouth;

/** Hanya dipanggil di client. */
final class VocalMouthForgeClient {
    private VocalMouthForgeClient() {}

    static void init() {
        VocalMouth.init(FMLPaths.CONFIGDIR.get());

        var category = KeyMapping.Category.register(VocalMouth.id("main"));
        var menu = VocalMouth.menuKey(category);
        RegisterKeyMappingsEvent.BUS.addListener(event -> event.register(menu));
        EntityRenderersEvent.AddLayers.BUS.addListener(event -> {
            for (var type : event.getModelTypes()) {
                AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(type);
                if (renderer != null) renderer.addLayer(new MouthLayer(renderer));
            }
        });

        Sync.connect(() -> {
            var connection = Minecraft.getInstance().getConnection();
            return connection != null && VocalMouthForge.CHANNEL.isRemotePresent(connection.getConnection());
        }, payload -> VocalMouthForge.CHANNEL.send(payload, Minecraft.getInstance().getConnection().getConnection()));

        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> VocalMouth.tick(menu));
        Consumer<ClientChatReceivedEvent.Player> onChat =
                event -> VocalMouth.chat(event.getSender(), event.getPlayerChatMessage().signedContent());
        ClientChatReceivedEvent.Player.BUS.addListener(onChat);
        RegisterClientCommandsEvent.BUS.addListener(event -> event.getDispatcher()
                .register(VocalMouth.<CommandSourceStack>command((source, text) -> source.sendSuccess(() -> text, false))));
    }
}
