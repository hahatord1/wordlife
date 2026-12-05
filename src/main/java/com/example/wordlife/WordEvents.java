package com.example.wordlife;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Word economy:
 * - Each word a player sends in chat costs one word.
 * - Talking in Simple Voice Chat costs one word per second.
 * - Words regenerate one at a time, up to MAX_WORDS.
 * - At 0 words the player dies.
 * - Respawning restores the player to full words.
 * - The word count is shown above the player's head.
 */
@Mod.EventBusSubscriber(modid = WordLife.MODID)
public final class WordEvents {

    /** Maximum (and starting) number of words. */
    public static final int MAX_WORDS = 20;
    /** Ticks between word regeneration. 200 ticks = 10 seconds. */
    public static final int REGEN_TICKS = 200;
    /** Ticks of talking that cost one word. 20 ticks = 1 second, so talking costs 1 word per second. */
    public static final int VOICE_TICKS_PER_WORD = 20;
    /** A voice packet within this many milliseconds counts as talking. */
    private static final long VOICE_ACTIVE_MS = 250;

    private static final String WORDS_KEY = "wordlife:words";
    private static final String REGEN_KEY = "wordlife:regen";

    /** Last time each player sent a voice packet, filled by WordVoicePlugin. */
    private static final Map<UUID, Long> LAST_VOICE_MS = new ConcurrentHashMap<>();
    /** Talking ticks accumulated toward the next word cost. */
    private static final Map<UUID, Integer> VOICE_TICKS = new ConcurrentHashMap<>();

    private WordEvents() {}

    static void recordVoice(UUID playerId) {
        LAST_VOICE_MS.put(playerId, System.currentTimeMillis());
    }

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

    static boolean isTalking(UUID playerId) {
        Long last = LAST_VOICE_MS.get(playerId);
        return last != null && System.currentTimeMillis() - last < VOICE_ACTIVE_MS;
    }

    /** Shows the word count above the player's head by putting it in their name tag suffix. */
    static void updateNameTag(ServerPlayer player, int words) {
        Scoreboard scoreboard = player.getServer().getScoreboard();
        String teamName = "wl_" + player.getUUID().toString().replace("-", "").substring(0, 13);
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        if (scoreboard.getPlayersTeam(player.getScoreboardName()) != team) {
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
        }
        team.setPlayerSuffix(Component.literal(" [" + words + "/" + MAX_WORDS + "]")
                .withStyle(ChatFormatting.GREEN));
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        int spoken = countWords(event.getRawText());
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

        UUID id = player.getUUID();

        // Talking costs one word per second.
        if (isTalking(id)) {
            int ticks = VOICE_TICKS.merge(id, 1, Integer::sum);
            if (ticks >= VOICE_TICKS_PER_WORD) {
                VOICE_TICKS.put(id, 0);
                words = Math.max(0, words - 1);
                setWords(player, words);
            }
        }

        // Words regenerate slowly.
        CompoundTag data = player.getPersistentData();
        int regen = data.getInt(REGEN_KEY) + 1;
        if (regen >= REGEN_TICKS) {
            regen = 0;
            if (words < MAX_WORDS) {
                setWords(player, words + 1);
                words = words + 1;
            }
        }
        data.putInt(REGEN_KEY, regen);

        if (player.tickCount % 20 == 0) {
            int shown = getWords(player);
            player.displayClientMessage(
                    Component.literal("Words: " + shown + "/" + MAX_WORDS), true);
            updateNameTag(player, shown);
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
