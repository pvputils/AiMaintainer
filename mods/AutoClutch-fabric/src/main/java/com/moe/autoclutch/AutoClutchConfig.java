package com.moe.autoclutch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public class AutoClutchConfig {
    public boolean enabled = true;
    public boolean useOffHand = true;
    public boolean pauseInMenus = true;
    public boolean skipInCreative = true;
    public boolean skipWhileGliding = true;
    public double minFallBlocks = 4.0;
    public double minFallSpeed = 0.15;
    public double maxReach = 4.5;
    public int placeLeadTicks = 5;
    public int scanDepth = 48;
    public double minPitch = 0.0;
    public AutoClutchConfig.RotationMode rotationMode = AutoClutchConfig.RotationMode.LOOK;
    public boolean restoreRotation = true;
    public boolean swingHand = true;
    public int cooldownTicks = 2;
    public int maxPlacementsPerFall = 3;
    public boolean skipIfLandingSafe = true;
    public List<String> safeLandingBlocks = defaultSafeBlocks();
    public AutoClutchConfig.NotifyMode notify = AutoClutchConfig.NotifyMode.ACTION_BAR;
    public boolean showHud = true;
    public boolean debug = false;
    public int hudX = 4;
    public int hudY = 4;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static List<String> defaultSafeBlocks() {
        return new ArrayList<>(Arrays.asList("cobweb", "water", "slime_block", "hay_block", "honey_block", "powder_snow", "sweet_berry_bush"));
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("autoclutch.json");
    }

    public static AutoClutchConfig load() {
        Path file = path();
        if (Files.exists(file)) {
            try {
                AutoClutchConfig loaded = GSON.fromJson(Files.readString(file), AutoClutchConfig.class);
                if (loaded != null) {
                    loaded.sanitise();
                    return loaded;
                }
            } catch (Exception error) {
                AutoClutchClient.LOGGER.warn("[auto-clutch] could not read {}, using defaults", file, error);
            }
        }

        AutoClutchConfig defaults = new AutoClutchConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        Path file = path();

        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(this));
        } catch (Exception error) {
            AutoClutchClient.LOGGER.warn("[auto-clutch] could not write {}", file, error);
        }
    }

    public void sanitise() {
        if (this.rotationMode == null) {
            this.rotationMode = AutoClutchConfig.RotationMode.LOOK;
        }

        if (this.notify == null) {
            this.notify = AutoClutchConfig.NotifyMode.ACTION_BAR;
        }

        if (this.safeLandingBlocks == null) {
            this.safeLandingBlocks = defaultSafeBlocks();
        }

        this.minFallBlocks = clamp(this.minFallBlocks, 0.0, 60.0);
        this.minFallSpeed = clamp(this.minFallSpeed, 0.0, 4.0);
        this.maxReach = clamp(this.maxReach, 1.0, 6.0);
        this.minPitch = clamp(this.minPitch, 0.0, 90.0);
        this.placeLeadTicks = (int)clamp(this.placeLeadTicks, 1.0, 20.0);
        this.scanDepth = (int)clamp(this.scanDepth, 4.0, 128.0);
        this.cooldownTicks = (int)clamp(this.cooldownTicks, 0.0, 40.0);
        this.maxPlacementsPerFall = (int)clamp(this.maxPlacementsPerFall, 1.0, 10.0);
        this.hudX = (int)clamp(this.hudX, 0.0, 2000.0);
        this.hudY = (int)clamp(this.hudY, 0.0, 2000.0);
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : (value > max ? max : value);
    }

    public enum NotifyMode {
        NONE,
        ACTION_BAR,
        CHAT;
    }

    public enum RotationMode {
        NONE,
        LOOK;
    }
}
