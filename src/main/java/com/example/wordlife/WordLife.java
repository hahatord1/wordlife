package com.example.wordlife;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;
import net.minecraftforge.fml.common.Mod;

@Mod(WordLife.MODID)
public class WordLife {
    public static final String MODID = "wordlife";
    private static final Logger LOGGER = LogUtils.getLogger();

    public WordLife() {
        // WordEvents uses @Mod.EventBusSubscriber, so its handlers register automatically.
        // Plasmo Voice classes only exist when Plasmo Voice is installed, so load its addon only then.
        LOGGER.info("[wordlife] constructing; plasmovoice loaded = {}", ModList.get().isLoaded("plasmovoice"));
        if (ModList.get().isLoaded("plasmovoice")) {
            su.plo.voice.api.server.PlasmoVoiceServer.getAddonsLoader().load(new WordPlasmoAddon());
        }
    }
}
