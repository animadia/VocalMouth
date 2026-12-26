package vocalmouth.neoforge;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import vocalmouth.client.MouthLayer;
import vocalmouth.client.Sync;
import vocalmouth.client.VocalMouth;
import vocalmouth.net.ProfilePayload;

@Mod(value = "vocalmouth", dist = Dist.CLIENT)
public final class VocalMouthNeoForge {
    public VocalMouthNeoForge(IEventBus modBus) {
        VocalMouth.init(FMLPaths.CONFIGDIR.get());

        var category = new KeyMapping.Category(VocalMouth.id("main"));
        var menu = VocalMouth.menuKey(category);
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(category);
            event.register(menu);
        });
        modBus.addListener(EntityRenderersEvent.AddLayers.class, event -> {
            for (var skin : event.getSkins()) {
                AvatarRenderer<AbstractClientPlayer> renderer = event.getPlayerRenderer(skin);
                if (renderer != null) renderer.addLayer(new MouthLayer(renderer));
            }
        });

        Sync.connect(() -> {
            var connection = Minecraft.getInstance().getConnection();
            return connection != null && connection.hasChannel(ProfilePayload.TYPE);
        }, payload -> ClientPacketDistributor.sendToServer(payload));

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> VocalMouth.tick(menu));
        NeoForge.EVENT_BUS.addListener(ClientChatReceivedEvent.Player.class,
                event -> VocalMouth.chat(event.getSender(), event.getPlayerChatMessage().signedContent()));
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event -> event.getDispatcher()
                .register(VocalMouth.<CommandSourceStack>command((source, text) -> source.sendSuccess(() -> text, false))));
    }
}
