package com.ltdigor.fluxflashlight;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

/** Item state persists in components; the client renderer owns transient button motion. */
public final class HandheldLampItem extends Item {
    public HandheldLampItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Vanilla gets here only after the block and the entity passed, right hand first. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            NeoForge.EVENT_BUS.post(new FlashlightNetwork.HandUseEvent(player, hand));
        }
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override public boolean isBarVisible(ItemStack stack) { return LampEnergy.isBarVisible(stack); }
    @Override public int getBarWidth(ItemStack stack) { return LampEnergy.barWidth(stack); }
    @Override public int getBarColor(ItemStack stack) { return LampEnergy.BAR_COLOR; }
    @Override public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(before, after);
    }
}
