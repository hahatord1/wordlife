package com.example.wordlife;

import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.api.server.PlasmoVoiceServer;
import su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent;

/**
 * Connects Plasmo Voice to Word Life. Every audio packet from a speaking player
 * marks that player as talking, and WordEvents charges words for it.
 * This class is only loaded when Plasmo Voice is installed.
 */
@Addon(id = "wordlife", name = "Word Life", version = "1.0.0", authors = {"Claude"})
public class WordPlasmoAddon implements AddonInitializer {

    @InjectPlasmoVoice
    private PlasmoVoiceServer voiceServer;

    @Override
    public void onAddonInitialize() {
    }

    @Override
    public void onAddonShutdown() {
    }

    @EventSubscribe
    public void onSpeak(PlayerSpeakEvent event) {
        WordEvents.recordVoice(event.getPlayer().getInstance().getUuid());
    }
}
