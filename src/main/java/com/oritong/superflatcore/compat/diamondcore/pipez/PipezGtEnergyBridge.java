package com.oritong.superflatcore.compat.diamondcore.pipez;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.compat.FeCompat;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.corelib.energy.EnergyUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;

/** Balanced FE/GT energy distribution logic extracted from EnergyPipeTypeMixin. */
public final class PipezGtEnergyBridge {
    private PipezGtEnergyBridge() {}

    public static void insertEqually(PipeType<?> pipeType, PipeLogicTileEntity tile, Direction dir,
                                     List<PipeTileEntity.Connection> connections, IEnergyStorage source) {
        if (connections.isEmpty()) {
            return;
        }
        int rate = pipeType.getRate(tile, dir);
        if (rate <= 0) {
            return;
        }
        int remaining = rate;
        int roundRobinIndex = tile.getRoundRobinIndex(dir, pipeType) % connections.size();
        List<EnergyTarget> targets = collectTargets(tile, connections, roundRobinIndex, rate);

        for (EnergyTarget target : targets) {
            if (remaining <= 0) {
                break;
            }
            int fairShare = Math.min(Math.max(rate / targets.size(), 1), remaining);
            int pushed = 0;

            if (target.forgeEnergy() != null) {
                int extractable = source.extractEnergy(fairShare, true);
                if (extractable > 0) {
                    pushed = EnergyUtils.pushEnergy(source, target.forgeEnergy(), extractable);
                }
            }
            if (pushed <= 0 && target.gtEnergy() != null) {
                int gtBudget = Math.min(Math.max(fairShare, getMinimumGtPacketFe(target.gtEnergy())), remaining);
                pushed = pushForgeEnergyToGt(source, target.gtEnergy(),
                        target.connection().getDirection(), gtBudget, target.forgeEnergy());
            }
            if (pushed > 0) {
                remaining -= pushed;
            }
            roundRobinIndex = (target.index() + 1) % connections.size();
        }
        tile.setRoundRobinIndex(dir, pipeType, roundRobinIndex);
    }

    public static int receiveEqually(PipeType<?> pipeType, PipeLogicTileEntity tile, Direction dir,
                                     List<PipeTileEntity.Connection> connections, int amount, boolean simulate) {
        if (connections.isEmpty() || amount <= 0 || tile.pushRecursion()) {
            return 0;
        }
        int received = 0;
        int remaining = amount;
        int roundRobinIndex = tile.getRoundRobinIndex(dir, pipeType) % connections.size();
        List<EnergyTarget> targets = collectTargets(tile, connections, roundRobinIndex, amount);

        for (EnergyTarget target : targets) {
            if (remaining <= 0) {
                break;
            }
            int fairShare = Math.min(Math.max(amount / targets.size(), 1), remaining);
            int inserted = 0;

            if (target.forgeEnergy() != null) {
                inserted = target.forgeEnergy().receiveEnergy(Math.min(fairShare, amount), simulate);
            }
            if (inserted <= 0 && target.gtEnergy() != null) {
                int gtBudget = Math.min(Math.max(fairShare, getMinimumGtPacketFe(target.gtEnergy())), remaining);
                inserted = receiveForgeEnergyIntoGt(target.gtEnergy(),
                        target.connection().getDirection(), gtBudget, simulate, target.forgeEnergy());
            }
            if (inserted > 0) {
                remaining -= inserted;
                received += inserted;
            }
            roundRobinIndex = (target.index() + 1) % connections.size();
        }
        if (!simulate) {
            tile.setRoundRobinIndex(dir, pipeType, roundRobinIndex);
        }
        tile.popRecursion();
        return received;
    }

    private static List<EnergyTarget> collectTargets(PipeLogicTileEntity tile,
                                                     List<PipeTileEntity.Connection> connections,
                                                     int startIndex, int budgetFe) {
        Level level = tile.getLevel();
        List<EnergyTarget> targets = new ArrayList<>(connections.size());
        for (int i = 0; i < connections.size(); i++) {
            int index = (startIndex + i) % connections.size();
            PipeTileEntity.Connection connection = connections.get(index);
            IEnergyStorage forgeEnergy = connection.getEnergyHandler(level).orElse(null);
            IEnergyContainer gtEnergy = GTCapabilityHelper.getEnergyContainer(
                    level, connection.getPos(), connection.getDirection());

            boolean forgeReceives = canReceiveForgeEnergy(forgeEnergy, budgetFe);
            boolean gtReceives = canReceiveGtEnergy(gtEnergy, connection.getDirection(), budgetFe);
            if (forgeReceives || gtReceives) {
                targets.add(new EnergyTarget(index, connection,
                        forgeReceives ? forgeEnergy : null,
                        gtReceives ? gtEnergy : null));
            }
        }
        return targets;
    }

