package com.blyson.depthstrider.mixin;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "getAttributeValue", at = @At("RETURN"), cancellable = true)
    private void depthLeggings$waterEfficiency(Holder<Attribute> attribute, CallbackInfoReturnable<Double> result) {
        Minecraft client = Minecraft.getInstance();
        if (!Attributes.WATER_MOVEMENT_EFFICIENCY.equals(attribute) || client.player == null
                || (Object) this != client.player || client.level == null) {
            return;
        }

        if (!client.isLocalServer()) {
            ServerData server = client.getCurrentServer();
            if (server == null) {
                return;
            }
            String host = server.ip.toLowerCase(Locale.ROOT).split(":", 2)[0];
            if (host.endsWith(".")) {
                host = host.substring(0, host.length() - 1);
            }
            if (!host.equals("shotbow.net") && !host.endsWith(".shotbow.net")) {
                return;
            }
        }

        var depthStrider = client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.DEPTH_STRIDER);
        int level = EnchantmentHelper.getItemEnchantmentLevel(depthStrider,
                client.player.getItemBySlot(EquipmentSlot.LEGS));
        double efficiency = Math.min(level, 3) / 3.0;
        if (level > 0 && efficiency > result.getReturnValueD()) {
            result.setReturnValue(efficiency);
        }
    }
}
