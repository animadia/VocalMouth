package vocalmouth.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Bagian yang sama untuk Fabric, Forge, dan NeoForge. */
public final class VocalMouth {
    public static Path configDir;
    private static int ticks;

    private VocalMouth() {}

    public static void init(Path config) {
        configDir = config;
        Settings.load();
        Mouths.load();
        MuzzleModel.load();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("vocalmouth", path);
    }

    public static KeyMapping menuKey(KeyMapping.Category category) {
        return new KeyMapping("key.vocalmouth.menu", InputConstants.KEY_K, category);
    }

    public static void tick(KeyMapping menu) {
        Sync.tick();
        if (++ticks % 20 == 0 && !Sync.editing) MuzzleModel.watch();
        while (menu.consumeClick()) Compat.open(new SettingsScreen());
    }

    public static void chat(UUID sender, String text) {
        if (Settings.chat && sender != null) Talking.say(sender, text);
    }

    /** /vm tes <kalimat> | /vm muat | /vm cowo | /vm cewe */
    public static <S> LiteralArgumentBuilder<S> command(BiConsumer<S, Component> feedback) {
        LiteralArgumentBuilder<S> root = LiteralArgumentBuilder.literal("vm");
        root.then(LiteralArgumentBuilder.<S>literal("muat").executes(c -> {
            feedback.accept(c.getSource(), Component.literal(Mouths.load() + " " + T.t(MuzzleModel.load())));
            return 1;
        }));
        root.then(LiteralArgumentBuilder.<S>literal("tes")
                .then(RequiredArgumentBuilder.<S, String>argument("kalimat", StringArgumentType.greedyString()).executes(c -> {
                    var self = Minecraft.getInstance().player;
                    if (self != null) Talking.say(self.getUUID(), StringArgumentType.getString(c, "kalimat"));
                    return 1;
                })));
        for (String who : new String[] {"cowo", "cewe"}) {
            root.then(LiteralArgumentBuilder.<S>literal(who).executes(c -> {
                Settings.who = who;
                Settings.save();
                feedback.accept(c.getSource(), Component.literal(Mouths.load()));
                return 1;
            }));
        }
        return root;
    }
}
