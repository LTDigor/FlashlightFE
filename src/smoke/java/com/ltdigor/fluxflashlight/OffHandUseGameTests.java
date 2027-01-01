package com.ltdigor.fluxflashlight;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The off-hand lamp relies on vanilla hand order. These run that order with real items and blocks
 * and report whether the off hand gets its turn.
 */
@GameTestHolder("fluxflashlight")
@PrefixGameTestTemplate(false)
public class OffHandUseGameTests {
    private static final BlockPos TARGET = new BlockPos(8, 1, 5);

    @GameTest(template = "empty")
    public static void aPickaxeLeavesTheClickToTheOffHand(GameTestHelper helper) {
        var player = player(helper, "pickaxe", new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(offHandTurn(helper, player, false), "Clicking the air with a pickaxe");
        helper.setBlock(TARGET, Blocks.STONE);
        helper.assertTrue(offHandTurn(helper, player, true), "Clicking stone with a pickaxe");
        helper.assertTrue(LampControl.target(player, LampControl.Action.OFF_HAND_USE) == LampControl.Mount.OFF_HAND,
            "The server must accept the off-hand toggle");
        helper.assertTrue(LampControl.press(player, LampControl.Action.OFF_HAND_USE) == 1
            && LampData.enabled(player.getOffhandItem()), "One accepted press switches the off-hand lamp");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void rightHandActionsKeepTheClick(GameTestHelper helper) {
        var player = player(helper, "actions", new ItemStack(Items.IRON_PICKAXE));
        helper.setBlock(TARGET, Blocks.CHEST);
        helper.assertFalse(offHandTurn(helper, player, true), "Opening a chest");

        helper.setBlock(TARGET, Blocks.OAK_LOG);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        helper.assertFalse(offHandTurn(helper, player, true), "Stripping a log");
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, TARGET);

        helper.setBlock(TARGET, Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 4));
        helper.assertFalse(offHandTurn(helper, player, true), "Placing a block");
        helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET.above());

