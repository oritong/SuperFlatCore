package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeHandler;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.IntCircuitIngredient;
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.oritong.superflatcore.machine.LargeVoidMinerRules.WeightedOre;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Dual-mode Large Void Miner ({@code superflatcore:large_void_miner}):
 * <ul>
 *     <li>Mode 1 ({@code large_void_miner_random}): weighted sampling over the configurable stone-base ore pool.</li>
 *     <li>Mode 2 ({@code large_void_miner_targeted}): circuit + drill targeted recipes where drills stay
 *     {@code notConsumable} (preventing parallel locking) and consume 1 drill probabilistically per cycle
 *     via {@code drill_consume_chance}.</li>
 * </ul>
 */
public class LargeVoidMinerMachine extends WorkableElectricMultiblockMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            LargeVoidMinerMachine.class, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    public LargeVoidMinerMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    protected @NotNull RecipeLogic createRecipeLogic(Object... args) {
        return new LargeVoidMinerRecipeLogic(this);
    }

    @Override
    public GTRecipeType getRecipeType() {
        GTRecipeType[] types = getRecipeTypes();
        if (types.length == 0) {
            return super.getRecipeType();
        }
        return types[LargeVoidMinerRules.normalizeRecipeTypeIndex(getActiveRecipeType(), types.length)];
    }

    @Override
    public void setActiveRecipeType(int activeRecipeType) {
        int normalized = LargeVoidMinerRules.normalizeRecipeTypeIndex(
                activeRecipeType, getRecipeTypes().length);
        boolean changed = normalized != getActiveRecipeType();
        super.setActiveRecipeType(normalized);
        if (changed && !isRemote() && recipeLogic != null) {
            recipeLogic.markLastRecipeDirty();
            recipeLogic.updateTickSubscription();
        }
    }

    /** Generates weighted standard stone-base ore outputs for Mode 1 after parallel/OC/batch scaling. */
    public static ModifierFunction randomPoolModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof LargeVoidMinerMachine miner)
                || recipe.getType() != SFRecipeTypes.LARGE_VOID_MINER_RANDOM_RECIPES) {
            return ModifierFunction.IDENTITY;
        }
        LargeVoidMinerPoolConfig poolConfig = LargeVoidMinerPoolConfig.get();
        List<WeightedOre> rulePool = poolConfig.getRulePool();
        Map<String, Item> itemLookup = poolConfig.getItemLookup();
        if (rulePool.isEmpty() || itemLookup.isEmpty()) {
            return ModifierFunction.NULL;
        }
        int oresPerRun = poolConfig.getOresPerRun();
        int rollsPerRun = poolConfig.getRollsPerRun();
        int maxDistinct = poolConfig.getMaxDistinctRollsPerCycle();

        return original -> {
            long totalRuns = Math.max(1L, original.getTotalRuns());
            Level level = miner.getLevel();
            Map<String, Long> rolled = LargeVoidMinerRules.rollWeightedOres(
                    rulePool,
                    totalRuns,
                    oresPerRun,
                    rollsPerRun,
                    maxDistinct,
                    bound -> {
                        if (level != null) {
                            long hi = Math.max(1L, bound);
                            if (hi <= Integer.MAX_VALUE) {
                                return level.random.nextInt((int) hi);
                            }
                            return Math.floorMod(level.random.nextLong(), hi);
                        }
                        return ThreadLocalRandom.current().nextLong(Math.max(1L, bound));
                    });
            if (rolled.isEmpty()) {
                return null;
            }
            GTRecipe adjusted = original.copy();
            List<Content> generatedOutputs = new ArrayList<>(rolled.size());
            for (Map.Entry<String, Long> entry : rolled.entrySet()) {
                Item item = itemLookup.get(entry.getKey());
                long remaining = entry.getValue();
                if (item == null || item == Items.AIR || remaining <= 0L) {
                    continue;
                }
                while (remaining > 0L) {
                    int chunk = (int) Math.min(Integer.MAX_VALUE, remaining);
                    generatedOutputs.add(new Content(
                            SizedIngredient.create(new ItemStack(item, chunk)),
                            ChanceLogic.getMaxChancedValue(),
                            ChanceLogic.getMaxChancedValue(),
                            0));
                    remaining -= chunk;
                }
            }
            if (generatedOutputs.isEmpty()) {
                return null;
            }
            adjusted.outputs.put(ItemRecipeCapability.CAP, generatedOutputs);
            return adjusted;
        };
    }

    @Override
    public boolean beforeWorking(@Nullable GTRecipe recipe) {
        if (!super.beforeWorking(recipe)) {
            return false;
        }
        if (recipe != null && recipe.getType() == SFRecipeTypes.LARGE_VOID_MINER_TARGETED_RECIPES) {
            List<Ingredient> drills = extractDrillIngredients(recipe);
            for (Ingredient drill : drills) {
                if (!consumeOneMatchingItem(drill, true)) {
                    RecipeLogic.putFailureReason(this, recipe,
                            Component.translatable("superflatcore.multiblock.large_void_miner.no_drill"));
                    return false;
                }
            }
        }
        return true;
    }

    private void tryConsumeTargetedDrill(GTRecipe recipe) {
        Level level = getLevel();
        if (level == null || level.isClientSide) {
            return;
        }
        double chance = readDrillConsumeChance(recipe.data);
        if (chance <= 0.0) {
            return;
        }
        List<Ingredient> drills = extractDrillIngredients(recipe);
        for (Ingredient drill : drills) {
            if (chance >= 1.0 || level.random.nextDouble() < chance) {
                consumeOneMatchingItem(drill, false);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private boolean consumeOneMatchingItem(Ingredient drill, boolean simulate) {
        List<IRecipeHandler<?>> handlers = getCapabilitiesFlat(IO.IN, ItemRecipeCapability.CAP);
        Ingredient inner = SizedIngredient.getInner(drill);
        for (IRecipeHandler<?> rawHandler : handlers) {
            var handler = (IRecipeHandler<Ingredient>) rawHandler;
            List<Ingredient> ingredients = new ArrayList<>(1);
            ingredients.add(SizedIngredient.create(inner, 1));
            List<Ingredient> leftover = handler.handleRecipeInner(IO.IN, null, ingredients, simulate);
            if (leftover == null || leftover.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static List<Ingredient> extractDrillIngredients(GTRecipe recipe) {
        if (recipe.data != null && recipe.data.contains(LargeVoidMinerRules.DRILL_ITEM_KEY, Tag.TAG_STRING)) {
            String overrideId = recipe.data.getString(LargeVoidMinerRules.DRILL_ITEM_KEY);
            ResourceLocation rl = ResourceLocation.tryParse(overrideId);
            if (rl != null) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return List.of(Ingredient.of(item));
                }
            }
        }
        List<Content> itemInputs = recipe.inputs.getOrDefault(ItemRecipeCapability.CAP, List.of());
        List<Ingredient> drills = new ArrayList<>();
        for (Content content : itemInputs) {
            if (content.chance != 0) {
                continue;
            }
            Ingredient ingredient = ItemRecipeCapability.CAP.of(content.getContent());
            if (ingredient == null || ingredient.isEmpty()) {
                continue;
            }
            Ingredient inner = SizedIngredient.getInner(ingredient);
            if (inner instanceof IntCircuitIngredient || ingredient instanceof IntCircuitIngredient) {
                continue;
            }
            drills.add(inner);
        }
        return drills;
    }

    public static double readDrillConsumeChance(@Nullable CompoundTag data) {
        if (data == null || !data.contains(LargeVoidMinerRules.DRILL_CONSUME_CHANCE_KEY)) {
            return 0.0;
        }
        Tag tag = data.get(LargeVoidMinerRules.DRILL_CONSUME_CHANCE_KEY);
        if (tag instanceof NumericTag numeric) {
            return LargeVoidMinerRules.parseDrillConsumeChance(numeric.getAsDouble());
        }
        if (tag instanceof StringTag stringTag) {
            return LargeVoidMinerRules.parseDrillConsumeChanceString(stringTag.getAsString());
        }
        return 0.0;
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (!isFormed()) {
            return;
        }
        GTRecipeType activeType = getRecipeType();
        if (activeType == SFRecipeTypes.LARGE_VOID_MINER_RANDOM_RECIPES) {
            LargeVoidMinerPoolConfig pool = LargeVoidMinerPoolConfig.get();
            textList.add(Component.translatable("superflatcore.multiblock.large_void_miner.pool_status",
                    pool.getResolvedPool().size(), pool.getOresPerRun())
                    .withStyle(ChatFormatting.GRAY));
        } else if (activeType == SFRecipeTypes.LARGE_VOID_MINER_TARGETED_RECIPES) {
            GTRecipe last = recipeLogic.getLastRecipe();
            if (last != null && last.data != null
                    && last.data.contains(LargeVoidMinerRules.DRILL_CONSUME_CHANCE_KEY)) {
                double chance = readDrillConsumeChance(last.data);
                String percent = String.format(Locale.ROOT, "%.2f", chance * 100.0);
                textList.add(Component.translatable("superflatcore.multiblock.large_void_miner.drill_chance",
                        percent).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    private static final class LargeVoidMinerRecipeLogic extends RecipeLogic {
        private final LargeVoidMinerMachine miner;

        private LargeVoidMinerRecipeLogic(LargeVoidMinerMachine miner) {
            super(miner);
            this.miner = miner;
        }

        @Override
        public void onRecipeFinish() {
            if (lastRecipe != null && lastRecipe.getType() == SFRecipeTypes.LARGE_VOID_MINER_TARGETED_RECIPES) {
                miner.tryConsumeTargetedDrill(lastRecipe);
            }
            super.onRecipeFinish();
        }
    }
}
