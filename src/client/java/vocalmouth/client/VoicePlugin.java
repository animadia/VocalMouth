package vocalmouth.client;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import net.minecraft.client.Minecraft;

/** Dimuat oleh Simple Voice Chat kalau mod itu terpasang. */
@ForgeVoicechatPlugin
public final class VoicePlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return "vocalmouth";
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        // suara mikrofon sendiri
        registration.registerEvent(ClientSoundEvent.class, event -> {
            var self = Minecraft.getInstance().player;
            if (self != null) Talking.hear(self.getUUID(), event.getRawAudio());
        });
        // suara pemain lain
        registration.registerEvent(ClientReceiveSoundEvent.EntitySound.class,
                event -> Talking.hear(event.getEntityId(), event.getRawAudio()));
    }
}
