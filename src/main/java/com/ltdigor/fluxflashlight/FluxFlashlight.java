package com.ltdigor.fluxflashlight;

import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(FluxFlashlight.MOD_ID)
public final class FluxFlashlight {
    public static final String MOD_ID = "fluxflashlight";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD_ID);
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MOD_ID);
    public static final DeferredHolder<Item, Item> FLASHLIGHT = ITEMS.register("flashlight", () -> new HandheldLampItem(new Item.Properties()));
    public static final DeferredHolder<Item, Item> HEADLAMP = ITEMS.register("headlamp", () -> new HeadlampItem(new Item.Properties()));
    // Pistons treat the invisible carrier like the air or water it stands in for.
    public static final DeferredHolder<Block, Block> LIGHT_CARRIER = BLOCKS.register("light_carrier", () ->
        new TransientLightBlock(BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion()
            .mapColor(state -> state.getValue(TransientLightBlock.WATERLOGGED) ? MapColor.WATER : MapColor.NONE)
            .noLootTable().pushReaction(PushReaction.DESTROY)
            .lightLevel(state -> state.getValue(TransientLightBlock.LEVEL))));

    public FluxFlashlight(IEventBus bus, ModContainer container) {
        ITEMS.register(bus);
        BLOCKS.register(bus);
        LampData.COMPONENTS.register(bus);
        container.registerConfig(ModConfig.Type.SERVER, FlashlightConfig.SPEC);
        bus.addListener(LampEnergy::register);
        bus.addListener(CuriosCompatibility::setup);
        bus.addListener(FlashlightNetwork::register);
        bus.addListener(FluxFlashlight::creativeItems);
        FlashlightServerEvents.register();
    }

    public static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean isFlashlight(ItemStack stack) {
        return stack != null && stack.is(FLASHLIGHT.get());
    }

    private static void creativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FLASHLIGHT.get());
            event.accept(HEADLAMP.get());
        }
    }
}
