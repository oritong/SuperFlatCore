package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.fancy.TooltipsPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IDisplayUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.MultiblockState;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.gregtechceu.gtceu.common.data.GTRecipeModifiers;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.integration.mana.ManaFluidPolicy;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.botania.api.recipe.ManaInfusionRecipe;
import vazkii.botania.api.recipe.StateIngredient;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.crafting.BotaniaRecipeTypes;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ManaOppressorMachine extends WorkableMultiblockMachine
        implements IFancyUIMachine, IDisplayUIMachine, IManaConsumerMachine, IMultiRecipeBatchMachine {
    public static final String MANA_DATA_KEY = IManaConsumerMachine.MANA_DATA_KEY;
    private static final ResourceLocation OTHERSTONE_ID = new ResourceLocation("occultism", "otherstone");
    private static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            ManaOppressorMachine.class, WorkableMultiblockMachine.MANAGED_FIELD_HOLDER);
    private static volatile Block cachedOtherstone;

    private List<ManaFluidHatchPartMachine> cachedManaHatches = List.of();
    private BlockPos cachedBasePos;
    private WeakReference<RecipeManager> cachedRecipeManager = new WeakReference<>(null);
    private List<ManaInfusionRecipe> cachedInfusionRecipes = List.of();
    private List<GTRecipe> cachedInfusionGTRecipes = List.of();
    private int cachedRecipeCount = -1;

    private boolean batchSearchActive;
    private BlockState searchBaseState;
    private List<ItemStack> searchInputStacks = List.of();
    private List<ManaInfusionRecipe> searchInfusionRecipes = List.of();

    public ManaOppressorMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        cachedManaHatches = ManaMultiblockHelper.findInputHatches(this);
        cachedBasePos = findBasePos();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        cachedManaHatches = List.of();
        cachedBasePos = null;
    }

    @Override
    public void onPartUnload() {
        super.onPartUnload();
        cachedManaHatches = List.of();
        cachedBasePos = null;
    }

    public static ModifierFunction recipeModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof ManaOppressorMachine manaMachine)) {
            return ModifierFunction.NULL;
        }

        if (manaMachine.isOppressionMode()) {
            ModifierFunction parallelModifier = GTRecipeModifiers.PARALLEL_HATCH.getModifier(machine, recipe);
            if (parallelModifier == ModifierFunction.NULL) {
                return ModifierFunction.NULL;
            }
            return modified -> {
                GTRecipe result = parallelModifier.apply(modified);
                if (result == null) {
                    return null;
                }
                long mana = Math.max(0L, recipe.data == null ? 0L : recipe.data.getLong(MANA_DATA_KEY));
                long runs = Math.max(1, result.getTotalRuns());
                if (result == modified) {
                    result = modified.copy();
                }
                CompoundTag data = result.data == null ? new CompoundTag() : result.data.copy();
                data.putLong(MANA_DATA_KEY, saturatedMultiply(mana, runs));
                result.data = data;
                return result;
            };
        }

        ManaInfusionRecipe sourceRecipe = manaMachine.findInfusionRecipe(recipe);
        if (sourceRecipe == null || ManaFluidPolicy.getManaFluid() == null
                || manaMachine.getParallelHatch().isPresent()) {
            return ModifierFunction.NULL;
        }
        return modified -> {
            int parallel = ParallelLogic.getParallelAmountWithoutEU(machine, modified, Integer.MAX_VALUE);
            if (parallel <= 0) {
                return null;
            }
            GTRecipe result = modified.copy(ContentModifier.multiplier(parallel), false);
            result.duration = 40;
            CompoundTag data = result.data == null ? new CompoundTag() : result.data.copy();
            data.putLong(MANA_DATA_KEY,
                    saturatedMultiply(sourceRecipe.getManaToConsume(), parallel));
            result.data = data;
            return result;
        };
    }

    @Override
    public GTRecipeType getRecipeType() {
        return isOppressionMode()
                ? SFRecipeTypes.MANA_OPPRESSION_RECIPES
                : SFRecipeTypes.MANA_INFUSION_RECIPES;
    }

    @Override
    public boolean beforeWorking(GTRecipe recipe) {
        return super.beforeWorking(recipe)
                && ManaMultiblockHelper.consumeMana(getManaHatches(),
                recipe == null ? 0L : recipe.data.getLong(MANA_DATA_KEY));
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 190, 125);
        group.addWidget(new LabelWidget(6, 6, Component.translatable("block.superflatcore.mana_oppressor")));
        group.addWidget(new LabelWidget(6, 24, () -> getModeText().getString()));
        group.addWidget(new LabelWidget(6, 44, this::getManaMeterLabelText));
        ManaMultiblockHelper.addManaBar(group, 6, 60, this::getManaProgress);
        group.addWidget(new LabelWidget(6, 80, () -> getProgressText().getString()));
        return group;
    }

    @Override
    public ModularUI createUI(Player player) {
        return MultiblockUIHelper.createFancyUI(this, player);
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        IDisplayUIMachine.super.addDisplayText(textList);
        textList.add(getModeText());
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
    public boolean shouldUseSingleRecipeMode() {
        return isOppressionMode();
    }

    @Override
    public Iterator<GTRecipe> createBatchRecipeIterator() {
        return getInfusionGTRecipes().iterator();
    }

    @Override
    public boolean isBatchCandidateAllowed(GTRecipe recipe) {
        return isInfusionRecipeAllowed(recipe);
    }

    @Override
    public int getFixedBatchDuration() {
        return isOppressionMode() ? -1 : 40;
    }

    @Override
    public void beginBatchSearch() {
        batchSearchActive = true;
        searchBaseState = resolveBaseState();
        searchInputStacks = collectInputItemStacks();
        refreshInfusionRecipeCache();
        searchInfusionRecipes = cachedInfusionRecipes;
    }

    @Override
    public void endBatchSearch() {
        batchSearchActive = false;
        searchBaseState = null;
        searchInputStacks = List.of();
        searchInfusionRecipes = List.of();
    }

    public boolean isOppressionMode() {
        return getBaseState().is(BotaniaBlocks.manaVoid);
    }

    public static boolean isOppressionMode(MultiblockState state) {
        MetaMachine controller = MetaMachine.getMachine(state.getWorld(), state.controllerPos);
        return controller instanceof ManaOppressorMachine manaMachine && manaMachine.isOppressionMode();
    }

    public BlockState getBaseState() {
        if (batchSearchActive && searchBaseState != null) {
            return searchBaseState;
        }
        return resolveBaseState();
    }

    private BlockState resolveBaseState() {
        Level level = getLevel();
        if (level == null) {
            return Blocks.AIR.defaultBlockState();
        }
        if (cachedBasePos != null) {
            BlockState cached = level.getBlockState(cachedBasePos);
            if (isValidBaseBlock(cached, level)) {
                return cached;
            }
        }
        BlockPos found = findBasePos();
        cachedBasePos = found;
        return found == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(found);
    }

    private BlockPos findBasePos() {
        Level level = getLevel();
        if (level == null) {
            return null;
        }
        BlockPos controller = getPos();
        Direction facing = getFrontFacing();
        Direction[] directions = {
                facing,
                facing.getOpposite(),
                facing.getClockWise(),
                facing.getCounterClockWise()
        };
        for (Direction direction : directions) {
            for (int verticalOffset : new int[] { 1, -1 }) {
                BlockPos candidatePos = controller.relative(direction, 2).offset(0, verticalOffset, 0);
                if (isValidBaseBlock(level.getBlockState(candidatePos), level)) {
                    return candidatePos;
                }
            }
        }
        return null;
    }

    public boolean acceptsBaseState(BlockState state) {
        return isValidBaseBlock(state, getLevel());
    }

    public boolean isInfusionRecipeAllowed(GTRecipe candidate) {
        ManaInfusionRecipe infusionRecipe = findInfusionRecipe(candidate);
        if (infusionRecipe == null) {
            return false;
        }

        BlockState base = getBaseState();
        if (base.is(BotaniaBlocks.manaDiamondBlock)) {
            return infusionRecipe.getRecipeCatalyst() == null;
        }
        if (base.is(BotaniaBlocks.manaVoid) || base.isAir()) {
            return false;
        }

        StateIngredient catalyst = infusionRecipe.getRecipeCatalyst();
        if (catalyst != null) {
            return catalyst.test(base);
        }

        List<ItemStack> inputs = batchSearchActive ? searchInputStacks : collectInputItemStacks();
        List<ManaInfusionRecipe> recipes = batchSearchActive ? searchInfusionRecipes : getInfusionRecipes();
        for (ItemStack stack : inputs) {
            if (!infusionRecipe.matches(stack)) {
                continue;
            }
            for (ManaInfusionRecipe recipe : recipes) {
                StateIngredient recipeCatalyst = recipe.getRecipeCatalyst();
                if (recipe.matches(stack) && recipeCatalyst != null && recipeCatalyst.test(base)) {
                    return false;
                }
            }
            break;
        }
        return true;
    }

    public static boolean isValidBaseBlock(BlockState state, Level level) {
        if (state.is(BotaniaBlocks.manaVoid)
                || state.is(BotaniaBlocks.manaDiamondBlock)
                || state.is(BotaniaBlocks.alchemyCatalyst)
                || state.is(BotaniaBlocks.conjurationCatalyst)) {
            return true;
        }
        Block otherstone = getOtherstoneBlock();
        if (otherstone != null && state.is(otherstone)) {
            return true;
        }
        if (level == null) {
            return false;
        }
        for (ManaInfusionRecipe recipe : BotaniaRecipeTypes.getRecipes(level,
                BotaniaRecipeTypes.MANA_INFUSION_TYPE).values()) {
            StateIngredient catalyst = recipe.getRecipeCatalyst();
            if (catalyst != null && catalyst.test(state)) {
                return true;
            }
        }
        return false;
    }

    private static Block getOtherstoneBlock() {
        Block otherstone = cachedOtherstone;
        if (otherstone == null) {
            otherstone = ForgeRegistries.BLOCKS.getValue(OTHERSTONE_ID);
            if (otherstone != null && otherstone != Blocks.AIR) {
                cachedOtherstone = otherstone;
            } else {
                return null;
            }
        }
        return otherstone;
    }

    @Override
    public long getStoredMana() {
        return ManaMultiblockHelper.getStoredMana(getManaHatches());
    }

    public long getManaCapacity() {
        return ManaMultiblockHelper.getManaCapacity(getManaHatches());
    }

    private ManaInfusionRecipe findInfusionRecipe(GTRecipe recipe) {
        Level level = getLevel();
        if (level == null || recipe == null) {
            return null;
        }
        return level.getRecipeManager().byKey(recipe.id)
                .filter(ManaInfusionRecipe.class::isInstance)
                .map(ManaInfusionRecipe.class::cast)
                .orElse(null);
    }

    private void refreshInfusionRecipeCache() {
        Level level = getLevel();
        if (level == null) {
            cachedInfusionRecipes = List.of();
            cachedInfusionGTRecipes = List.of();
            cachedRecipeCount = -1;
            return;
        }
        RecipeManager manager = level.getRecipeManager();
        Map<ResourceLocation, ManaInfusionRecipe> map =
                BotaniaRecipeTypes.getRecipes(level, BotaniaRecipeTypes.MANA_INFUSION_TYPE);
        if (cachedRecipeManager.get() == manager && cachedRecipeCount == map.size()) {
            return;
        }
        List<ManaInfusionRecipe> raw = new ArrayList<>(map.values());
        List<GTRecipe> converted = new ArrayList<>(raw.size());
        for (ManaInfusionRecipe recipe : raw) {
            converted.add(SFRecipeTypes.MANA_INFUSION_RECIPES.toGTrecipe(recipe.getId(), recipe));
        }
        cachedRecipeManager = new WeakReference<>(manager);
        cachedRecipeCount = map.size();
        cachedInfusionRecipes = List.copyOf(raw);
        cachedInfusionGTRecipes = List.copyOf(converted);
    }

    private List<ManaInfusionRecipe> getInfusionRecipes() {
        refreshInfusionRecipeCache();
        return cachedInfusionRecipes;
    }

    public List<GTRecipe> getInfusionGTRecipes() {
        refreshInfusionRecipeCache();
        return cachedInfusionGTRecipes;
    }

    private List<ItemStack> collectInputItemStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        Map<RecipeCapability<?>, List<IRecipeHandler<?>>> handlers =
                getCapabilitiesFlat().getOrDefault(IO.IN, Map.of());
        for (IRecipeHandler<?> handler : handlers.getOrDefault(ItemRecipeCapability.CAP, List.of())) {
            for (Object content : handler.getContents()) {
                if (content instanceof ItemStack stack && !stack.isEmpty()) {
                    stacks.add(stack);
                }
            }
        }
        return stacks;
    }

    private List<ManaFluidHatchPartMachine> getManaHatches() {
        return isFormed() ? cachedManaHatches : List.of();
    }

    private Component getModeText() {
        return Component.translatable("gui.superflatcore.mana_oppressor.mode",
                Component.translatable(isOppressionMode()
                        ? "gui.superflatcore.mana_oppressor.mode.oppression"
                        : "gui.superflatcore.mana_oppressor.mode.infusion").getString());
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

    private static long saturatedMultiply(long value, long multiplier) {
        if (value <= 0 || multiplier <= 0) {
            return 0;
        }
        return value > Long.MAX_VALUE / multiplier ? Long.MAX_VALUE : value * multiplier;
    }
}
