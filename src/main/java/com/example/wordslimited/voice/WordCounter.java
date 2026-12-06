package com.example.wordslimited.voice;

import com.example.wordslimited.network.Networking.SpeechUpdate;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Turns recognizer output into "words to subtract" and sends them to the server.
 *
 * Partial results are counted as they arrive so the number drops while you talk.
 * When a phrase is finalized, only the words that were not already counted are subtracted.
 */
final class WordCounter {

    private int countedInCurrentPhrase = 0;
    private boolean talking = false;

    /** Called with the partial text while a phrase is still being spoken. */
    synchronized void onPartial(String text) {
        int words = countWords(text);
        if (words > countedInCurrentPhrase) {
            int newWords = words - countedInCurrentPhrase;
            countedInCurrentPhrase = words;
            send(newWords, true);
        }
    }

    /** Called when the recognizer finalizes a phrase. */
    synchronized void onFinal(String text) {
        int words = countWords(text);
        int newWords = Math.max(0, words - countedInCurrentPhrase);
        countedInCurrentPhrase = 0;
        send(newWords, talking);
    }

    /** Updates the TALKING flag (no words spoken). */
    synchronized void setTalking(boolean nowTalking) {
        if (nowTalking != talking) {
            talking = nowTalking;
            send(0, nowTalking);
        }
    }

    boolean isTalking() {
        return talking;
    }

    private void send(int words, boolean isTalking) {
        talking = isTalking;
        SpeechUpdate packet = new SpeechUpdate(words, isTalking);
        Minecraft.getInstance().execute(() -> PacketDistributor.sendToServer(packet));
    }

    static int countWords(String text) {
        if (text == null) {
            return 0;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? 0 : trimmed.split("\\s+").length;
    }
}
