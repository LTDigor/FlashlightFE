package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.FlashlightConfig;
import com.ltdigor.fluxflashlight.CuriosCompatibility;
import com.ltdigor.fluxflashlight.FluxFlashlight;
import com.ltdigor.fluxflashlight.LampData;
import com.ltdigor.fluxflashlight.LampEnergy;
import com.ltdigor.fluxflashlight.LampControl;
import com.ltdigor.fluxflashlight.FlashlightNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = FluxFlashlight.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class LampClientControls {
    public static final KeyMapping HANDHELD = new KeyMapping("key.fluxflashlight.handheld", KeyConflictContext.IN_GAME,
        InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT, "key.categories.fluxflashlight");
    public static final KeyMapping HEADLAMP = new KeyMapping("key.fluxflashlight.headlamp", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.fluxflashlight");

    private static final UsePress USE_PRESS = new UsePress();

    private LampClientControls() {}

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(HANDHELD);
        event.register(HEADLAMP);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(FluxFlashlight.FLASHLIGHT.get(), FluxFlashlight.resource("enabled"),
                (stack, level, entity, seed) -> LampData.enabled(stack) ? 1 : 0);
            ItemProperties.register(FluxFlashlight.HEADLAMP.get(), FluxFlashlight.resource("enabled"),
                (stack, level, entity, seed) -> LampData.enabled(stack) ? 1 : 0);
            if (CuriosCompatibility.isLoaded()) CuriosClientCompatibility.registerRenderer();
        });
        NeoForge.EVENT_BUS.addListener(LampClientControls::tick);
        NeoForge.EVENT_BUS.addListener(LampClientControls::key);
        NeoForge.EVENT_BUS.addListener(LampClientControls::mouse);
        NeoForge.EVENT_BUS.addListener(LampClientControls::interaction);
        NeoForge.EVENT_BUS.addListener(LampClientControls::handUse);
        NeoForge.EVENT_BUS.addListener(LampClientControls::tooltip);
        OptionalDynamicLights.register();
    }

    private static boolean inGame() {
        Minecraft client = Minecraft.getInstance();
        return client.screen == null && client.getOverlay() == null && client.player != null
            && !client.player.isSpectator() && client.player.isAlive();
    }

    private static LampControl.Action handAction() {
        return HANDHELD.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT) ? LampControl.Action.HAND_USE : LampControl.Action.HAND_KEY;
    }

    /**
     * The use button also drives the flashlight. A headlamp bound to the same button cancels the
     * click before the game sees it, so the hand lamp cannot wait for the world then.
     */
    private static boolean sharesUse() {
        Minecraft client = Minecraft.getInstance();
        var use = client.options.keyUse.getKey();
        return HANDHELD.getKey().equals(use) && !(HEADLAMP.getKey().equals(use)
            && LampControl.target(client.player, LampControl.Action.HEADLAMP) != null);
    }

    /** Older servers know the right-hand message but not the off-hand one. */
    private static boolean offHandMessage() {
        var connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.hasChannel(FlashlightNetwork.OffHandToggle.TYPE);
    }

    private static boolean takesClick(LampControl.Action action) {
        return UsePress.takesClick(LampControl.target(Minecraft.getInstance().player, action), action,
            sharesUse(), offHandMessage());
    }

    private static boolean send(LampControl.Action action) {
        if (!takesClick(action)) return false;
        PacketDistributor.sendToServer(new FlashlightNetwork.Toggle(action));
        return true;
    }

    private static void key(InputEvent.Key event) {
        if (!inGame() || event.getAction() != GLFW.GLFW_PRESS) return;
        if (Minecraft.getInstance().options.keyUse.matches(event.getKey(), event.getScanCode())) USE_PRESS.pressed();
        if (HANDHELD.matches(event.getKey(), event.getScanCode()) && HANDHELD.isConflictContextAndModifierActive())
            send(handAction());
        if (HEADLAMP.matches(event.getKey(), event.getScanCode()) && HEADLAMP.isConflictContextAndModifierActive())
            send(LampControl.Action.HEADLAMP);
    }

    private static void mouse(InputEvent.MouseButton.Pre event) {
        if (!inGame() || event.getAction() != GLFW.GLFW_PRESS) return;
        boolean handled = false;
        if (Minecraft.getInstance().options.keyUse.matchesMouse(event.getButton())) USE_PRESS.pressed();
        if (HANDHELD.matchesMouse(event.getButton()) && HANDHELD.isConflictContextAndModifierActive())
            handled = send(handAction());
        if (HEADLAMP.matchesMouse(event.getButton()) && HEADLAMP.isConflictContextAndModifierActive())
            handled |= send(LampControl.Action.HEADLAMP);
        // Pre runs before vanilla marks use/attack down, so a held button cannot repeat use.
        if (handled) event.setCanceled(true);
    }

    private static void interaction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || !inGame()) return;
        if (event.getHand() == InteractionHand.MAIN_HAND) USE_PRESS.useStarted();
        else if (USE_PRESS.spentByMainHand()) {
            // No shield, torch or second lamp on the press that switched the right-hand lamp.
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        var use = Minecraft.getInstance().options.keyUse;
        // Also suppress vanilla use when a keyboard binding is shared with Use Item.
        boolean hand = HANDHELD.getKey().equals(use.getKey()) && HANDHELD.isConflictContextAndModifierActive()
            && takesClick(handAction());
        boolean head = HEADLAMP.getKey().equals(use.getKey()) && HEADLAMP.isConflictContextAndModifierActive()
            && LampControl.target(Minecraft.getInstance().player, LampControl.Action.HEADLAMP) != null;
        if (hand || head) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Only for the default setup, where the flashlight button is also the use button. */
    private static void handUse(FlashlightNetwork.HandUseEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (event.player() != client.player || !inGame() || !sharesUse()
            || !HANDHELD.isConflictContextAndModifierActive()) return;
        if (event.hand() == InteractionHand.MAIN_HAND) {
            if (LampControl.target(client.player, LampControl.Action.HAND_USE) == LampControl.Mount.MAIN_HAND
                && USE_PRESS.claimForMainHand()) {
                PacketDistributor.sendToServer(new FlashlightNetwork.Toggle(LampControl.Action.HAND_USE));
            }
        } else if (offHandMessage() && LampControl.target(client.player, LampControl.Action.OFF_HAND_USE) != null
            && USE_PRESS.claim()) {
            PacketDistributor.sendToServer(new FlashlightNetwork.OffHandToggle());
        }
    }

    private static void tick(ClientTickEvent.Post event) {
        // Actions come only from physical press events, never from repeatable click queues.
        while (HANDHELD.consumeClick()) {}
        while (HEADLAMP.consumeClick()) {}
        OptionalDynamicLights.clientTick();
    }

    private static void tooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (!LampData.isLamp(stack)) return;
        event.getToolTip().add(Component.translatable("tooltip.fluxflashlight.energy", LampEnergy.stored(stack),
            FlashlightConfig.energyCapacity()).withStyle(ChatFormatting.AQUA));
        event.getToolTip().add(Component.translatable(LampData.enabled(stack) ? "tooltip.fluxflashlight.on" : "tooltip.fluxflashlight.off")
            .withStyle(LampData.enabled(stack) ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
    }
}
