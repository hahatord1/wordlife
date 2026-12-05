package com.example.wordlife;

import net.minecraftforge.fml.common.Mod;

@Mod(WordLife.MODID)
public class WordLife {
    public static final String MODID = "wordlife";

    public WordLife() {
        // WordEvents uses @Mod.EventBusSubscriber, so its handlers register automatically.
    }
}
