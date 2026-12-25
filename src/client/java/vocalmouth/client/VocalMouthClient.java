package vocalmouth.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;

public final class VocalMouthClient implements ClientModInitializer {
    public static final RenderStateDataKey<UUID> PLAYER_ID = RenderStateDataKey.create(() -> "vocalmouth player id");

    @Override
    public void onInitializeClient() {
        Mouths.load();

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new MouthLayer(avatar));
        });

        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, bound, time) -> {
            if (sender != null && signed != null) Talking.say(sender.id(), signed.signedContent());
        });

        // /vm tes <kalimat> | /vm muat | /vm cowo | /vm cewe
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
            var root = ClientCommands.literal("vm")
                    .then(ClientCommands.literal("muat").executes(c -> {
                        c.getSource().sendFeedback(Component.literal(Mouths.load()));
                        return 1;
                    }))
                    .then(ClientCommands.literal("tes")
                            .then(ClientCommands.argument("kalimat", StringArgumentType.greedyString()).executes(c -> {
                                Talking.say(c.getSource().getPlayer().getUUID(), StringArgumentType.getString(c, "kalimat"));
                                return 1;
                            })));
            for (String who : new String[] {"cowo", "cewe"}) {
                root.then(ClientCommands.literal(who).executes(c -> {
                    Mouths.who = who;
                    c.getSource().sendFeedback(Component.literal(Mouths.load()));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });
    }
}
