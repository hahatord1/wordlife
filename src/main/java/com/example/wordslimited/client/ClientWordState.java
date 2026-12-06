package com.example.wordslimited.client;

import com.example.wordslimited.network.Networking.CounterSync;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client copy of every player's counter, as broadcast by the server. */
public final class ClientWordState {

    public record Entry(int words, boolean talking) {
    }

    private static final Map<UUID, Entry> ENTRIES = new ConcurrentHashMap<>();

    private ClientWordState() {
    }

    public static void update(CounterSync packet) {
        if (packet.words() < 0) {
            ENTRIES.remove(packet.player());
        } else {
            ENTRIES.put(packet.player(), new Entry(packet.words(), packet.talking()));
        }
    }

    public static Entry get(UUID player) {
        return ENTRIES.get(player);
    }
}
