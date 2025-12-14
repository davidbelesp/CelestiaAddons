package com.celestiaaddons.smp.features;

import com.celestiaaddons.utils.MessageManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Message;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FullBright {

    private static KeyMapping fullbrightKey;
    public static boolean fullbright = false;

    public static void onInitializeClient() {

        fullbrightKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.celestiaaddons.toggle_fullbright",
                InputConstants.Type.KEYSYM,
                org.lwjgl.glfw.GLFW.GLFW_KEY_G,
                KeyMapping.Category.MISC
                ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (fullbrightKey.consumeClick()) {
                toggleFullbright(client);
            }
        });
    }

    private static void toggleFullbright(Minecraft minecraft) {
        fullbright = !fullbright;

        if (fullbright) {
            if (minecraft.player != null) {
                MessageManager.displayActionBar("§fFullbright §aEnabled");
            }
            minecraft.options.gamma().set(1.0);
        } else {
            if (minecraft.player != null) {
                MessageManager.displayActionBar("§fFullbright §cDisabled");
            }
            minecraft.options.gamma().set(minecraft.options.gamma().get());
        }
    }

}
