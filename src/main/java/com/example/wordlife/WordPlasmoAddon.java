package com.example.wordlife;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import su.plo.voice.api.addon.AddonInitializer;
import su.plo.voice.api.addon.InjectPlasmoVoice;
import su.plo.voice.api.addon.annotation.Addon;
import su.plo.voice.api.event.EventSubscribe;
import su.plo.voice.api.server.PlasmoVoiceServer;
import su.plo.voice.api.server.event.audio.capture.PlayerServerActivationEvent;
import su.plo.voice.api.server.event.audio.source.PlayerSpeakEvent;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Connects Plasmo Voice to Word Life. Every audio packet from a speaking player
 * marks that player as talking, and WordEvents charges words for it.
 * This class is only loaded when Plasmo Voice is installed.
 */
@Addon(id = "wordlife", name = "Word Life", version = "1.0.0", authors = {"Claude"})
public class WordPlasmoAddon implements AddonInitializer {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<UUID> LOGGED_SPEAKERS = ConcurrentHashMap.newKeySet();

    @InjectPlasmoVoice
    private PlasmoVoiceServer voiceServer;

    @Override
    public void onAddonInitialize() {
        LOGGER.info("[wordlife] Plasmo Voice addon initialized");
    }

    @Override
    public void onAddonShutdown() {
    }

    @EventSubscribe
    public void onActivation(PlayerServerActivationEvent event) {
        UUID id = event.getPlayer().getInstance().getUuid();
        if (LOGGED_SPEAKERS.add(id)) {
            LOGGER.info("[wordlife] first Plasmo Voice activation from {}", id);
        }
        WordEvents.recordVoice(id);
    }

    @EventSubscribe
    public void onSpeak(PlayerSpeakEvent event) {
        UUID id = event.getPlayer().getInstance().getUuid();
        if (LOGGED_SPEAKERS.add(id)) {
            LOGGER.info("[wordlife] first Plasmo Voice speech packet from {}", id);
        }
        WordEvents.recordVoice(id);
    }
}
