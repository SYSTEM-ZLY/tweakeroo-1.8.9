package com.example.examplemod;

import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Chat timestamp. */
public final class ChatTweaks
{
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");

    private ChatTweaks() {}

    public static void onChat(ClientChatReceivedEvent event)
    {
        if (!TweakConfig.on("chatTimestamp")) return;
        String prefix = "[" + LocalTime.now().format(FMT) + "] ";
        event.setMessage(Component.literal(prefix).append(event.getMessage()));
    }
}
