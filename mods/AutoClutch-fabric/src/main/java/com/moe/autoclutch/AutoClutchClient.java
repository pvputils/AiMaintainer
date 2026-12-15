package com.moe.autoclutch;

import com.moe.autoclutch.gui.AutoClutchScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.Identifier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoClutchClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("autoclutch");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("autoclutch", "main"));
    private static AutoClutchConfig config;
    private static KeyMapping openConfigKey;
    private static KeyMapping toggleKey;
    private static KeyMapping debugKey;

    public static AutoClutchConfig config() {
        if (config == null) {
            config = AutoClutchConfig.load();
        }

        return config;
    }

    public static void reloadConfig() {
        config = AutoClutchConfig.load();
    }

    public void onInitializeClient() {
        config = AutoClutchConfig.load();
        openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autoclutch.config", InputConstants.Type.KEYBOARD, InputConstants.KEY_RBRACKET, CATEGORY));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autoclutch.toggle", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));
        debugKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autoclutch.debug", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));
        ClientTickEvents.START_CLIENT_TICK.register(ClutchEngine::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(AutoClutchClient::onEndTick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("autoclutch", "status"), ClutchHud::render);
        LOGGER.info("[auto-clutch] ready (enabled={})", config.enabled);
    }

    private static void onEndTick(Minecraft client) {
        ClutchEngine.onEndTick(client);

        while (openConfigKey.consumeClick()) {
            client.setScreenAndShow(new AutoClutchScreen(client.gui.screen()));
        }

        while (toggleKey.consumeClick()) {
            config().enabled = !config().enabled;
            config().save();
            if (client.player != null) {
                client.player.sendOverlayMessage(Component.literal("Auto Clutch: " + (config().enabled ? "on" : "off")));
            }
        }

        while (debugKey.consumeClick()) {
            config().debug = !config().debug;
            config().save();
            if (client.player != null) {
                client.player.sendOverlayMessage(Component.literal("Auto Clutch debug: " + (config().debug ? "on" : "off")));
            }
        }
    }
}
