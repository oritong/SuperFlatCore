package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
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
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;

import java.util.List;

public class HeatExchangerMachine extends WorkableMultiblockMachine implements IFancyUIMachine, IDisplayUIMachine {
    private static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            HeatExchangerMachine.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);

    public HeatExchangerMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof HeatExchangerMachine)) {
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

        List<Content> fluidOutputs = recipe.outputs.getOrDefault(FluidRecipeCapability.CAP, List.of());
        int[] amounts = new int[fluidInputs.size() + fluidOutputs.size()];
        int idx = 0;
        for (Content content : fluidInputs) {
            FluidIngredient ing = FluidRecipeCapability.CAP.of(content.getContent());
            amounts[idx++] = ing == null ? 0 : ing.getAmount();
        }
        for (Content content : fluidOutputs) {
            FluidIngredient ing = FluidRecipeCapability.CAP.of(content.getContent());
            amounts[idx++] = ing == null ? 0 : ing.getAmount();
        }

        int maxSafeParallel = HeatExchangerRules.computeMaxSafeParallel(amounts);
        int parallel = ParallelLogic.getParallelAmountWithoutEU(machine, recipe, maxSafeParallel);
        if (parallel <= 0) {
            return ModifierFunction.NULL;
        }
        if (parallel == 1) {
            return ModifierFunction.IDENTITY;
        }
        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallel))
                .parallels(parallel)
                .build();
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
