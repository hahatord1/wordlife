package com.example.wordslimited.network;

import com.example.wordslimited.WordsLimitedMod;
import com.example.wordslimited.client.ClientWordState;
import com.example.wordslimited.server.WordTracker;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.UUID;

/** Packets between client (speech recognizer) and server (authoritative counters). */
public final class Networking {

    private Networking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        // Client -> server: "I just spoke N words" + whether I'm currently talking.
        registrar.playToServer(SpeechUpdate.TYPE, SpeechUpdate.CODEC, SpeechUpdate::handle);

        // Server -> all clients: the current counter for one player (words == -1 means "removed").
        registrar.playToClient(CounterSync.TYPE, CounterSync.CODEC, CounterSync::handle);
    }

    public record SpeechUpdate(int wordsSpoken, boolean talking) implements CustomPacketPayload {
        public static final Type<SpeechUpdate> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(WordsLimitedMod.MOD_ID, "speech"));

        public static final StreamCodec<RegistryFriendlyByteBuf, SpeechUpdate> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SpeechUpdate::wordsSpoken,
                ByteBufCodecs.BOOL, SpeechUpdate::talking,
                SpeechUpdate::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(SpeechUpdate msg, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    WordTracker.onSpeech(player, msg.wordsSpoken(), msg.talking());
                }
            });
        }
    }

    public record CounterSync(UUID player, int words, boolean talking) implements CustomPacketPayload {
        public static final Type<CounterSync> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(WordsLimitedMod.MOD_ID, "counter"));

        public static final StreamCodec<RegistryFriendlyByteBuf, CounterSync> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, CounterSync::player,
                ByteBufCodecs.VAR_INT, CounterSync::words,
                ByteBufCodecs.BOOL, CounterSync::talking,
                CounterSync::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        static void handle(CounterSync msg, IPayloadContext context) {
            context.enqueueWork(() -> ClientWordState.update(msg));
        }
    }
}
