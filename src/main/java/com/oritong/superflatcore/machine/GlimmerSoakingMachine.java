package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.integration.mana.ManaFluidPolicy;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Mana-powered multiblock machine for {@code superflatcore:glimmer_soaking} recipes.
 * Consumes mana fluid from attached {@code superflatcore:mana_fluid_input_hatch} parts
 * without EU input or overclocking.
 */
public class GlimmerSoakingMachine extends WorkableMultiblockMachine
        implements IFancyUIMachine, IDisplayUIMachine, IManaConsumerMachine {
    public static final String MANA_DATA_KEY = GlimmerSoakingRules.MANA_DATA_KEY;

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            GlimmerSoakingMachine.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);

    private List<ManaFluidHatchPartMachine> cachedManaHatches = List.of();

    public GlimmerSoakingMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        cachedManaHatches = ManaMultiblockHelper.findInputHatches(this);
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        cachedManaHatches = List.of();
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        cachedManaHatches = List.of();
    }

    public static long resolveRequiredMana(@Nullable GTRecipe recipe) {
        return recipe == null ? 0L : resolveRequiredMana(recipe.data);
    }

    public static long resolveRequiredMana(@Nullable CompoundTag data) {
        return GlimmerSoakingRules.resolveRequiredMana(data);
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof GlimmerSoakingMachine soakingMachine)) {
            return ModifierFunction.NULL;
        }
        long requiredManaPerRun = resolveRequiredMana(recipe);
        long storedMana = soakingMachine.getStoredMana();
        if (requiredManaPerRun > 0L && storedMana < requiredManaPerRun) {
            RecipeLogic.putFailureReason(soakingMachine, recipe,
                    Component.translatable("recipe.superflatcore.mana_required", requiredManaPerRun));
            return ModifierFunction.NULL;
        }
        int itemParallel = ParallelLogic.getParallelAmountWithoutEU(
                machine, recipe, GlimmerSoakingRules.MAX_PARALLEL);
        int parallel = GlimmerSoakingRules.calculateMaxParallel(
                itemParallel, storedMana, requiredManaPerRun);
        if (parallel <= 0) {
            return ModifierFunction.NULL;
        }
        ModifierFunction parallelModifier = parallel == 1
                ? ModifierFunction.IDENTITY
                : ModifierFunction.builder()
                        .modifyAllContents(ContentModifier.multiplier(parallel))
                        .parallels(parallel)
                        .build();
        return modified -> {
            GTRecipe result = parallelModifier.apply(modified);
            if (result == null) {
                return null;
            }
            if (requiredManaPerRun > 0L) {
                long runs = Math.max(1, result.getTotalRuns());
                if (result == modified) {
                    result = modified.copy();
                }
                CompoundTag data = result.data == null ? new CompoundTag() : result.data.copy();
                data.putLong(MANA_DATA_KEY,
                        GlimmerSoakingRules.saturatedMultiply(requiredManaPerRun, runs));
                result.data = data;
            }
            return result;
        };
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        if (!super.beforeWorking(recipe)) {
            return false;
        }
        long requiredMana = resolveRequiredMana(recipe);
        if (!consumeMana(requiredMana)) {
            if (recipe != null) {
                RecipeLogic.putFailureReason(this, recipe,
                        Component.translatable("recipe.superflatcore.mana_required", requiredMana));
            }
            return false;
        }
        return true;
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 190, 125);
        group.addWidget(new LabelWidget(6, 6, Component.translatable("block.superflatcore.glimmer_soaking_machine")));
        group.addWidget(new LabelWidget(6, 28, this::getManaMeterLabelText));
        ManaMultiblockHelper.addManaBar(group, 6, 44, this::getManaProgress);
        group.addWidget(new LabelWidget(6, 66, () -> getProgressText().getString()));
        return group;
    }

    @Override
    public ModularUI createUI(Player player) {
        return MultiblockUIHelper.createFancyUI(this, player);
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        if (isFormed() && getRecipeLogic().isActive()) {
            GTRecipe active = getRecipeLogic().getLastRecipe();
            if (active != null && active.parallels > 1) {
                textList.add(Component.translatable("gtceu.multiblock.parallel", active.parallels)
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }
        }
        textList.add(Component.literal(getManaMeterText()));
        textList.add(getProgressText());
        getDefinition().getAdditionalDisplay().accept(this, textList);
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
    public long getStoredMana() {
        return ManaFluidPolicy.getManaFluid() == null ? 0L : ManaMultiblockHelper.getStoredMana(getManaHatches());
    }

    public long getManaCapacity() {
        return ManaMultiblockHelper.getManaCapacity(getManaHatches());
    }

    public boolean consumeMana(long required) {
        return ManaMultiblockHelper.consumeMana(getManaHatches(), required);
    }

    private List<ManaFluidHatchPartMachine> getManaHatches() {
        return isFormed() ? cachedManaHatches : List.of();
    }

    private String getManaMeterText() {
        return ManaMultiblockHelper.formatManaMeter(getStoredMana(), getManaCapacity());
    }

    private String getManaMeterLabelText() {
        return getManaMeterText().replace("%", "%%");
    }

    private double getManaProgress() {
        return ManaMultiblockHelper.getManaProgress(getStoredMana(), getManaCapacity());
    }

    private Component getProgressText() {
        return ManaMultiblockHelper.formatProgressText(this);
    }
}
