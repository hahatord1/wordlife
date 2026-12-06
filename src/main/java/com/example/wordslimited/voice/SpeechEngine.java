package com.example.wordslimited.voice;

import com.example.wordslimited.Config;
import com.example.wordslimited.WordsLimitedMod;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Local speech recognition for the player's own microphone.
 *
 * Pipeline:
 *   Simple Voice Chat mic packet (Opus, 48 kHz mono)
 *     -> decode to PCM (48 kHz)
 *     -> downsample to 16 kHz
 *     -> Vosk recognizer (offline)
 *     -> word counts sent to the server.
 *
 * All recognition work runs on a single background thread so the game never stalls.
 */
public final class SpeechEngine {

    private static final int VOICE_RATE = 48_000;
    private static final int VOSK_RATE = 16_000;
    private static final int DECIMATION = VOICE_RATE / VOSK_RATE; // 3
    private static final long SILENCE_TIMEOUT_NANOS = 800_000_000L;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, WordsLimitedMod.MOD_ID + "-speech");
        t.setDaemon(true);
        return t;
    });

    private static final WordCounter COUNTER = new WordCounter();

    private static volatile OpusDecoder decoder;
    private static volatile long lastVoiceNanos = 0L;
    private static Model model;
    private static Recognizer recognizer;
    private static boolean modelFailed = false;

    private SpeechEngine() {
    }

    /** Called once by the Simple Voice Chat plugin when the API becomes available. */
    public static void init(VoicechatApi api) {
        decoder = api.createDecoder();
        WORKER.submit(SpeechEngine::loadModel);
    }

    /** Called for every microphone packet produced by the local player. */
    public static void onMicPacket(MicrophonePacketEvent event) {
        OpusDecoder d = decoder;
        if (d == null) {
            return;
        }
        try {
            short[] pcm48 = d.decode(event.getPacket().getOpusEncodedData());
            if (pcm48 == null || pcm48.length == 0) {
                return;
            }
            lastVoiceNanos = System.nanoTime();
            COUNTER.setTalking(true);

            byte[] pcm16le = downsampleTo16kLe(pcm48);
            WORKER.submit(() -> feed(pcm16le));
        } catch (Exception e) {
            WordsLimitedMod.LOGGER.debug("Could not decode microphone packet", e);
        }
    }

    /** Called every client tick: turns TALKING off after silence. */
    public static void tick() {
        if (COUNTER.isTalking() && lastVoiceNanos != 0L
                && System.nanoTime() - lastVoiceNanos > SILENCE_TIMEOUT_NANOS) {
            COUNTER.setTalking(false);
        }
    }

    private static void loadModel() {
        if (modelFailed) {
            return;
        }
        try {
            Path path = Path.of(Config.VOSK_MODEL_PATH.get());
            if (!Files.isDirectory(path)) {
                modelFailed = true;
                WordsLimitedMod.LOGGER.error(
                        "Vosk model not found at '{}'. Download vosk-model-small-en-us-0.15 from "
                                + "alphacephei.com/vosk/models, unzip it there, and restart the game.",
                        path.toAbsolutePath());
                return;
            }
            model = new Model(path.toString());
            recognizer = new Recognizer(model, VOSK_RATE);
            WordsLimitedMod.LOGGER.info("Speech recognition ready (model: {})", path.toAbsolutePath());
        } catch (Exception e) {
            modelFailed = true;
            WordsLimitedMod.LOGGER.error("Failed to load the Vosk speech model", e);
        }
    }

    private static void feed(byte[] pcm16le) {
        if (recognizer == null) {
            return; // model missing: nothing gets counted, but the game still runs
        }
        if (recognizer.acceptWaveForm(pcm16le, pcm16le.length)) {
            String text = textOf(recognizer.getResult(), "text");
            COUNTER.onFinal(text);
        } else {
            String partial = textOf(recognizer.getPartialResult(), "partial");
            COUNTER.onPartial(partial);
        }
    }

    private static String textOf(String json, String key) {
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            return obj.has(key) ? obj.get(key).getAsString() : "";
        } catch (Exception e) {
            return "";
        }
    }

    /** Averages each group of 3 samples (48 kHz -> 16 kHz) and writes little-endian 16-bit PCM. */
    static byte[] downsampleTo16kLe(short[] pcm48) {
        int outLen = pcm48.length / DECIMATION;
        byte[] out = new byte[outLen * 2];
        for (int i = 0; i < outLen; i++) {
            int sum = 0;
            for (int j = 0; j < DECIMATION; j++) {
                sum += pcm48[i * DECIMATION + j];
            }
            short s = (short) (sum / DECIMATION);
            out[i * 2] = (byte) (s & 0xFF);
            out[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return out;
    }
}
