package com.example.wordlife;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod(WordLife.MODID)
public class WordLife {
    public static final String MODID = "wordlife";

    public WordLife() {
        // WordEvents uses @Mod.EventBusSubscriber, so its handlers register automatically.
        // Plasmo Voice classes only exist when Plasmo Voice is installed, so load its addon only then.
        if (ModList.get().isLoaded("plasmovoice")) {
            su.plo.voice.api.server.PlasmoVoiceServer.getAddonsLoader().load(new WordPlasmoAddon());
        }
    }
}
