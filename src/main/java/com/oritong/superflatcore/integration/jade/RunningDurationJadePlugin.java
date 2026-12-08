package com.oritong.superflatcore.integration.jade;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.RunningDurationAccess;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Displays tracked running duration in Jade tooltips only for machines that opt into the mechanic.
 */
@WailaPlugin(SuperFlatCore.MODID)
public class RunningDurationJadePlugin implements IWailaPlugin {
    private static final ResourceLocation RUNNING_DURATION_UID = SuperFlatCore.id("running_duration");
    private static final String TAG_TICKS = "SuperFlatCoreRunningDurationTicks";
    private static final String TAG_MAX_TICKS = "SuperFlatCoreRunningDurationMaxTicks";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(DataProvider.INSTANCE, MetaMachineBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.addConfig(RUNNING_DURATION_UID, true);
        registration.markAsClientFeature(RUNNING_DURATION_UID);
        registration.registerBlockComponent(TooltipProvider.INSTANCE, Block.class);
    }

    private static final class DataProvider implements IServerDataProvider<BlockAccessor> {
        private static final DataProvider INSTANCE = new DataProvider();

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof MetaMachineBlockEntity mbe)) {
                return;
            }
            MetaMachine machine = mbe.getMetaMachine();
            if (!RunningDurationAccess.shouldDisplayNow(machine)) {
                return;
            }
            data.putLong(TAG_TICKS, RunningDurationAccess.getRunningDurationTicks(machine));
            data.putLong(TAG_MAX_TICKS, RunningDurationAccess.getMaxDurationTicks(machine));
        }

        @Override
        public ResourceLocation getUid() {
            return RUNNING_DURATION_UID;
        }
    }

    private static final class TooltipProvider implements IBlockComponentProvider {
        private static final TooltipProvider INSTANCE = new TooltipProvider();

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!config.get(RUNNING_DURATION_UID)) {
                return;
            }
            CompoundTag data = accessor.getServerData();
            if (!data.contains(TAG_TICKS)) {
                return;
            }
            tooltip.add(RunningDurationAccess.createDisplayComponent(
                    data.getLong(TAG_TICKS), data.getLong(TAG_MAX_TICKS)));
        }

        @Override
        public ResourceLocation getUid() {
            return RUNNING_DURATION_UID;
        }
    }
}
