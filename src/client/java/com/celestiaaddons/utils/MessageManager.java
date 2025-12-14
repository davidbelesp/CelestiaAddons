package com.celestiaaddons.utils;


import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class MessageManager {

    public static void sendMessageToPlayer(String message) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        player.displayClientMessage(Component.literal(message), false);
    }

    public static void displayActionBar(String message) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        player.displayClientMessage(Component.literal(message), true);
    }

}
