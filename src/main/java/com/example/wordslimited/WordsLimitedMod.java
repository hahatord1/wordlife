package com.example.wordslimited;

import com.example.wordslimited.client.ClientEvents;
import com.example.wordslimited.network.Networking;
import com.example.wordslimited.server.ServerEvents;
import com.mojang.logging.LogUtils;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(WordsLimitedMod.MOD_ID)
public final class WordsLimitedMod {
    public static final String MOD_ID = "wordslimited";
    public static final org.slf4j.Logger LOGGER = LogUtils.getLogger();

    public WordsLimitedMod(IEventBus modBus, ModContainer container, Dist dist) {
        container.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);

        modBus.addListener(Networking::register);
        NeoForge.EVENT_BUS.register(ServerEvents.class);

        if (dist.isClient()) {
            NeoForge.EVENT_BUS.register(ClientEvents.class);
        }
    }
}
