package com.example.wordslimited.voice;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Hooks into Simple Voice Chat. Simple Voice Chat discovers this class through the
 * {@link ForgeVoicechatPlugin} annotation; it must be installed next to this mod.
 */
@ForgeVoicechatPlugin
public final class WordsVoicechatPlugin implements VoicechatPlugin {

    @Override
    public String getPluginId() {
        return "wordslimited";
    }

    @Override
    public void initialize(VoicechatApi api) {
        // Microphone processing only exists on the client.
        if (FMLEnvironment.dist.isClient()) {
            SpeechEngine.init(api);
        }
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        if (FMLEnvironment.dist.isClient()) {
            registration.registerEvent(MicrophonePacketEvent.class, SpeechEngine::onMicPacket);
        }
    }
}
