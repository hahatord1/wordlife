package com.example.wordslimited;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * COMMON config (server/world side): config file is
 *   <world>/serverconfig/wordslimited-common.toml   (singleplayer)
 *   <server>/config/wordslimited-common.toml          (dedicated server)
 *
 * CLIENT config (your microphone/speech side): config/wordslimited-client.toml
 */
public final class Config {

    public static final ModConfigSpec COMMON_SPEC;
    public static final ModConfigSpec.IntValue STARTING_WORDS;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec.ConfigValue<String> VOSK_MODEL_PATH;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        common.push("limits");
        STARTING_WORDS = common
                .comment("How many words each player starts with. Applies when a player joins.")
                .defineInRange("startingWords", 1000, 1, 10_000_000);
        common.pop();
        COMMON_SPEC = common.build();

        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        client.push("speech");
        VOSK_MODEL_PATH = client
                .comment("Folder of an unzipped Vosk English model, e.g. vosk-model-small-en-us-0.15.",
                        "Relative paths are resolved from your Minecraft instance folder.")
                .define("voskModelPath", "config/wordslimited/vosk-model");
        client.pop();
        CLIENT_SPEC = client.build();
    }

    private Config() {
    }
}
