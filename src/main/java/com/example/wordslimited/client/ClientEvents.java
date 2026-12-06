package com.example.wordslimited.client;

import com.example.wordslimited.voice.SpeechEngine;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/** Client-only event handlers: draws the floating counter and drives the TALKING flag. */
public final class ClientEvents {

    private ClientEvents() {
    }

    /**
     * Replaces the name tag above each player's head with the word counter
     * ("WORDS: 998") and, while they are speaking, a red "TALKING" badge.
     */
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        ClientWordState.Entry entry = ClientWordState.get(player.getUUID());
        if (entry == null) {
            return; // no counter yet (e.g. mod not on the server): keep the normal name tag
        }

        MutableComponent line = Component.literal("WORDS: " + Math.max(0, entry.words()))
                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
        if (entry.talking()) {
            line = line.append(Component.literal("  TALKING")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        event.setContent(line);
    }

    /** Ends the TALKING state after a short stretch of silence. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        SpeechEngine.tick();
    }
}
