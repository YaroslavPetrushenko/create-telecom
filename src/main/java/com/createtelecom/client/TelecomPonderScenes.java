package com.createtelecom.client;

import com.createtelecom.block.NodeStatus;
import com.createtelecom.block.ProviderServerBlock;
import com.createtelecom.block.ProviderTerminalBlock;
import com.createtelecom.block.SignalTransceiverBlock;
import com.createtelecom.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Ponder storyboards for the three core Create: Telecom blocks. */
public final class TelecomPonderScenes {
    private TelecomPonderScenes() {
    }

    public static void terminal(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("telecom_terminal", "Provider Terminal");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.scaleSceneView(0.9F);
        scene.setSceneOffsetY(-1.0F);

        BlockPos serverPos = util.grid().at(2, 2, 1);
        BlockPos terminalPos = util.grid().at(2, 2, 2);
        BlockPos shaftPos = util.grid().at(2, 1, 2);
        scene.world().setBlock(shaftPos, AllBlocks.SHAFT.getDefaultState(), true);
        scene.world().setBlock(serverPos,
                ModBlocks.PROVIDER_SERVER.get().defaultBlockState()
                        .setValue(ProviderServerBlock.STANDALONE, true)
                        .setValue(ProviderServerBlock.STATUS, NodeStatus.ACTIVE), true);
        scene.world().setBlock(terminalPos,
                ModBlocks.PROVIDER_TERMINAL.get().defaultBlockState()
                        .setValue(ProviderTerminalBlock.FACING, Direction.SOUTH)
                        .setValue(ProviderTerminalBlock.STATUS, NodeStatus.ACTIVE), true);
        scene.idle(20);

        scene.overlay().showText(80)
                .text("The Provider Terminal creates your telecom company. Right-click it to manage tariffs, staff, SIM sales and statistics.")
                .pointAt(util.vector().centerOf(terminalPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(90);

        scene.overlay().showText(90)
                .text("Rotation enters the terminal from below, through its bottom shaft.")
                .pointAt(util.vector().centerOf(shaftPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90)
                .text("Place a Provider Server against the terminal's side. The terminal passes rotation to it as one smooth kinetic link.")
                .pointAt(util.vector().centerOf(serverPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        scene.overlay().showOutline(PonderPalette.GREEN, "terminal",
                util.select().position(terminalPos), 70);
        scene.overlay().showText(120)
                .text("If the terminal is not spinning, it does not work. The LED on the front shows idle, active, warning or fault states.")
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(130);
        scene.markAsFinished();
    }

    public static void server(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("telecom_server", "Provider Server");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.scaleSceneView(0.8F);
        scene.setSceneOffsetY(-1.5F);

        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = 1; y <= 2; y++) {
                    scene.world().setBlock(util.grid().at(x, y, z),
                            ModBlocks.PROVIDER_SERVER.get().defaultBlockState()
                                    .setValue(ProviderServerBlock.STANDALONE, true)
                                    .setValue(ProviderServerBlock.STATUS, NodeStatus.ACTIVE), true);
                }
            }
        }
        BlockPos center = util.grid().at(2, 2, 2);
        scene.idle(20);

        scene.overlay().showText(90)
                .text("Provider Servers form one multiblock in a 3×3 footprint — exactly like a Create fluid tank.")
                .pointAt(util.vector().centerOf(center))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        scene.overlay().showOutline(PonderPalette.OUTPUT, "area",
                util.select().fromTo(1, 1, 1, 3, 2, 3), 80);
        scene.overlay().showText(100)
                .text("Complete 3×3 layers grow the same server up to 32 blocks tall. Partial layers stay separate.")
                .attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(100)
                .text("Rotation comes only from the terminal touching it. More blocks and higher RPM mean more capacity.")
                .pointAt(util.vector().topOf(center))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(110)
                .text("When overloaded, the server turns amber; after a fault it turns red. Right-click it with an empty hand to restart.")
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }

    public static void transceiver(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("telecom_transceiver", "Signal Transceiver");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.scaleSceneView(0.9F);
        scene.setSceneOffsetY(-1.0F);

        BlockPos shaftPos = util.grid().at(2, 1, 2);
        BlockPos towerPos = util.grid().at(2, 2, 2);
        scene.world().setBlock(shaftPos, AllBlocks.SHAFT.getDefaultState(), true);
        scene.world().setBlock(towerPos,
                ModBlocks.SIGNAL_TRANSCEIVER.get().defaultBlockState()
                        .setValue(SignalTransceiverBlock.STATUS, NodeStatus.ACTIVE), true);
        scene.idle(20);

        scene.overlay().showText(90)
                .text("The Signal Transceiver is the tower head. It stands directly on a Create shaft or on any support you build — no separate mast block is needed.")
                .pointAt(util.vector().centerOf(towerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(90)
                .text("Right-click it with an antenna, amplifier or 2G–6G network module to upgrade its coverage and generation.")
                .pointAt(util.vector().topOf(towerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(100)
                .text("Coverage depends on RPM, height above the terrain, antenna, amplifier and generation. Its status light shows whether it is transmitting.")
                .pointAt(util.vector().centerOf(shaftPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(100)
                .text("Connect the main transceiver to a provider server with cables and switches. Other towers join through fibre or wireless backhaul.")
                .attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }
}
