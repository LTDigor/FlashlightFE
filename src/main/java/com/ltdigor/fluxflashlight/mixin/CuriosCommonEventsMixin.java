package com.ltdigor.fluxflashlight.mixin;

import com.ltdigor.fluxflashlight.FlashlightEquipmentSync;
import com.ltdigor.fluxflashlight.FlashlightNetwork;
import com.ltdigor.fluxflashlight.LampEnergy;
import com.ltdigor.fluxflashlight.LampSource;
import java.lang.reflect.InvocationTargetException;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "top.theillusivec4.curios.common.event.CuriosEventHandler", remap = false)
abstract class CuriosCommonEventsMixin {
    private static final ThreadLocal<Integer> FLUXFLASHLIGHT_SLOT_INDEX =
        ThreadLocal.withInitial(() -> -1);

    @Redirect(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Ltop/theillusivec4/curios/api/type/inventory/IDynamicStackHandler;getPreviousStackInSlot(I)Lnet/minecraft/world/item/ItemStack;",
            remap = false
        ),
        require = 0,
        remap = false
    )
    private ItemStack fluxflashlight$captureCurioSlot(
        Object handler,
        int slotIndex,
        EntityTickEvent.Post event
    ) {
        FLUXFLASHLIGHT_SLOT_INDEX.set(slotIndex);
        try {
            return (ItemStack) handler.getClass().getMethod("getPreviousStackInSlot", int.class).invoke(handler, slotIndex);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Curios stack handler changed", exception);
        }
    }

    @Redirect(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;matches(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
            remap = true
        ),
        require = 0,
        remap = false
    )
    private boolean fluxflashlight$syncEnergyWithoutCuriosStateChurn(
        ItemStack current,
        ItemStack previous,
        EntityTickEvent.Post event
    ) {
        int slotIndex = FLUXFLASHLIGHT_SLOT_INDEX.get();
        FLUXFLASHLIGHT_SLOT_INDEX.set(-1);
        if (FlashlightEquipmentSync.isEnergyOnlyChange(current, previous)
            && event.getEntity() instanceof ServerPlayer player
            && slotIndex >= 0
            && LampSource.headlamp(player, slotIndex) == current
            && player.connection.hasChannel(FlashlightNetwork.HeadlampEnergy.TYPE)) {
            PacketDistributor.sendToPlayer(
                player,
                new FlashlightNetwork.HeadlampEnergy(
                    slotIndex,
                    LampEnergy.stored(current)
                )
            );

            // Advance only the mutable previous snapshot; state changes still sync normally.
            FlashlightEquipmentSync.advanceDirectEnergySnapshot(previous, current);
            return true;
        }

        return ItemStack.matches(current, previous);
    }
}
