package com.ltdigor.fluxflashlight;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Input intentions are resolved again against the server's actual equipment. */
public final class LampControl {
    /** OFF_HAND_USE is the use button after the right hand had nothing to do with it. */
    public enum Action { HAND_USE, HAND_KEY, HEADLAMP, OFF_HAND_USE }

    /** Where the lamp that answers an action is worn or held. */
    public enum Mount { MAIN_HAND, OFF_HAND, HEAD }

    private LampControl() {}

    /** Returns null when the action has no lamp to operate. */
    public static Mount target(LivingEntity player, Action action) {
        if (action == Action.HEADLAMP) return LampSource.headlamp(player).isEmpty() ? null : Mount.HEAD;
        if (FluxFlashlight.isFlashlight(player.getMainHandItem())) {
            return action == Action.OFF_HAND_USE ? null : Mount.MAIN_HAND;
        }
        if (action == Action.HAND_USE && !player.getMainHandItem().isEmpty()) return null;
        return FluxFlashlight.isFlashlight(player.getOffhandItem()) ? Mount.OFF_HAND : null;
    }

    public static int press(ServerPlayer player, Action action) {
        if (!player.isAlive() || player.isSpectator()) return 0;
        Mount target = target(player, action);
        if (target == null) return 0;
        InteractionHand hand = target == Mount.OFF_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack stack = target == Mount.HEAD ? LampSource.headlamp(player) : player.getItemInHand(hand);
        boolean before = LampData.enabled(stack);
        boolean enabled = LampEnergy.toggle(stack, player);
        if (target != Mount.HEAD) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new FlashlightNetwork.Press(player.getUUID(), hand, before, enabled));
        }
        player.sendSystemMessage(Component.translatable(enabled ? "message.fluxflashlight.on" : "message.fluxflashlight.off"), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK,
            SoundSource.PLAYERS, 0.4F, enabled ? 0.7F : 0.5F);
        return 1;
    }
}