        player.getFoodData().setFoodLevel(6);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        helper.assertFalse(offHandTurn(helper, player, false), "Eating");
        player.stopUsingItem();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        helper.assertFalse(offHandTurn(helper, player, false), "Raising a shield");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void anEmptyRightHandUsesTheWorldBeforeTheLamp(GameTestHelper helper) {
        var player = player(helper, "empty-hand", ItemStack.EMPTY);
        helper.assertTrue(offHandTurn(helper, player, false), "Empty hand in the air");
        helper.setBlock(TARGET, Blocks.STONE);
        helper.assertTrue(offHandTurn(helper, player, true), "Empty hand on stone");
        for (var block : new net.minecraft.world.level.block.Block[]{
                Blocks.CHEST, Blocks.OAK_DOOR, Blocks.LEVER, Blocks.CRAFTING_TABLE}) {
            helper.setBlock(TARGET, block);
            helper.assertFalse(offHandTurn(helper, player, true), "Using " + block);
        }
        var villager = helper.spawn(net.minecraft.world.entity.EntityType.VILLAGER, TARGET);
        helper.assertTrue(player.interactOn(villager, InteractionHand.MAIN_HAND).consumesAction(), "Talking to a villager");
        var cow = helper.spawn(net.minecraft.world.entity.EntityType.COW, TARGET);
        helper.assertFalse(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(), "A cow ignores an empty hand");
        villager.discard();
        cow.discard();
        helper.assertTrue(LampControl.press(player, LampControl.Action.OFF_HAND_USE) == 1
            && LampData.enabled(player.getOffhandItem()), "The server switches the off-hand lamp for an empty right hand");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void otherHandLayoutsDoNotUseTheOffHandAction(GameTestHelper helper) {
        var player = player(helper, "layouts", new ItemStack(FluxFlashlight.FLASHLIGHT.get()));
        helper.assertTrue(LampControl.target(player, LampControl.Action.OFF_HAND_USE) == null,
            "A main-hand lamp keeps its own toggle");
        helper.assertTrue(LampControl.target(player, LampControl.Action.HAND_USE) == LampControl.Mount.MAIN_HAND,
            "With two lamps the right one answers");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.assertTrue(LampControl.target(player, LampControl.Action.OFF_HAND_USE) == null, "No off-hand lamp");
        done(helper, player);
    }

    @GameTest(template = "empty")
    public static void aRightHandLampWaitsForTheWorld(GameTestHelper helper) {
        var player = player(helper, "main-lamp", charged());
        for (var other : new ItemStack[]{ItemStack.EMPTY, new ItemStack(Items.SHIELD),
                new ItemStack(Items.TORCH), new ItemStack(FluxFlashlight.FLASHLIGHT.get())}) {
            player.setItemInHand(InteractionHand.OFF_HAND, other);
            helper.setBlock(TARGET, Blocks.AIR);
            helper.assertTrue(lampTurn(helper, player, false), "In the air, left hand " + other);
            helper.setBlock(TARGET, Blocks.STONE);
            helper.assertTrue(lampTurn(helper, player, true), "On stone, left hand " + other);
            for (var block : new net.minecraft.world.level.block.Block[]{
                    Blocks.BARREL, Blocks.CHEST, Blocks.OAK_DOOR, Blocks.LEVER, Blocks.CRAFTING_TABLE}) {
                helper.setBlock(TARGET, block);
                helper.assertFalse(lampTurn(helper, player, true), "Using " + block + ", left hand " + other);
            }
        }
        var villager = helper.spawn(net.minecraft.world.entity.EntityType.VILLAGER, TARGET);
        helper.assertTrue(player.interactOn(villager, InteractionHand.MAIN_HAND).consumesAction(), "Talking to a villager");
        villager.discard();

        // Crouching with an item in hand skips the block, as for any held item.
        helper.setBlock(TARGET, Blocks.CHEST);
        player.setShiftKeyDown(true);
        helper.assertTrue(lampTurn(helper, player, true), "Crouching at a chest");
        player.setShiftKeyDown(false);

        helper.assertTrue(LampControl.press(player, LampControl.Action.HAND_USE) == 1
            && LampData.enabled(player.getMainHandItem()) && !LampData.enabled(player.getOffhandItem()),
            "One accepted press switches the right-hand lamp only");
        done(helper, player);
    }

    /** True when the game goes past the block to the lamp's own use. */
    private static boolean lampTurn(GameTestHelper helper, FakePlayer player, boolean atBlock) {
        var level = helper.getLevel();
        var stack = player.getMainHandItem();
        if (atBlock) {
            var pos = helper.absolutePos(TARGET);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
            var result = player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            if (result.consumesAction() || result == InteractionResult.FAIL) return false;
        }
        return !player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND).consumesAction();
    }

    /** Minecraft#startUseItem for the main hand: true when it goes on to the off hand. */
    private static boolean offHandTurn(GameTestHelper helper, FakePlayer player, boolean atBlock) {
        var level = helper.getLevel();
        var stack = player.getMainHandItem();
        if (atBlock) {
            var pos = helper.absolutePos(TARGET);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
            var result = player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit);
            if (result.consumesAction() || result == InteractionResult.FAIL) return false;
        }
        return stack.isEmpty()
            || !player.gameMode.useItem(player, level, stack, InteractionHand.MAIN_HAND).consumesAction();
    }

    private static FakePlayer player(GameTestHelper helper, String name, ItemStack main) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.setPos(helper.absolutePos(new BlockPos(8, 1, 3)).getCenter());
        player.setGameMode(GameType.SURVIVAL);
        var lamp = charged();
        player.setItemInHand(InteractionHand.MAIN_HAND, main);
        player.setItemInHand(InteractionHand.OFF_HAND, lamp);
        return player;
    }

    private static ItemStack charged() {
        var lamp = new ItemStack(FluxFlashlight.FLASHLIGHT.get());
        lamp.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM).receiveEnergy(1000, false);
        return lamp;
    }

    private static void done(GameTestHelper helper, FakePlayer player) {
        player.discard();
        helper.succeed();
    }
}
