package com.example.wordslimited.server;

import com.example.wordslimited.Config;
import com.example.wordslimited.network.Networking.CounterSync;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side source of truth for every player's remaining word count. */
public final class WordTracker {

    private static final Map<UUID, PlayerWords> PLAYERS = new ConcurrentHashMap<>();

    private WordTracker() {
    }

    /** Mutable per-player state. Only touched on the server thread. */
    private static final class PlayerWords {
        int remaining;
        boolean talking;

        PlayerWords(int remaining) {
            this.remaining = remaining;
        }
    }

    public static void onJoin(ServerPlayer joined) {
        PlayerWords state = new PlayerWords(Config.STARTING_WORDS.get());
        PLAYERS.put(joined.getUUID(), state);

        // Tell the newcomer about everyone already online...
        for (Map.Entry<UUID, PlayerWords> entry : PLAYERS.entrySet()) {
            if (!entry.getKey().equals(joined.getUUID())) {
                PacketDistributor.sendToPlayer(joined, toPacket(entry.getKey(), entry.getValue()));
            }
        }
        // ...and everyone online about the newcomer.
        PacketDistributor.sendToAllPlayers(toPacket(joined.getUUID(), state));
    }

    public static void onLeave(ServerPlayer left) {
        PLAYERS.remove(left.getUUID());
        PacketDistributor.sendToAllPlayers(new CounterSync(left.getUUID(), -1, false));
    }

    /** Called when a client reports words it has recognized from its microphone. */
    public static void onSpeech(ServerPlayer player, int wordsSpoken, boolean talking) {
        PlayerWords state = PLAYERS.computeIfAbsent(player.getUUID(),
                id -> new PlayerWords(Config.STARTING_WORDS.get()));

        // Clamp so a malicious client can't send absurd numbers in one go.
        int spoken = Math.max(0, Math.min(wordsSpoken, 100));
        state.remaining = Math.max(0, state.remaining - spoken);
        state.talking = talking;

        PacketDistributor.sendToAllPlayers(toPacket(player.getUUID(), state));
    }

    private static CounterSync toPacket(UUID id, PlayerWords state) {
        return new CounterSync(id, state.remaining, state.talking);
    }
}
