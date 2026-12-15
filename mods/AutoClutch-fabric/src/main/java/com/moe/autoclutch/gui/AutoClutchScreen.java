package com.moe.autoclutch.gui;

import com.moe.autoclutch.AutoClutchClient;
import com.moe.autoclutch.AutoClutchConfig;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AutoClutchScreen extends Screen {
    private static final String[] PAGE_NAMES = new String[]{"Trigger", "Behaviour", "Feedback"};
    private final Screen parent;
    private final int page;
    private int index;

    public AutoClutchScreen(Screen parent) {
        this(parent, 0);
    }

    public AutoClutchScreen(Screen parent, int page) {
        super(Component.literal("Auto Clutch"));
        this.parent = parent;
        this.page = Math.max(0, Math.min(PAGE_NAMES.length - 1, page));
    }

    protected void init() {
        AutoClutchConfig config = AutoClutchClient.config();
        this.index = 0;
        switch (this.page) {
            case 0:
                this.toggle("Enabled", () -> config.enabled, value -> config.enabled = value);
                this.toggle("Use off hand", () -> config.useOffHand, value -> config.useOffHand = value);
                this.slider("Min fall", 0.0, 40.0, 0.5, config.minFallBlocks, value -> config.minFallBlocks = value, " blocks");
                this.slider("Min fall speed", 0.0, 2.0, 0.05, config.minFallSpeed, value -> config.minFallSpeed = value, "/tick");
                this.slider("Max reach", 1.0, 6.0, 0.1, config.maxReach, value -> config.maxReach = value, " blocks");
                this.slider("Place lead", 1.0, 20.0, 1.0, config.placeLeadTicks, value -> config.placeLeadTicks = (int)value, " ticks");
                this.slider("Scan depth", 4.0, 128.0, 4.0, config.scanDepth, value -> config.scanDepth = (int)value, " blocks");
                this.slider("Min pitch", 0.0, 90.0, 5.0, config.minPitch, value -> config.minPitch = value, "°");
                break;
            case 1:
                this.cycle("Rotation", () -> config.rotationMode.name(), () -> {
                    AutoClutchConfig.RotationMode[] modes = AutoClutchConfig.RotationMode.values();
                    config.rotationMode = modes[(config.rotationMode.ordinal() + 1) % modes.length];
                });
                this.toggle("Restore view", () -> config.restoreRotation, value -> config.restoreRotation = value);
                this.toggle("Swing hand", () -> config.swingHand, value -> config.swingHand = value);
                this.toggle("Skip if landing safe", () -> config.skipIfLandingSafe, value -> config.skipIfLandingSafe = value);
                this.toggle("Skip in creative", () -> config.skipInCreative, value -> config.skipInCreative = value);
                this.toggle("Skip while gliding", () -> config.skipWhileGliding, value -> config.skipWhileGliding = value);
                this.toggle("Pause in menus", () -> config.pauseInMenus, value -> config.pauseInMenus = value);
                this.slider("Cooldown", 0.0, 40.0, 1.0, config.cooldownTicks, value -> config.cooldownTicks = (int)value, " ticks");
                this.slider("Max per fall", 1.0, 10.0, 1.0, config.maxPlacementsPerFall, value -> config.maxPlacementsPerFall = (int)value, "");
                break;
            default:
                this.cycle("Messages", () -> config.notify.name(), () -> {
                    AutoClutchConfig.NotifyMode[] modes = AutoClutchConfig.NotifyMode.values();
                    config.notify = modes[(config.notify.ordinal() + 1) % modes.length];
                });
                this.toggle("Show HUD", () -> config.showHud, value -> config.showHud = value);
                this.toggle("Debug numbers", () -> config.debug, value -> config.debug = value);
                this.slider("HUD x", 0.0, 400.0, 2.0, config.hudX, value -> config.hudX = (int)value, "px");
                this.slider("HUD y", 0.0, 400.0, 2.0, config.hudY, value -> config.hudY = (int)value, "px");
                this.plain("Reset to defaults", () -> {
                    AutoClutchConfig defaults = new AutoClutchConfig();
                    defaults.save();
                    AutoClutchClient.reloadConfig();
                    this.reopen(this.page);
                });
                this.plain("Reload from file", () -> {
                    AutoClutchClient.reloadConfig();
                    this.reopen(this.page);
                });
        }

        int footerY = this.height - 32;
        int centerX = this.width / 2;
        this.addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            this.save();
            this.reopen(this.page - 1);
        }).bounds(centerX - 155, footerY, 40, 20).build());
        this.addRenderableWidget(
            Button.builder(Component.literal(PAGE_NAMES[this.page] + " (" + (this.page + 1) + "/" + PAGE_NAMES.length + ")"), button -> {})
                .bounds(centerX - 110, footerY, 120, 20)
                .build()
        );
        this.addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            this.save();
            this.reopen(this.page + 1);
        }).bounds(centerX + 15, footerY, 40, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose()).bounds(centerX + 60, footerY, 95, 20).build());
    }

    private int rowX() {
        return this.index % 2 == 0 ? this.width / 2 - 155 : this.width / 2 + 5;
    }

    private int rowY() {
        return 40 + this.index / 2 * 24;
    }

    private void toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
        int x = this.rowX();
        int y = this.rowY();
        this.index++;
        this.addRenderableWidget(Button.builder(Component.literal(label + ": " + (getter.getAsBoolean() ? "ON" : "OFF")), button -> {
            setter.accept(!getter.getAsBoolean());
            button.setMessage(Component.literal(label + ": " + (getter.getAsBoolean() ? "ON" : "OFF")));
        }).bounds(x, y, 150, 20).build());
    }

    private void cycle(String label, Supplier<String> getter, Runnable advance) {
        int x = this.rowX();
        int y = this.rowY();
        this.index++;
        this.addRenderableWidget(Button.builder(Component.literal(label + ": " + getter.get()), button -> {
            advance.run();
            button.setMessage(Component.literal(label + ": " + getter.get()));
        }).bounds(x, y, 150, 20).build());
    }

    private void plain(String label, Runnable action) {
        int x = this.rowX();
        int y = this.rowY();
        this.index++;
        this.addRenderableWidget(Button.builder(Component.literal(label), button -> action.run()).bounds(x, y, 150, 20).build());
    }

    private void slider(String label, double min, double max, double step, double value, DoubleConsumer setter, String unit) {
        int x = this.rowX();
        int y = this.rowY();
        this.index++;
        this.addRenderableWidget(new AutoClutchScreen.OptionSlider(x, y, 150, 20, label, unit, min, max, step, value, setter));
    }

    private void reopen(int requestedPage) {
        int nextPage = (requestedPage + PAGE_NAMES.length) % PAGE_NAMES.length;
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(new AutoClutchScreen(this.parent, nextPage));
        }
    }

    private void save() {
        AutoClutchConfig config = AutoClutchClient.config();
        config.sanitise();
        config.save();
    }

    public void onClose() {
        this.save();
        if (this.minecraft != null) {
            this.minecraft.setScreenAndShow(this.parent);
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(this.font, Component.literal("Auto Clutch — " + PAGE_NAMES[this.page]), this.width / 2, 16, 0xFFFFFFFF);
    }

    private static class OptionSlider extends AbstractSliderButton {
        private final String label;
        private final String unit;
        private final double min;
        private final double max;
        private final double step;
        private final DoubleConsumer setter;

        OptionSlider(int x, int y, int width, int height, String label, String unit, double min, double max, double step, double initial, DoubleConsumer setter) {
            super(x, y, width, height, Component.literal(label), toFraction(initial, min, max));
            this.label = label;
            this.unit = unit;
            this.min = min;
            this.max = max;
            this.step = step;
            this.setter = setter;
            this.updateMessage();
        }

        private static double toFraction(double value, double min, double max) {
            if (max <= min) {
                return 0.0;
            } else {
                double fraction = (value - min) / (max - min);
                return fraction < 0.0 ? 0.0 : (fraction > 1.0 ? 1.0 : fraction);
            }
        }

        private double actualValue() {
            double actual = this.min + this.value * (this.max - this.min);
            if (this.step > 0.0) {
                actual = Math.round(actual / this.step) * this.step;
            }

            return actual;
        }

        protected void updateMessage() {
            if (this.label != null) {
                double actual = this.actualValue();
                String formatted = this.step >= 1.0 ? String.valueOf((int)Math.round(actual)) : String.format("%.2f", actual);
                this.setMessage(Component.literal(this.label + ": " + formatted + this.unit));
            }
        }

        protected void applyValue() {
            if (this.setter != null) {
                this.setter.accept(this.actualValue());
            }
        }
    }
}
