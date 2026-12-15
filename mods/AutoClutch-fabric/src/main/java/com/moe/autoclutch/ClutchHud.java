package com.moe.autoclutch;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ClutchHud {
    private static final int GREEN = -11141291;
    private static final int GREY = -5592406;
    private static final int RED = -43691;

    private ClutchHud() {
    }

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        AutoClutchConfig config = AutoClutchClient.config();
        if (config.showHud) {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.gui.screen() == null && !client.gui.hud.isHidden()) {
                int x = config.hudX;
                int y = config.hudY;
                int lineHeight = client.font.lineHeight + 2;
                int color = !config.enabled ? RED : (ClutchEngine.armed ? GREEN : GREY);
                String label = "Auto Clutch: " + (!config.enabled ? "off" : ClutchEngine.status);
                graphics.text(client.font, label, x, y, color);
                if (config.debug) {
                    String debugLine = String.format(
                        "fall %.1f / %.1f  dist %.1f  impact %s",
                        ClutchEngine.lastPredictedFall,
                        config.minFallBlocks,
                        ClutchEngine.lastDistance,
                        ClutchEngine.lastTicksToImpact < 0 ? "-" : ClutchEngine.lastTicksToImpact + "t"
                    );
                    graphics.text(client.font, debugLine, x, y + lineHeight, GREY);
                }
            }
        }
    }
}
