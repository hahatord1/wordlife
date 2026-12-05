package com.example.wordlife;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;

/**
 * Connects Simple Voice Chat to Word Life. Every microphone packet from a player
 * marks that player as talking, and WordEvents charges words for it.
 * This class is only loaded when Simple Voice Chat is installed.
 */
@ForgeVoicechatPlugin
public class WordVoicePlugin implements VoicechatPlugin {

    public String getPluginId() {
        return WordLife.MODID;
    }

    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, WordVoicePlugin::onMicrophonePacket);
    }

    static void onMicrophonePacket(MicrophonePacketEvent event) {
        if (event.getSenderConnection() == null) {
            return;
        }
        WordEvents.recordVoice(event.getSenderConnection().getPlayer().getUuid());
    }
}
