package com.createtelecom.telecom;

import com.createtelecom.blockentity.SignalTransceiverBlockEntity;
import com.createtelecom.network.NetworkSnapshot;
import com.createtelecom.network.BackhaulNetwork;
import com.createtelecom.network.ProviderNetwork;
import com.createtelecom.provider.ProviderData;
import com.createtelecom.provider.ProviderSavedData;
import com.createtelecom.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Server side radio coverage calculation.
 *
 * <p>The main tower's coverage is the primary radio cell. Secondary towers
 * and their optical/wireless backhaul will use the same range helper.</p>
 */
public final class SignalService {
    public record SignalInfo(boolean connected, boolean networkOnline, boolean coverage,
                             boolean slow, float strength, int effectiveGeneration, double range) {
        public static SignalInfo none(boolean networkOnline) {
            return new SignalInfo(false, networkOnline, false, false, 0.0F, 0, 0.0D);
        }
    }

    private SignalService() {
    }

    public static double rangeOf(ServerLevel level, BlockPos towerPos,
                                 SignalTransceiverBlockEntity tower) {
        float rpm = Math.abs(tower.getSpeed());
        if (rpm < 1.0e-4F || tower.isOverStressed()) {
            return 0.0D;
        }
        double rpmFactor = 0.25D + 0.75D * Math.min(1.0D, rpm / TelecomBalance.TOWER_FULL_RPM);
        double base = TelecomBalance.TOWER_BASE_RANGE
                + TelecomBalance.TOWER_RANGE_PER_LEVEL * tower.getUpgradeLevel();
        base *= 1.0D + TelecomBalance.ANTENNA_RANGE_BONUS * tower.getAntennaLevel();
        base *= 1.0D + TelecomBalance.AMPLIFIER_RANGE_BONUS * tower.getAmplifierLevel();

        NetworkGenerations.Spec spec = NetworkGenerations.get(tower.getGeneration());
        double height = heightFactor(level, towerPos);
        return base * spec.rangeMultiplier() * rpmFactor * height;
    }

    /**
     * Height is measured relative to the average surface around the tower:
     * a mountain top is rewarded, a pit is penalised.
     */
    public static double heightFactor(ServerLevel level, BlockPos towerPos) {
        int samples = 0;
        double sum = 0.0D;
        int step = TelecomBalance.HEIGHT_SAMPLE_STEP;
        for (int dx = -TelecomBalance.HEIGHT_SAMPLE_RADIUS;
             dx <= TelecomBalance.HEIGHT_SAMPLE_RADIUS && samples < 64; dx += step) {
            for (int dz = -TelecomBalance.HEIGHT_SAMPLE_RADIUS;
                 dz <= TelecomBalance.HEIGHT_SAMPLE_RADIUS && samples < 64; dz += step) {
                int x = towerPos.getX() + dx;
                int z = towerPos.getZ() + dz;
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                sum += surface;
                samples++;
            }
        }
        double average = samples == 0 ? towerPos.getY() : sum / samples;
        double factor = 1.0D + (towerPos.getY() - average) * TelecomBalance.HEIGHT_FACTOR_PER_BLOCK;
        return Mth.clamp(factor, TelecomBalance.MIN_HEIGHT_FACTOR, TelecomBalance.MAX_HEIGHT_FACTOR);
    }

    /**
     * Returns the main tower's signal for a player with the given phone data.
     * Network health, SIM generation and coverage are all checked.
     */
    public static SignalInfo signalFor(ServerLevel level, Player player, PhoneData phoneData) {
        SimData sim = phoneData.sim().get(ModDataComponents.SIM_DATA.get());
        if (sim == null) {
            return SignalInfo.none(false);
        }
        ProviderSavedData savedData = ProviderSavedData.get(level);
        ProviderData provider = savedData.getProvider(sim.providerId());
        if (provider == null) {
            return SignalInfo.none(false);
        }
        NetworkSnapshot snapshot = ProviderNetwork.inspect(level, provider);
        if (!snapshot.isOnline()) {
            return SignalInfo.none(false);
        }
        return coverage(level, player, phoneData, provider, snapshot.isOverloaded());
    }

    /**
     * Coverage calculation without a network health check. Used by the load
     * computation while the topology snapshot is already being built (avoids
     * recursive calls to ProviderNetwork.inspect).
     */
    public static SignalInfo coverageOnly(ServerLevel level, Player player, PhoneData phoneData,
                                          ProviderData provider, boolean slow) {
        return coverage(level, player, phoneData, provider, slow);
    }

    private static SignalInfo coverage(ServerLevel level, Player player, PhoneData phoneData,
                                       ProviderData provider, boolean slow) {
        if (!player.level().dimension().equals(level.dimension())) {
            // Radio coverage is dimension-local: a player in another dimension
            // must not be counted as covered just because coordinates match.
            return SignalInfo.none(true);
        }
        GlobalPos ref = provider.getMainTransceiver();
        if (ref == null) {
            return SignalInfo.none(true);
        }
        if (!ref.dimension().equals(level.dimension())) {
            return SignalInfo.none(true);
        }
        if (!(level.getBlockEntity(ref.pos()) instanceof SignalTransceiverBlockEntity)) {
            return SignalInfo.none(true);
        }

        BackhaulNetwork.Discovery backhaul = BackhaulNetwork.discover(level, provider);
        float bestStrength = 0.0F;
        int bestGeneration = 0;
        double bestRange = 0.0D;
        boolean covered = false;

        for (BlockPos towerPos : backhaul.towerPositions()) {
            if (!(level.getBlockEntity(towerPos) instanceof SignalTransceiverBlockEntity tower)) {
                continue;
            }
            int generation = Math.min(phoneData.maxGeneration(), tower.getGeneration());
            if (generation < NetworkGenerations.MIN) {
                continue;
            }
            double range = rangeOf(level, towerPos, tower);
            if (range <= 0.0D) {
                continue;
            }
            double distanceSqr = player.distanceToSqr(towerPos.getX() + 0.5D,
                    towerPos.getY() + 0.5D, towerPos.getZ() + 0.5D);
            if (distanceSqr > range * range) {
                continue;
            }
            double normalized = Math.sqrt(distanceSqr) / range;
            float strength = (float) Mth.clamp(1.0D - normalized, 0.0D, 1.0D);
            if (!covered || strength > bestStrength) {
                covered = true;
                bestStrength = strength;
                bestGeneration = generation;
                bestRange = range;
            }
        }
        if (!covered) {
            return new SignalInfo(false, true, false, slow, 0.0F, 0, 0.0D);
        }
        return new SignalInfo(true, true, true, slow, bestStrength, bestGeneration, bestRange);
    }

    public static boolean hasUsableConnection(ServerLevel level, Player player) {
        for (var stack : player.getInventory().items) {
            if (stack.getItem() instanceof com.createtelecom.item.PhoneItem) {
                PhoneData data = PhoneInventory.phoneData(stack);
                SimData sim = PhoneInventory.simData(stack);
                if (sim != null && sim.hasActiveTariff(level.getGameTime())
                        && signalFor(level, player, data).connected()) {
                    return true;
                }
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof com.createtelecom.item.PhoneItem) {
            PhoneData data = PhoneInventory.phoneData(offhand);
            SimData sim = PhoneInventory.simData(offhand);
            return sim != null && sim.hasActiveTariff(level.getGameTime())
                    && signalFor(level, player, data).connected();
        }
        return false;
    }
}