    private static boolean canReceiveForgeEnergy(IEnergyStorage energyStorage, int budgetFe) {
        if (energyStorage == null || !energyStorage.canReceive() || budgetFe <= 0) {
            return false;
        }
        // GregFluxology's one-FE probe only reports connectivity even for full GT machines.
        return energyStorage.receiveEnergy(budgetFe, true) > 0;
    }

    private static boolean canReceiveGtEnergy(IEnergyContainer energyContainer, Direction side, int budgetFe) {
        if (energyContainer == null || !energyContainer.inputsEnergy(side)) {
            return false;
        }
        long inputVoltage = energyContainer.getInputVoltage();
        return inputVoltage > 0 && energyContainer.getInputAmperage() > 0
                && getGtSpace(energyContainer) >= inputVoltage
                && FeCompat.toEu(budgetFe, getFeToEuRatio()) >= inputVoltage;
    }

    private static int pushForgeEnergyToGt(IEnergyStorage source, IEnergyContainer target,
                                           Direction side, int maxFe, IEnergyStorage forgeEnergy) {
        int extractable = source.extractEnergy(maxFe, true);
        int transferable = getGtTransferFe(target, side, extractable, forgeEnergy);
        if (transferable <= 0) {
            return 0;
        }
        int extracted = source.extractEnergy(transferable, false);
        return receiveForgeEnergyIntoGt(target, side, extracted, false, forgeEnergy);
    }

    private static int receiveForgeEnergyIntoGt(IEnergyContainer target, Direction side, int maxFe,
                                                boolean simulate, IEnergyStorage forgeEnergy) {
        int acceptedFe = getGtTransferFe(target, side, maxFe, forgeEnergy);
        if (acceptedFe <= 0 || simulate) {
            return Math.max(0, acceptedFe);
        }
        int ratio = getFeToEuRatio();
        long voltage = target.getInputVoltage();
        long amperage = FeCompat.toEu(acceptedFe, ratio) / voltage;
        long acceptedAmperage = target.acceptEnergyFromNetwork(side, voltage, amperage);
        return FeCompat.toFeBounded(voltage * acceptedAmperage, ratio, acceptedFe);
    }

    private static int getGtTransferFe(IEnergyContainer target, Direction side, int maxFe,
                                       IEnergyStorage forgeEnergy) {
        if (maxFe <= 0 || target == null || !target.inputsEnergy(side)) {
            return 0;
        }
        int ratio = getFeToEuRatio();
        int alignedFe = maxFe - maxFe % ratio;
        if (alignedFe <= 0) {
            return 0;
        }
        long voltage = target.getInputVoltage();
        long maxAmperage = target.getInputAmperage();
        if (voltage <= 0 || maxAmperage <= 0) {
            return 0;
        }
        long availableEu = FeCompat.toEu(alignedFe, ratio);
        long amperage = Math.min(maxAmperage,
                Math.min(availableEu / voltage, getGtSpace(target) / voltage));
        if (amperage <= 0) {
            return 0;
        }
        int transferable = FeCompat.toFeBounded(voltage * amperage, ratio, alignedFe);
        if (forgeEnergy != null) {
            transferable = Math.min(transferable, forgeEnergy.receiveEnergy(transferable, true));
        }
        return transferable;
    }

    private static long getGtSpace(IEnergyContainer target) {
        // Curvy Pipes returns Long.MAX_VALUE from getEnergyCanBeInserted even around finite GT buffers.
        long capacity = target.getEnergyCapacity();
        return capacity > 0
                ? Math.min(target.getEnergyCanBeInserted(), Math.max(0, capacity - target.getEnergyStored()))
                : target.getEnergyCanBeInserted();
    }

    private static int getMinimumGtPacketFe(IEnergyContainer energyContainer) {
        return FeCompat.toFeBounded(energyContainer.getInputVoltage(), getFeToEuRatio(), Integer.MAX_VALUE);
    }

    private static int getFeToEuRatio() {
        return Math.max(1, FeCompat.ratio(true));
    }

    private record EnergyTarget(int index, PipeTileEntity.Connection connection,
                                IEnergyStorage forgeEnergy, IEnergyContainer gtEnergy) {}
}
