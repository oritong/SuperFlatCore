package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

public class HeatExchangerMachine extends WorkableMultiblockMachine implements IFancyUIMachine, IDisplayUIMachine {
    private static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            HeatExchangerMachine.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);
    private static final String DISTILLED_WATER_AMOUNT = "superflatcore:heat_exchanger_distilled_water";

    public HeatExchangerMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof HeatExchangerMachine heatExchanger)) {
            return ModifierFunction.NULL;
        }

        List<Content> fluidInputs = recipe.inputs.get(FluidRecipeCapability.CAP);
        if (fluidInputs == null || fluidInputs.size() < 2) {
            return ModifierFunction.NULL;
        }

        FluidIngredient hotFluid = FluidRecipeCapability.CAP.of(fluidInputs.get(0).getContent());
        FluidIngredient coolant = FluidRecipeCapability.CAP.of(fluidInputs.get(1).getContent());
        if (hotFluid.isEmpty() || coolant.isEmpty() || coolant.getStacks().length == 0) {
            return ModifierFunction.NULL;
        }

        if (coolant.getStacks()[0].getFluid() == GTMaterials.Water.getFluid()) {
            int parallel = ParallelLogic.getParallelAmountWithoutEU(machine, recipe, Integer.MAX_VALUE);
            return parallel > 0
                    ? ignored -> recipe.copy(ContentModifier.multiplier(parallel), false)
                    : ModifierFunction.NULL;
        }

        FluidIngredient[] outputs = recipe.outputs.getOrDefault(FluidRecipeCapability.CAP, List.of()).stream()
                .map(content -> FluidRecipeCapability.CAP.of(content.getContent()))
                .toArray(FluidIngredient[]::new);
        GTRecipe coolingRecipe = new GTRecipeBuilder(
                SuperFlatCore.id("heat_exchanger_cooling"), GTRecipeTypes.DUMMY_RECIPES)
                .inputFluids(hotFluid)
                .outputFluids(outputs)
                .duration(200)
                .buildRawRecipe();
        int parallel = ParallelLogic.getParallelAmountWithoutEU(machine, coolingRecipe, Integer.MAX_VALUE);
        if (parallel <= 0) {
            return ModifierFunction.NULL;
        }

        long distilledWaterAmount = (long) parallel * coolant.getAmount();
        if (distilledWaterAmount <= 0 || distilledWaterAmount > Integer.MAX_VALUE) {
            return ModifierFunction.NULL;
        }

        if (!drainDistilledWater(heatExchanger, (int) distilledWaterAmount, true)) {
            return ModifierFunction.NULL;
        }

        GTRecipe modified = coolingRecipe.copy(ContentModifier.multiplier(parallel), false);
        CompoundTag data = modified.data == null ? new CompoundTag() : modified.data.copy();
        data.putInt(DISTILLED_WATER_AMOUNT, (int) distilledWaterAmount);
        modified.data = data;
        return ignored -> modified;
    }

    @Override
    public boolean beforeWorking(GTRecipe recipe) {
        if (!super.beforeWorking(recipe)) {
            return false;
        }
        if (recipe == null || recipe.data == null || !recipe.data.contains(DISTILLED_WATER_AMOUNT)) {
            return true;
        }
        return drainDistilledWater(this, recipe.data.getInt(DISTILLED_WATER_AMOUNT), false);
    }

    @SuppressWarnings("unchecked")
    private static boolean drainDistilledWater(HeatExchangerMachine machine, int amount, boolean simulate) {
        if (amount <= 0) {
            return true;
        }
        Fluid distilledWater = GTMaterials.DistilledWater.getFluid();
        int remaining = amount;
        for (IRecipeHandler<?> rawHandler : machine.getCapabilitiesFlat(IO.IN, FluidRecipeCapability.CAP)) {
            if (remaining <= 0) {
                break;
            }
            var handler = (IRecipeHandler<FluidIngredient>) rawHandler;
            List<FluidIngredient> ingredients = new ArrayList<>(1);
            ingredients.add(FluidIngredient.of(new FluidStack(distilledWater, remaining)));
            List<FluidIngredient> leftover = handler.handleRecipeInner(IO.IN, null, ingredients, simulate);
            if (leftover == null || leftover.isEmpty()) {
                remaining = 0;
            } else {
                int notDrained = 0;
                for (FluidIngredient rem : leftover) {
                    notDrained += Math.max(0, rem.getAmount());
                }
                remaining = Math.min(remaining, notDrained);
            }
        }
        return remaining == 0;
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable(getRecipeType().registryName.toLanguageKey())
                    .setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Component.translatable("gtceu.gui.machinemode.title")))));
            if (!isWorkingEnabled()) {
                textList.add(Component.translatable("gtceu.multiblock.work_paused"));
            } else if (isActive()) {
                textList.add(Component.translatable("gtceu.multiblock.running"));
                textList.add(Component.translatable("gtceu.multiblock.progress",
                        (int) (recipeLogic.getProgressPercent() * 100)));
            } else {
                textList.add(Component.translatable("gtceu.multiblock.idling"));
            }
            if (recipeLogic.isWaiting()) {
                textList.add(Component.translatable("gtceu.multiblock.waiting")
                        .setStyle(Style.EMPTY.withColor(ChatFormatting.RED)));
                Component waitingReason = recipeLogic.getWaitingReason();
                if (waitingReason != null) {
                    textList.add(waitingReason.copy().withStyle(ChatFormatting.RED));
                }
            }
        } else {
            Component tooltip = Component.translatable("gtceu.multiblock.invalid_structure.tooltip")
                    .withStyle(ChatFormatting.GRAY);
            textList.add(Component.translatable("gtceu.multiblock.invalid_structure")
                    .setStyle(Style.EMPTY.withColor(ChatFormatting.RED)
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip))));
        }
        getDefinition().getAdditionalDisplay().accept(this, textList);
    }

    @Override
    public Widget createUIWidget() {
        return MultiblockUIHelper.createDisplayWidget(this, this::addDisplayText, this::handleDisplayClick);
    }

    @Override
    public ModularUI createUI(Player player) {
        return MultiblockUIHelper.createFancyUI(this, player);
    }

    @Override
    public List<IFancyUIProvider> getSubTabs() {
        return MultiblockUIHelper.getSubTabs(this);
    }

    @Override
    public void attachTooltips(TooltipsPanel tooltipsPanel) {
        MultiblockUIHelper.attachPartTooltips(this, tooltipsPanel);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }
}
