package vocalmouth.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class VocalMouthClient implements ClientModInitializer {
    public static final RenderStateDataKey<UUID> PLAYER_ID = RenderStateDataKey.create(() -> "vocalmouth player id");

    @Override
    public void onInitializeClient() {
        Settings.load();
        Mouths.load();
        MuzzleModel.load();

        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("vocalmouth", "main"));
        var menu = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.vocalmouth.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) client.setScreen(new SettingsScreen());
        });

        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new MouthLayer(avatar));
        });

        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, bound, time) -> {
            if (Settings.chat && sender != null && signed != null) Talking.say(sender.id(), signed.signedContent());
        });

        // /vm tes <kalimat> | /vm muat | /vm cowo | /vm cewe
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
            var root = ClientCommands.literal("vm")
                    .then(ClientCommands.literal("muat").executes(c -> {
                        c.getSource().sendFeedback(Component.literal(Mouths.load() + " " + MuzzleModel.load()));
                        return 1;
                    }))
                    .then(ClientCommands.literal("tes")
                            .then(ClientCommands.argument("kalimat", StringArgumentType.greedyString()).executes(c -> {
                                Talking.say(c.getSource().getPlayer().getUUID(), StringArgumentType.getString(c, "kalimat"));
                                return 1;
                            })));
            for (String who : new String[] {"cowo", "cewe"}) {
                root.then(ClientCommands.literal(who).executes(c -> {
                    Settings.who = who;
                    Settings.save();
                    c.getSource().sendFeedback(Component.literal(Mouths.load()));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });
    }
}
