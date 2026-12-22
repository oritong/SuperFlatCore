package com.oritong.superflatcore.mixin.diamondcore.pipez;

import com.oritong.superflatcore.compat.diamondcore.pipez.PipezGtEnergyBridge;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import net.minecraft.core.Direction;
import net.minecraftforge.energy.IEnergyStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.List;

@Mixin(targets = "de.maxhenkel.pipez.blocks.tileentity.types.EnergyPipeType", remap = false)
public abstract class EnergyPipeTypeMixin {
    /**
     * @author SuperFlatCore
     * @reason Distribute Pipez FE equally across FE and wrapped GregTech energy targets.
     */
    @Overwrite(remap = false)
    protected void insertEqually(PipeLogicTileEntity tile, Direction dir,
                                 List<PipeTileEntity.Connection> connections, IEnergyStorage source) {
        PipezGtEnergyBridge.insertEqually((PipeType<?>) (Object) this, tile, dir, connections, source);
    }

    /**
     * @author SuperFlatCore
     * @reason Probe real transfer capacity across FE and wrapped GregTech energy targets.
     */
    @Overwrite(remap = false)
    protected int receiveEqually(PipeLogicTileEntity tile, Direction dir,
                                 List<PipeTileEntity.Connection> connections, int amount, boolean simulate) {
        return PipezGtEnergyBridge.receiveEqually((PipeType<?>) (Object) this, tile, dir, connections, amount, simulate);
    }
}
