package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.integration.mana.ManaFluidPolicy;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Mana-powered multiblock machine for {@code superflatcore:glimmer_soaking} recipes.
 * Consumes mana fluid from attached {@code superflatcore:mana_fluid_input_hatch} parts
 * without EU input or overclocking.
 */
public class GlimmerSoakingMachine extends WorkableMultiblockMachine
        implements IFancyUIMachine, IDisplayUIMachine, IManaConsumerMachine {
    public static final String MANA_DATA_KEY = GlimmerSoakingRules.MANA_DATA_KEY;

    private static final ResourceTexture MANA_BAR_TEXTURE = new ResourceTexture(
            new ResourceLocation("botania", "textures/gui/mana_hud.png"));
    private static final ResourceTexture MANA_BAR_FRAME = MANA_BAR_TEXTURE.getSubTexture(
            0, 0, 102.0 / 256.0, 5.0 / 256.0);
    private static final ResourceTexture MANA_BAR_EMPTY = MANA_BAR_TEXTURE.getSubTexture(
            0, 5.0 / 256.0, 100.0 / 256.0, 3.0 / 256.0).setColor(0xBF26333D);
    private static final ResourceTexture MANA_BAR_FILL = MANA_BAR_TEXTURE.getSubTexture(
            0, 5.0 / 256.0, 100.0 / 256.0, 3.0 / 256.0).setColor(0xBF55B9FF);

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            GlimmerSoakingMachine.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);

    public GlimmerSoakingMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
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
                result.data.putLong(MANA_DATA_KEY,
                        GlimmerSoakingRules.saturatedMultiply(requiredManaPerRun, runs));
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
        group.addWidget(new ImageWidget(6, 44, 102, 5, MANA_BAR_FRAME));
        group.addWidget(new ProgressWidget(this::getManaProgress, 7, 45, 100, 3,
                new ProgressTexture(MANA_BAR_EMPTY, MANA_BAR_FILL)
                        .setFillDirection(ProgressTexture.FillDirection.LEFT_TO_RIGHT)));
        group.addWidget(new LabelWidget(6, 66, () -> getProgressText().getString()));
        return group;
    }

    @Override
    public ModularUI createUI(Player player) {
        return new ModularUI(198, 208, this, player)
                .widget(new FancyMachineUIWidget(this, 198, 208));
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
        return getParts().stream()
                .filter(IFancyUIProvider.class::isInstance)
                .map(IFancyUIProvider.class::cast)
                .toList();
    }

    @Override
    public void attachTooltips(TooltipsPanel tooltipsPanel) {
        for (IMultiPart part : getParts()) {
            part.attachFancyTooltipsToController(this, tooltipsPanel);
        }
    }

    public long getStoredMana() {
        if (getManaFluid() == null) {
            return 0L;
        }
        long total = 0L;
        for (ManaFluidHatchPartMachine hatch : getManaHatches()) {
            for (int tank = 0; tank < hatch.tank.getTanks(); tank++) {
                FluidStack fluid = hatch.tank.getFluidInTank(tank);
                if (ManaFluidPolicy.isMana(fluid)) {
                    total += fluid.getAmount();
                }
            }
        }
        return total;
    }

    public long getManaCapacity() {
        long total = 0L;
        for (ManaFluidHatchPartMachine hatch : getManaHatches()) {
            for (int tank = 0; tank < hatch.tank.getTanks(); tank++) {
                total += hatch.tank.getTankCapacity(tank);
            }
        }
        return total;
    }

    public boolean consumeMana(long required) {
        if (required <= 0L) {
            return true;
        }
        Fluid manaFluid = getManaFluid();
        if (manaFluid == null || getStoredMana() < required) {
            return false;
        }

        long remaining = required;
        for (ManaFluidHatchPartMachine hatch : getManaHatches()) {
            for (int tank = 0; tank < hatch.tank.getTanks() && remaining > 0L; tank++) {
                FluidStack stored = hatch.tank.getFluidInTank(tank);
                if (!ManaFluidPolicy.isMana(stored)) {
                    continue;
                }
                int toDrain = (int) Math.min(Integer.MAX_VALUE, remaining);
                FluidStack drained = hatch.tank.drainInternal(new FluidStack(manaFluid, toDrain),
                        IFluidHandler.FluidAction.EXECUTE);
                remaining -= drained.getAmount();
            }
        }
        return remaining == 0L;
    }

    private List<ManaFluidHatchPartMachine> getManaHatches() {
        return getParts().stream()
                .filter(ManaFluidHatchPartMachine.class::isInstance)
                .map(ManaFluidHatchPartMachine.class::cast)
                .filter(ManaFluidHatchPartMachine::isInputHatch)
                .toList();
    }

    @Nullable
    private Fluid getManaFluid() {
        return ForgeRegistries.FLUIDS.getValue(ManaFluidPolicy.MANA_FLUID_ID);
    }

    private String getManaMeterText() {
        long current = getStoredMana();
        long capacity = getManaCapacity();
        int percent = capacity <= 0L ? 0 : (int) Math.min(100L, current * 100L / capacity);
        return Component.translatable("gui.superflatcore.mana_oppressor.mana").getString()
                + ": " + String.format(Locale.ROOT, "%d/%d mB (%d%%)", current, capacity, percent);
    }

    private String getManaMeterLabelText() {
        return getManaMeterText().replace("%", "%%");
    }

    private double getManaProgress() {
        long capacity = getManaCapacity();
        return capacity <= 0L ? 0.0D : Math.min(1.0D, (double) getStoredMana() / capacity);
    }

    private Component getProgressText() {
        RecipeLogic logic = getRecipeLogic();
        if (!isFormed()) {
            return Component.translatable("gtceu.multiblock.invalid_structure").withStyle(ChatFormatting.RED);
        }
        if (logic.isActive()) {
            return Component.translatable("gtceu.multiblock.progress",
                    (int) (logic.getProgressPercent() * 100));
        }
        return Component.translatable("gtceu.multiblock.idling");
    }
}
