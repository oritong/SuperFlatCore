package com.oritong.superflatcore.integration.jade;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.MachineSoulActivityAccess;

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
 * Displays tracked Machine Soul Activity in Jade tooltips only for machines that opt into the mechanic.
 */
@WailaPlugin(SuperFlatCore.MODID)
public class MachineSoulActivityJadePlugin implements IWailaPlugin {
    private static final ResourceLocation MACHINE_SOUL_ACTIVITY_UID =
            SuperFlatCore.id("machine_soul_activity");
    private static final String TAG_TICKS = "SuperFlatCoreMachineSoulActivityTicks";
    private static final String TAG_MAX_TICKS = "SuperFlatCoreMachineSoulActivityMaxTicks";

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(DataProvider.INSTANCE, MetaMachineBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.addConfig(MACHINE_SOUL_ACTIVITY_UID, true);
        registration.markAsClientFeature(MACHINE_SOUL_ACTIVITY_UID);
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
            if (!MachineSoulActivityAccess.shouldDisplayNow(machine)) {
                return;
            }
            data.putLong(TAG_TICKS, MachineSoulActivityAccess.getActivityTicks(machine));
            data.putLong(TAG_MAX_TICKS, MachineSoulActivityAccess.getMaxTicks(machine));
        }

        @Override
        public ResourceLocation getUid() {
            return MACHINE_SOUL_ACTIVITY_UID;
        }
    }

    private static final class TooltipProvider implements IBlockComponentProvider {
        private static final TooltipProvider INSTANCE = new TooltipProvider();

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!config.get(MACHINE_SOUL_ACTIVITY_UID)) {
                return;
            }
            CompoundTag data = accessor.getServerData();
            if (!data.contains(TAG_TICKS)) {
                return;
            }
            tooltip.add(MachineSoulActivityAccess.createDisplayComponent(
                    data.getLong(TAG_TICKS), data.getLong(TAG_MAX_TICKS)));
        }

        @Override
        public ResourceLocation getUid() {
            return MACHINE_SOUL_ACTIVITY_UID;
        }
    }
}
