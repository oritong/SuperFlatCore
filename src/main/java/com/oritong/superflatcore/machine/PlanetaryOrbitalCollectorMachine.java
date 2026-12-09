package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Multiblock collector supporting glimmer collection and orbital gas collection when its structure
 * center sits within {@code -8 <= z <= 8}.
 */
public class PlanetaryOrbitalCollectorMachine extends WorkableElectricMultiblockMachine {
    public static final int EQUATOR_Z_COORD = PlanetaryOrbitalCollectorRules.EQUATOR_Z_COORD;
    public static final String NOT_AT_EQUATOR_KEY = PlanetaryOrbitalCollectorRules.NOT_AT_EQUATOR_KEY;

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            PlanetaryOrbitalCollectorMachine.class,
            WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    public PlanetaryOrbitalCollectorMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    public static BlockPos calculateStructureCenter(BlockPos controllerPos, @Nullable Direction frontFacing) {
        return PlanetaryOrbitalCollectorRules.calculateStructureCenter(controllerPos, frontFacing);
    }

    public static boolean isEquatorZ(int z) {
        return PlanetaryOrbitalCollectorRules.isEquatorZ(z);
    }

    public BlockPos getStructureCenterPos() {
        return calculateStructureCenter(getPos(), getFrontFacing());
    }

    public boolean isAtEquatorPosition() {
        return isEquatorZ(getStructureCenterPos().getZ());
    }

    public static MutableComponent createEquatorFailureComponent() {
        return Component.translatable(NOT_AT_EQUATOR_KEY).withStyle(ChatFormatting.RED);
    }

    @Override
    public GTRecipeType getRecipeType() {
        GTRecipeType[] types = getRecipeTypes();
        if (types.length == 0) {
            return super.getRecipeType();
        }
        return types[PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(getActiveRecipeType(), types.length)];
    }

    @Override
    public void setActiveRecipeType(int activeRecipeType) {
        int normalized = PlanetaryOrbitalCollectorRules.normalizeRecipeTypeIndex(
                activeRecipeType, getRecipeTypes().length);
        boolean changed = normalized != getActiveRecipeType();
        super.setActiveRecipeType(normalized);
        if (changed && !isRemote() && recipeLogic != null) {
            recipeLogic.markLastRecipeDirty();
            recipeLogic.updateTickSubscription();
        }
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        if (!isAtEquatorPosition()) {
            if (recipe != null) {
                RecipeLogic.putFailureReason(this, recipe, createEquatorFailureComponent());
            }
            return false;
        }
        return super.beforeWorking(recipe);
    }

    @Override
    public boolean onWorking() {
        if (!isAtEquatorPosition()) {
            return false;
        }
        return super.onWorking();
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed() && !isAtEquatorPosition()) {
            MutableComponent error = createEquatorFailureComponent();
            String errorText = error.getString();
            boolean alreadyShown = textList.stream()
                    .anyMatch(component -> component.getString().contains(errorText));
            if (!alreadyShown) {
                textList.add(error);
            }
        }
    }
}
