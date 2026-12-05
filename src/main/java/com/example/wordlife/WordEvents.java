package com.example.wordlife;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Word economy:
 * - Each word a player sends in chat costs one word.
 * - Words regenerate one at a time, up to MAX_WORDS.
 * - At 0 words the player dies.
 * - Respawning restores the player to full words.
 */
@Mod.EventBusSubscriber(modid = WordLife.MODID)
public final class WordEvents {

    /** Maximum (and starting) number of words. */
    public static final int MAX_WORDS = 20;
    /** Ticks between word regeneration. 200 ticks = 10 seconds. */
    public static final int REGEN_TICKS = 200;

    private static final String WORDS_KEY = "wordlife:words";
    private static final String REGEN_KEY = "wordlife:regen";

    private WordEvents() {}

    static int getWords(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(WORDS_KEY)) {
            data.putInt(WORDS_KEY, MAX_WORDS);
        }
        return data.getInt(WORDS_KEY);
    }

    static void setWords(ServerPlayer player, int words) {
        int clamped = Math.max(0, Math.min(MAX_WORDS, words));
        player.getPersistentData().putInt(WORDS_KEY, clamped);
    }

    static int countWords(String message) {
        String trimmed = message.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }
        return trimmed.split("\\s+").length;
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        int spoken = countWords(event.getMessage());
        if (spoken == 0) {
            return;
        }
        int remaining = getWords(player) - spoken;
        setWords(player, remaining);
        if (remaining <= 0) {
            // Death is handled in the tick handler so it runs on the server tick.
            player.sendSystemMessage(Component.literal("You have no words left.").withStyle(ChatFormatting.RED));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.player;
        if (player.isDeadOrDying()) {
            return;
        }

        int words = getWords(player);
        if (words <= 0) {
            player.kill();
            return;
        }

        CompoundTag data = player.getPersistentData();
        int regen = data.getInt(REGEN_KEY) + 1;
        if (regen >= REGEN_TICKS) {
            regen = 0;
            if (words < MAX_WORDS) {
                setWords(player, words + 1);
            }
        }
        data.putInt(REGEN_KEY, regen);

        if (player.tickCount % 20 == 0) {
            player.displayClientMessage(
                    Component.literal("Words: " + getWords(player) + "/" + MAX_WORDS), true);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        Player fresh = event.getEntity();
        CompoundTag oldData = original.getPersistentData();
        int words = event.isWasDeath() ? MAX_WORDS : oldData.getInt(WORDS_KEY);
        if (!oldData.contains(WORDS_KEY) && !event.isWasDeath()) {
            words = MAX_WORDS;
        }
        fresh.getPersistentData().putInt(WORDS_KEY, Math.max(0, Math.min(MAX_WORDS, words)));
    }
}
