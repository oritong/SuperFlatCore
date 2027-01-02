package com.oritong.superflatcore.machine;

import com.oritong.chocomocha_core.api.config.JsonConfig;
import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.LargeVoidMinerRules.WeightedOre;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON-backed weighted ore pool config for Mode 1 of {@code superflatcore:large_void_miner}. */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class LargeVoidMinerPoolConfig {
    private static LargeVoidMinerPoolConfig instance;

    private final JsonConfig<PoolData> config;
    private volatile List<ResolvedWeightedOre> cachedPool;
    private volatile List<WeightedOre> cachedRulePool;
    private volatile Map<String, Item> cachedItemLookup;
    private volatile List<ItemStack> cachedPreviewStacks;

    public static final class PoolData {
        public int oresPerRun = LargeVoidMinerRules.DEFAULT_ORES_PER_RUN;
        public int rollsPerRun = LargeVoidMinerRules.DEFAULT_ROLLS_PER_RUN;
        public int maxDistinctRollsPerCycle = LargeVoidMinerRules.DEFAULT_MAX_DISTINCT_ROLLS;
        public Map<String, Integer> oreWeights = LargeVoidMinerRules.defaultOreWeights();
    }

    public record ResolvedWeightedOre(String itemId, Item item, int weight) {}

    private LargeVoidMinerPoolConfig() {
        Path path = ChocoPlatform.services().configDir().resolve("superflatcore/large_void_miner_pool.json");
        this.config = new JsonConfig<>(path, PoolData.class, PoolData::new);
        normalize(this.config.get());
    }

    private static void normalize(PoolData data) {
        if (data.oresPerRun <= 0) {
            data.oresPerRun = LargeVoidMinerRules.DEFAULT_ORES_PER_RUN;
        }
        if (data.rollsPerRun <= 0) {
            data.rollsPerRun = LargeVoidMinerRules.DEFAULT_ROLLS_PER_RUN;
        }
        if (data.maxDistinctRollsPerCycle <= 0) {
            data.maxDistinctRollsPerCycle = LargeVoidMinerRules.DEFAULT_MAX_DISTINCT_ROLLS;
        }
        if (data.oreWeights == null || data.oreWeights.isEmpty()) {
            data.oreWeights = LargeVoidMinerRules.defaultOreWeights();
        }
    }

    public static synchronized LargeVoidMinerPoolConfig get() {
        if (instance == null) {
            instance = new LargeVoidMinerPoolConfig();
        }
        return instance;
    }

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) manager -> get().reload());
    }

    public synchronized void reload() {
        config.load();
        normalize(config.get());
        cachedPool = null;
        cachedRulePool = null;
        cachedItemLookup = null;
        cachedPreviewStacks = null;
    }

    public int getOresPerRun() {
        return Math.max(1, config.get().oresPerRun);
    }

    public int getRollsPerRun() {
        return Math.max(1, config.get().rollsPerRun);
    }

    public int getMaxDistinctRollsPerCycle() {
        return Math.max(1, config.get().maxDistinctRollsPerCycle);
    }

    public List<ResolvedWeightedOre> getResolvedPool() {
        List<ResolvedWeightedOre> pool = cachedPool;
        if (pool == null) {
            rebuildCache();
            pool = cachedPool;
        }
        return pool;
    }

    public List<WeightedOre> getRulePool() {
        List<WeightedOre> pool = cachedRulePool;
        if (pool == null) {
            rebuildCache();
            pool = cachedRulePool;
        }
        return pool;
    }

    public Map<String, Item> getItemLookup() {
        Map<String, Item> lookup = cachedItemLookup;
        if (lookup == null) {
            rebuildCache();
            lookup = cachedItemLookup;
        }
        return lookup;
    }

    public List<ItemStack> getPreviewStacks() {
        List<ItemStack> stacks = cachedPreviewStacks;
        if (stacks == null) {
            rebuildCache();
            stacks = cachedPreviewStacks;
        }
        return stacks;
    }

    private synchronized void rebuildCache() {
        PoolData data = config.get();
        normalize(data);
        List<ResolvedWeightedOre> resolved = new ArrayList<>();
        List<WeightedOre> rulePool = new ArrayList<>();
        Map<String, Item> lookup = new LinkedHashMap<>();
        List<ItemStack> previews = new ArrayList<>();

        for (Map.Entry<String, Integer> entry : data.oreWeights.entrySet()) {
            String id = entry.getKey();
            int weight = entry.getValue() == null ? 0 : entry.getValue();
            if (id == null || id.isBlank() || weight <= 0) {
                continue;
            }
            ResourceLocation rl = ResourceLocation.tryParse(id.strip());
            if (rl == null) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item == null || item == Items.AIR) {
                continue;
            }
            String canonical = rl.toString();
            resolved.add(new ResolvedWeightedOre(canonical, item, weight));
            rulePool.add(new WeightedOre(canonical, weight));
            lookup.putIfAbsent(canonical, item);
            previews.add(new ItemStack(item));
        }

        cachedPool = List.copyOf(resolved);
        cachedRulePool = List.copyOf(rulePool);
        cachedItemLookup = Map.copyOf(lookup);
        cachedPreviewStacks = List.copyOf(previews);
    }
}
