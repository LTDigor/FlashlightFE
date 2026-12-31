package com.ltdigor.fluxflashlight;

import com.ltdigor.fluxflashlight.lighting.RestorableEnvironment;
import com.ltdigor.fluxflashlight.lighting.ServerBeamCalculator;
import com.ltdigor.fluxflashlight.lighting.TransientLightBlock;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A lit cell must not change what the world can do with it. */
@GameTestHolder("fluxflashlight")
@PrefixGameTestTemplate(false)
public class ReviewGameTests {
    private static BlockState carrier() {
        return TransientLightBlock.carrier(12, new RestorableEnvironment.Air());
    }

    @GameTest(template = "empty")
    public static void fireCanBeLitInsideTheBeam(GameTestHelper helper) {
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(floor, Blocks.STONE.defaultBlockState(), 2);
        helper.getLevel().setBlock(floor.above(), carrier(), 2);
        helper.assertTrue(BaseFireBlock.canBePlacedAt(helper.getLevel(), floor.above(), Direction.NORTH),
            "Flint and steel must work on a lit block");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fireSpreadsIntoLitCells(GameTestHelper helper) throws Exception {
        BlockPos fuel = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(fuel, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        helper.getLevel().setBlock(fuel.above(), carrier(), 2);
        Method odds = FireBlock.class.getDeclaredMethod("getIgniteOdds", LevelReader.class, BlockPos.class);
        odds.setAccessible(true);
        helper.assertTrue((int) odds.invoke(Blocks.FIRE, helper.getLevel(), fuel.above()) > 0,
            "A lit cell beside fuel must still accept spreading fire");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void netherPortalFrameIgnitesWhileLit(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(0, 1, 1));
        for (int x = 0; x < 4; x++) {
            for (int y = 0; y < 5; y++) {
                boolean frame = x == 0 || x == 3 || y == 0 || y == 4;
                helper.getLevel().setBlock(base.offset(x, y, 0),
                    frame ? Blocks.OBSIDIAN.defaultBlockState() : carrier(), 2);
            }
        }
        helper.assertTrue(PortalShape.findEmptyPortalShape(helper.getLevel(), base.offset(1, 1, 0), Direction.Axis.X)
            .isPresent(), "A lit portal frame must still be recognised as empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void treesGrowThroughLitCells(GameTestHelper helper) {
        helper.assertTrue(carrier().is(BlockTags.REPLACEABLE_BY_TREES), "Saplings must grow inside the beam");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foreignAirLikeBlocksNeverHostLight(GameTestHelper helper) {
        // Void air stands in for another mod's invisible block built with air(): restore would delete it.
        helper.assertTrue(!ServerBeamCalculator.canHostTransientLight(Blocks.VOID_AIR.defaultBlockState()),
            "Only plain and cave air may be replaced");
        helper.assertTrue(ServerBeamCalculator.canHostTransientLight(Blocks.AIR.defaultBlockState())
            && ServerBeamCalculator.canHostTransientLight(Blocks.CAVE_AIR.defaultBlockState()), "Air still hosts light");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curiosSyncMixinIsApplied(GameTestHelper helper) throws Exception {
        Class<?> handler = Class.forName("top.theillusivec4.curios.common.event.CuriosEventHandler");
        for (String hook : new String[] {"captureCurioSlot", "syncEnergyWithoutCuriosStateChurn"}) {
            helper.assertTrue(Arrays.stream(handler.getDeclaredMethods())
                .anyMatch(method -> method.getName().contains("fluxflashlight$" + hook)), "Curios hook was skipped: " + hook);
        }
        helper.succeed();
    }
}
