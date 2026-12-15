package com.moe.autoclutch;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ClutchEngine {
    private static double apexY = Double.NaN;
    private static int placements = 0;
    private static boolean restorePending = false;
    private static float savedYaw = 0.0F;
    private static float savedPitch = 0.0F;
    public static String status = "idle";
    public static double lastPredictedFall = 0.0;
    public static int lastTicksToImpact = -1;
    public static double lastDistance = -1.0;
    public static boolean armed = false;

    private ClutchEngine() {
    }

    public static void onStartTick(Minecraft client) {
        AutoClutchConfig config = AutoClutchClient.config();
        LocalPlayer player = client.player;
        ClientLevel level = client.level;
        armed = false;
        if (player == null || level == null || client.gameMode == null) {
            resetFall(Double.NaN);
            status = "no world";
            return;
        }

        boolean grounded = player.onGround() || player.isInWater() || player.isInLava()
                || player.onClimbable() || player.isPassenger();
        if (grounded) {
            resetFall(player.getY());
        } else if (Double.isNaN(apexY) || player.getY() > apexY) {
            apexY = player.getY();
        }

        if (!config.enabled) {
            status = "off";
        } else if (config.pauseInMenus && client.gui.screen() != null) {
            status = "menu";
        } else if (grounded) {
            status = "grounded";
        } else if (player.isSpectator() || player.getAbilities().flying) {
            status = "flying";
        } else if (config.skipInCreative && player.isCreative()) {
            status = "creative";
        } else if (config.skipWhileGliding && player.isFallFlying()) {
            status = "gliding";
        } else {
            checkLanding(client, player, level, config);
        }
    }

    private static void checkLanding(Minecraft client, LocalPlayer player, ClientLevel level, AutoClutchConfig config) {
        double velocityY = player.getDeltaMovement().y;
        if (-velocityY < config.minFallSpeed) {
            status = "not falling";
            return;
        }

        InteractionHand hand = findCobweb(player, config);
        if (hand == null) {
            status = "no cobweb held";
            return;
        }

        armed = true;
        if (placements >= config.maxPlacementsPerFall) {
            status = "budget spent";
            return;
        }
        if (config.minPitch > 0.0 && player.getXRot() < config.minPitch) {
            status = "look down";
            return;
        }

        Vec3 feet = player.position();
        Vec3 scanEnd = feet.add(0.0, -config.scanDepth, 0.0);
        BlockHitResult floorHit = level.clip(new ClipContext(feet, scanEnd, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (floorHit.getType() != HitResult.Type.BLOCK || floorHit.getDirection() != Direction.UP) {
            status = "no floor found";
            lastTicksToImpact = -1;
            return;
        }

        BlockPos floor = floorHit.getBlockPos();
        BlockPos target = floor.above();
        double surfaceY = floorHit.getLocation().y;
        lastPredictedFall = Math.max(0.0, apexY - surfaceY);
        if (!level.getBlockState(target).canBeReplaced()) {
            status = "target blocked";
        } else if (config.skipIfLandingSafe && landingIsSafe(level, floor, target, config)) {
            status = "landing is safe";
        } else if (lastPredictedFall < config.minFallBlocks) {
            status = "fall too short";
        } else {
            Vec3 aimPoint = new Vec3(floor.getX() + 0.5, surfaceY, floor.getZ() + 0.5);
            lastDistance = player.getEyePosition().distanceTo(aimPoint);
            if (lastDistance > config.maxReach) {
                status = "out of reach";
                return;
            }

            lastTicksToImpact = ticksUntilFallen(player.getY() - (surfaceY + 1.0), velocityY);
            if (lastTicksToImpact > config.placeLeadTicks) {
                status = "waiting";
            } else {
                place(client, player, config, hand, floor, aimPoint);
            }
        }
    }

    public static void onEndTick(Minecraft client) {
        if (restorePending) {
            restorePending = false;
            LocalPlayer player = client.player;
            if (player != null) {
                player.setYRot(savedYaw);
                player.setXRot(savedPitch);
            }
        }
    }

    private static void place(Minecraft client, LocalPlayer player, AutoClutchConfig config, InteractionHand hand, BlockPos floor, Vec3 aimPoint) {
        if (config.rotationMode == AutoClutchConfig.RotationMode.LOOK) {
            savedYaw = player.getYRot();
            savedPitch = player.getXRot();
            aimAt(player, aimPoint);
            restorePending = config.restoreRotation;
        }

        BlockHitResult hit = new BlockHitResult(aimPoint, Direction.UP, floor, false);
        SwingAnimation animation = player.getItemInHand(hand).getInteractAnimation();
        InteractionResult result = client.gameMode.useItemOn(player, hand, hit);
        if (result.consumesAction()) {
            placements++;
            status = "placed";
            if (config.swingHand) {
                player.swing(hand, animation, false);
            }

            notify(player, config, String.format("Auto Clutch: web at %d %d %d (%.1f block fall)", floor.getX(), floor.getY() + 1, floor.getZ(), lastPredictedFall));
        } else {
            status = "rejected";
        }
    }

    private static void aimAt(LocalPlayer player, Vec3 target) {
        Vec3 eye = player.getEyePosition();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDistance)));
        player.setYRot(yaw);
        player.setXRot(pitch);
    }

    private static InteractionHand findCobweb(LocalPlayer player, AutoClutchConfig config) {
        ItemStack mainHandStack = player.getMainHandItem();
        if (mainHandStack.is(Items.COBWEB)) {
            return InteractionHand.MAIN_HAND;
        } else {
            return config.useOffHand && player.getOffhandItem().is(Items.COBWEB) ? InteractionHand.OFF_HAND : null;
        }
    }

    private static boolean landingIsSafe(ClientLevel level, BlockPos floor, BlockPos target, AutoClutchConfig config) {
        return level.getFluidState(target).isEmpty() && level.getFluidState(floor).isEmpty()
            ? isSafeBlock(level.getBlockState(floor), config) || isSafeBlock(level.getBlockState(target), config)
            : true;
    }

    private static boolean isSafeBlock(BlockState state, AutoClutchConfig config) {
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        String blockPath = blockId.contains(":") ? blockId.substring(blockId.indexOf(':') + 1) : blockId;

        for (String entry : config.safeLandingBlocks) {
            if (entry != null && !entry.isBlank()) {
                String configuredId = entry.trim().toLowerCase();
                if (configuredId.equals(blockId) || configuredId.equals(blockPath)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static int ticksUntilFallen(double distance, double velocityY) {
        if (distance <= 0.0) {
            return 0;
        } else {
            double fallen = 0.0;
            double predictedVelocityY = velocityY;

            for (int tick = 1; tick <= 200; tick++) {
                predictedVelocityY = (predictedVelocityY - 0.08) * 0.98;
                fallen -= predictedVelocityY;
                if (fallen >= distance) {
                    return tick;
                }
            }

            return Integer.MAX_VALUE;
        }
    }

    private static void notify(LocalPlayer player, AutoClutchConfig config, String message) {
        switch (config.notify) {
            case ACTION_BAR:
                player.sendOverlayMessage(Component.literal(message));
                break;
            case CHAT:
                player.sendSystemMessage(Component.literal(message));
        }
    }

    private static void resetFall(double y) {
        apexY = y;
        placements = 0;
        lastPredictedFall = 0.0;
        lastTicksToImpact = -1;
        lastDistance = -1.0;
    }
}
