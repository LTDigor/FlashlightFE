package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.FlashlightConfig;
import com.ltdigor.fluxflashlight.FlashlightNetwork;
import com.ltdigor.fluxflashlight.FluxFlashlight;
import com.ltdigor.fluxflashlight.LampData;
import com.mojang.logging.LogUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * One client run for the smooth beam: circle, tunnel, mobs/water/machines, right click, FPS and the
 * shader-pack path. scripts/test_smooth_beam.py supplies the mods and judges the screenshots.
 */
@EventBusSubscriber(modid = "fluxflashlight", value = Dist.CLIENT)
public final class SmoothBeamSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("fluxflashlight.smoothSmoke");
    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static boolean opened, finished;
    private static Step current;
    private static int age;
    private static long started;
    private static CompletableFuture<?> pending;
    private static Path output;
    private static int presses;
    private static String capture;
    private static long frames, fpsStart;
    private static double eyeX = .5, eyeY = -44.5, eyeZ = 8;
    private static float yaw = 180, pitch;

    private interface Action { void run(Minecraft mc) throws Exception; }
    /** Runs once at tick 0, then waits; done runs on the last tick. */
    private record Step(String name, int ticks, Action start, Action done) {}

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!ENABLED || finished) return;
        var mc = Minecraft.getInstance();
        try {
            if (started == 0) started = System.nanoTime();
            if (System.nanoTime() - started > 900_000_000_000L) throw new AssertionError("Smooth beam smoke timeout");
            if (pending != null) {
                if (!pending.isDone()) return;
                pending.join();
                pending = null;
            }
            if (!opened) {
                if (mc.screen instanceof TitleScreen && mc.getOverlay() == null) open(mc);
                return;
            }
            if (mc.player == null || mc.level == null || mc.getOverlay() != null || capture != null) return;
            pose(mc);
            if (current == null) {
                current = STEPS.poll();
                if (current == null) { finish(mc, "CAPTURE_COMPLETE"); return; }
                age = 0;
                LogUtils.getLogger().info("SMOOTH_BEAM_STEP {}", current.name);
                if (current.start != null) current.start.run(mc);
                return;
            }
            if (++age < current.ticks) return;
            if (current.done != null) current.done.run(mc);
            current = null;
        } catch (Throwable failure) {
            LogUtils.getLogger().error("SMOOTH_BEAM_SMOKE_FAIL", failure);
            finish(mc, "FAIL: " + (current == null ? "" : current.name + ": ") + failure);
        }
    }

    @SubscribeEvent public static void frame(RenderFrameEvent.Post event) {
        if (!ENABLED || finished || !opened) return;
        var mc = Minecraft.getInstance();
        frames++;
        if (capture == null) return;
        Screenshot.grab(output.toFile(), capture + ".png", mc.getMainRenderTarget(), message -> {});
        capture = null;
    }

    private static void open(Minecraft mc) throws Exception {
        for (String mod : new String[]{"sodium", "iris", "veil", "lambdynlights"})
            if (!ModList.get().isLoaded(mod)) throw new AssertionError("Missing fixture mod: " + mod);
        opened = true;
        output = mc.gameDirectory.toPath().resolve("smooth");
        Files.createDirectories(output.resolve("screenshots"));
        mc.options.hideGui = true;
        mc.options.pauseOnLostFocus = false;
        mc.options.fov().set(70);
        mc.options.bobView().set(false);
        mc.options.enableVsync().set(false);
        mc.getTutorial().setStep(TutorialSteps.NONE);
        NeoForge.EVENT_BUS.addListener((FlashlightNetwork.PressEvent press) -> presses++);
        plan();
        mc.createWorldOpenFlows().createFreshLevel("Smooth-beam-" + System.currentTimeMillis(),
            new LevelSettings("Smooth beam test", GameType.CREATIVE, false, Difficulty.EASY, true,
                new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(4101L, false, false),
            access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)
                .value().createWorldDimensions(), mc.screen);
    }

    private static void plan() {
        server("room", 100, (level, player) -> {
            level.setDayTime(18000);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
            for (int x = -13; x <= 13; x++) for (int y = -59; y <= -29; y++) for (int z = -13; z <= 13; z++) {
                boolean shell = x <= -12 || x >= 12 || y <= -58 || y >= -30 || z <= -12 || z >= 12;
                set(level, x, y, z, shell ? Blocks.WHITE_CONCRETE : Blocks.AIR);
            }
            // A one by two tunnel for the walking case.
            for (int x = 29; x <= 31; x++) for (int y = -59; y <= -56; y++) for (int z = -14; z <= 14; z++) {
                boolean air = x == 30 && (y == -58 || y == -57) && Math.abs(z) < 13;
                set(level, x, y, z, air ? Blocks.AIR : y == -59 ? Blocks.WHITE_CONCRETE : Blocks.STONE);
            }
            player.teleportTo(.5, -46, 8);
        });

        for (double[] c : new double[][]{{35, 1}, {35, 2}, {35, 4}, {35, 8}, {15, 4}}) {
            String name = "circle-" + (int) c[0] + "-" + (int) c[1];
            look(.5, -44.5, -11 + c[1], 180, 0);
            config(c[0]);
            lamp("none");
            reference(true);
            wait(name + "-reference", 60);
            shot(name + "-reference");
            reference(false);
            wait(name + "-off", 60);
            shot(name + "-off");
            lamp("main");
            wait(name + "-on", 30);
            check(name, true);
            shot(name + "-on");
        }

        config(35);
        look(.5, -44.5, -7, 180, 0);
        subject("zombie", level -> {
            Entity zombie = EntityType.ZOMBIE.create(level);
            zombie.moveTo(.5, -45.5, -10.5, 0, 0);
            zombie.setNoGravity(true);
            zombie.setSilent(true);
            ((net.minecraft.world.entity.Mob) zombie).setNoAi(true);
            level.addFreshEntity(zombie);
        });
        subject("item", level -> {
            var item = new ItemEntity(level, .5, -44.75, -10.5, new ItemStack(Items.DIAMOND_BLOCK), 0, 0, 0);
            item.setNoGravity(true);
            item.setNeverPickUp();
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        });
        subject("water", level -> {
            // A water cell closed in by glass on every side, so it cannot flow away.
            for (int x = -1; x <= 1; x++) for (int y = -46; y <= -44; y++) for (int z = -11; z <= -9; z++)
                set(level, x, y, z, x == 0 && y == -45 && z == -10 ? Blocks.AIR : Blocks.GLASS);
            set(level, 0, -45, -10, Blocks.WATER);
        });
        subject("glass", level -> set(level, 0, -45, -10, Blocks.LIGHT_BLUE_STAINED_GLASS));
        subject("chest", level -> set(level, 0, -45, -11, Blocks.CHEST));
        // The toolbox is low, so aim a little down at it.
        look(.5, -44.75, -7, 180, 0);
        subject("toolbox", level -> {
            var id = ResourceLocation.fromNamespaceAndPath("immersiveengineering", "toolbox_block");
            // An unknown id gives air, and the lit wall behind it would pass for a lit machine.
            if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new AssertionError("No such block: " + id);
            set(level, 0, -45, -11, BuiltInRegistries.BLOCK.get(id));
        });

        for (String mode : new String[]{"smooth", "ldl"}) {
            walk(mode);
        }
        smooth(true);

        look(.5, -44.5, -7, 180, 0);
        lamp("main");
        for (String mode : new String[]{"smooth", "ldl"}) {
            run("fps-setup-" + mode, 100, mc -> smooth(mc, mode.equals("smooth")), mc -> { frames = 0; fpsStart = System.nanoTime(); });
            run("fps-" + mode, 200, null, mc -> line("fps.csv", mode + "," + frames * 1e9 / (System.nanoTime() - fpsStart)));
        }
        smooth(true);

        run("third-person", 40, mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK), mc -> {
            if (SmoothBeam.state().active()) throw new AssertionError("Smooth beam active in third person");
            if (cones().isEmpty()) throw new AssertionError("Third-person LambDynamicLights cone missing");
        });
        run("first-person", 20, mc -> mc.options.setCameraType(CameraType.FIRST_PERSON), null);

        click("air", "pickaxe", -44.5, -60, null, true);
        click("stone", "pickaxe", -44.5, 0, Blocks.STONE, true);
        click("chest", "pickaxe", -44.5, 0, Blocks.CHEST, false);
        click("two-lamps", "two", -44.5, 0, null, true);
        click("main-air", "main", -44.5, -60, null, true);
        click("main-chest", "main", -44.5, 0, Blocks.CHEST, true);
        click("main-door", "main", -44.5, 0, Blocks.OAK_DOOR, true);
        click("empty-air", "empty", -44.5, -60, null, true);
        click("empty-stone", "empty", -44.5, 0, Blocks.STONE, true);
        click("empty-chest", "empty", -44.5, 0, Blocks.CHEST, false);

        // Last, because it turns shaders on.
        shaderSteps();
    }

    private static void shaderSteps() {
        look(.5, -44.5, -7, 180, 0);
        lamp("main");
        run("shaders-on", 200, mc -> shaders(true), mc -> {
            if (SmoothBeam.state().active()) throw new AssertionError("Smooth beam active with a shader pack");
            if (!ShaderBeamBridge.state().active()) throw new AssertionError("Complementary spotlight inactive");
            capture = "shaders-on";
        });
        run("shaders-off", 200, mc -> shaders(false), mc -> {
            if (!SmoothBeam.state().active()) throw new AssertionError("Smooth beam did not come back");
            if (!cones().isEmpty()) throw new AssertionError("Double lighting after shaders off");
            capture = "shaders-off-again";
        });
    }

    private static void subject(String name, java.util.function.Consumer<ServerLevel> build) {
        lamp("none");
        server(name + "-build", 20, (level, player) -> build.accept(level));
        wait(name + "-off", 60);
        shot(name + "-off");
        lamp("main");
        wait(name + "-on", 30);
        check(name, true);
        shot(name + "-on");
        server(name + "-clear", 20, (level, player) -> {
            level.getEntities(player, player.getBoundingBox().inflate(30)).forEach(Entity::discard);
            for (int x = -1; x <= 1; x++) for (int y = -47; y <= -44; y++) for (int z = -11; z <= -9; z++)
                set(level, x, y, z, Blocks.AIR);
        });
    }

    private static void walk(String mode) {
        smooth(mode.equals("smooth"));
        lamp("main");
        look(30.5, -56.38, 10, 180, 30);
        wait("tunnel-" + mode + "-settle", 100);
        for (int i = 0; i < 30; i++) {
            double z = 10 - i * .17;
            String name = "tunnel-" + mode + "-" + (i < 10 ? "0" : "") + i;
            run(name, 4, mc -> eyeZ = z, mc -> capture = name);
        }
    }

    /** Holds the use button and counts how often the server switched a lamp. */
    private static void click(String name, String hands, double y, float down, Block target, boolean toggles) {
        look(.5, y, -7, 180, down);
        server(name + "-target", 20, (level, player) -> {
            var pos = new BlockPos(0, -45, -9);
            var state = (target == null ? Blocks.AIR : target).defaultBlockState();
            level.setBlock(pos, state, 2);
            // A door needs its upper half, or it drops at the first neighbor update.
            if (target == Blocks.OAK_DOOR) level.setBlock(pos.above(), state.setValue(
                net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
        });
        lamp(hands);
        run(name + "-press", 40, mc -> { presses = 0; button(mc, true); }, null);
        run(name + "-release", 20, mc -> button(mc, false), mc -> {
            line("clicks.csv", name + "," + presses);
            if (presses != (toggles ? 1 : 0)) throw new AssertionError(name + ": lamp switched " + presses + " times");
            // A right-hand lamp takes the click, so only the other hand layouts open the chest.
            if (name.endsWith("chest") && (mc.screen == null) != hands.equals("main"))
                throw new AssertionError(name + ": chest screen " + mc.screen);
            if (target == Blocks.OAK_DOOR && mc.level.getBlockState(new BlockPos(0, -45, -9))
                    .getValue(net.minecraft.world.level.block.DoorBlock.OPEN))
                throw new AssertionError(name + ": the door opened");
            if (mc.screen != null) mc.player.closeContainer();
        });
        server(name + "-clear", 20, (level, player) -> {
            set(level, 0, -44, -9, Blocks.AIR);
            set(level, 0, -45, -9, Blocks.AIR);
        });
    }

    private static void button(Minecraft mc, boolean down) throws Exception {
        var grabbed = mc.mouseHandler.getClass().getDeclaredField("mouseGrabbed");
        grabbed.setAccessible(true);
        grabbed.set(mc.mouseHandler, true);
        var press = mc.mouseHandler.getClass().getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        press.setAccessible(true);
        press.invoke(mc.mouseHandler, mc.getWindow().getWindow(), 1, down ? 1 : 0, 0);
    }

    private static void lamp(String layout) {
        server("lamp-" + layout, 10, (level, player) -> {
            var inventory = player.getInventory();
            inventory.clearContent();
            inventory.selected = 0;
            if (layout.equals("empty")) player.setItemInHand(InteractionHand.OFF_HAND, lampStack(false));
            if (layout.equals("main")) player.setItemInHand(InteractionHand.MAIN_HAND, lampStack(true));
            if (layout.equals("pickaxe") || layout.equals("two")) {
                player.setItemInHand(InteractionHand.MAIN_HAND,
                    layout.equals("two") ? lampStack(false) : new ItemStack(Items.IRON_PICKAXE));
                player.setItemInHand(InteractionHand.OFF_HAND, lampStack(false));
            }
            player.inventoryMenu.broadcastChanges();
        });
    }

    private static ItemStack lampStack(boolean on) {
        var lamp = new ItemStack(FluxFlashlight.FLASHLIGHT.get());
        lamp.getCapability(Capabilities.EnergyStorage.ITEM).receiveEnergy(10000, false);
        LampData.setEnabled(lamp, on);
        return lamp;
    }

    private static void reference(boolean lit) {
        server("reference-" + lit, 10, (level, player) -> {
            // Keep the measured wall whole: a single broken block skews the contour.
            var hole = new BlockPos(0, -45, -12);
            if (level.getBlockState(hole).isAir()) LogUtils.getLogger().warn("SMOOTH_BEAM_WALL_HOLE at {}", hole);
            set(level, 0, -45, -12, Blocks.WHITE_CONCRETE);
            for (int a = -11; a <= 11; a++) for (int b = -57; b <= -31; b++)
                set(level, a, b, -11, lit ? Blocks.LIGHT : Blocks.AIR);
        });
        run("rebuild", 40, null, mc -> mc.levelRenderer.allChanged());
    }

    private static void config(double angle) {
        run("config", 1, mc -> {
            FlashlightConfig.CONE_ANGLE_DEGREES.set(angle);
            FlashlightConfig.CONE_ANGLE_DEGREES.clearCache();
        }, null);
    }

    private static void look(double x, double y, double z, float turn, float down) {
        // The server has to move too, or it rubber-bands a long client-side jump back.
        run("look", 1, mc -> { eyeX = x; eyeY = y; eyeZ = z; yaw = turn; pitch = down; }, null);
        server("teleport", 20, (level, player) -> player.teleportTo(x, y - player.getEyeHeight(), z));
    }

    private static void pose(Minecraft mc) {
        var player = mc.player;
        player.getAbilities().flying = true;
        player.setPos(eyeX, eyeY - player.getEyeHeight(), eyeZ);
        player.xo = player.getX(); player.yo = player.getY(); player.zo = player.getZ();
        player.setDeltaMovement(0, 0, 0);
        player.setXRot(pitch); player.xRotO = pitch;
        player.setYRot(yaw); player.yRotO = yaw;
        player.yHeadRot = player.yHeadRotO = yaw;
    }

    private static void check(String name, boolean active) {
        run(name + "-check", 1, null, mc -> {
            if (SmoothBeam.state().active() != active) throw new AssertionError(name + ": smooth beam active=" + !active);
            if (active && !cones().isEmpty()) throw new AssertionError(name + ": double lighting");
        });
    }

    private static Map<?, ?> cones() throws Exception {
        var field = OptionalDynamicLights.class.getDeclaredField("CONES");
        field.setAccessible(true);
        return (Map<?, ?>) field.get(null);
    }

    private static void smooth(boolean on) { run("smooth-" + on, 20, mc -> smooth(mc, on), null); }

    private static void smooth(Minecraft mc, boolean on) throws Exception {
        var field = SmoothBeam.class.getDeclaredField("disabled");
        field.setAccessible(true);
        field.set(null, !on);
    }

    private static void shaders(boolean on) throws Exception {
        Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
        Object config = iris.getMethod("getIrisConfig").invoke(null);
        config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
        config.getClass().getMethod("save").invoke(config);
        iris.getMethod("reload").invoke(null);
    }

    private interface ServerAction { void run(ServerLevel level, ServerPlayer player); }

    private static void server(String name, int ticks, ServerAction action) {
        run(name, ticks, mc -> {
            var server = mc.getSingleplayerServer();
            pending = server.submit(() -> {
                var player = server.getPlayerList().getPlayer(mc.player.getUUID());
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                action.run(player.serverLevel(), player);
            });
        }, null);
    }

    private static void set(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(new BlockPos(x, y, z), block.defaultBlockState(), 3);
    }

    private static void run(String name, int ticks, Action start, Action done) {
        STEPS.add(new Step(name, ticks, start, done));
    }

    private static void wait(String name, int ticks) { run(name, ticks, null, null); }

    private static void shot(String name) { run("shot-" + name, 2, mc -> capture = name, null); }

    private static void line(String file, String text) throws Exception {
        Files.writeString(output.resolve(file), text + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static void finish(Minecraft mc, String result) {
        finished = true;
        try { if (output != null) Files.writeString(output.resolve("result.txt"), result); }
        catch (Exception exception) { LogUtils.getLogger().error("Cannot save smooth beam smoke result", exception); }
        mc.stop();
    }
}
