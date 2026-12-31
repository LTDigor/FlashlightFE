package com.ltdigor.fluxflashlight.compat;

import com.ltdigor.fluxflashlight.FluxFlashlight;
import com.ltdigor.fluxflashlight.LampData;
import com.ltdigor.fluxflashlight.LampEnergy;
import java.util.ArrayList;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Loaded by JEI only when installed; no JEI dependency on the server. */
@JeiPlugin
public final class FlashlightJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid() {
        return FluxFlashlight.resource("charged_variants");
    }

    @Override public void registerItemSubtypes(ISubtypeRegistration registration) {
        var interpreter = new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack stack, UidContext context) {
                // Charge must not prevent normal recipe lookup. Names and switch state
                // also do not create extra JEI entries for otherwise identical lamps.
                if (context == UidContext.Recipe) return null;
                return LampEnergy.stored(stack) > 0 ? "charged" : "empty_battery";
            }
            @Override public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                Object subtype = getSubtypeData(stack, context);
                return subtype == null ? "" : subtype.toString();
            }
        };
        for (var entry : FluxFlashlight.ITEMS.getEntries()) {
            var item = entry.get();
            if (LampData.isLamp(new ItemStack(item)))
                registration.registerSubtypeInterpreter(item, interpreter);
        }
    }

    @Override public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        var variants = new ArrayList<ItemStack>();
        // The normal item list already contains the empty handheld item.
        for (var entry : FluxFlashlight.ITEMS.getEntries()) {
            ItemStack stack = new ItemStack(entry.get());
            if (LampData.isLamp(stack)) {
                chargeFully(stack);
                variants.add(stack);
            }
        }
        registration.addExtraItemStacks(variants);
    }

    private static void chargeFully(ItemStack stack) {
        var energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (energy != null) energy.receiveEnergy(energy.getMaxEnergyStored(), false);
    }
}
