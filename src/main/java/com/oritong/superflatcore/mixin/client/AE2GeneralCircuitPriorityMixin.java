package com.oritong.superflatcore.mixin.client;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.integration.modules.jeirei.EncodingHelper;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.MEStorageMenu;
import com.oritong.superflatcore.integration.ae2pattern.GeneralCircuitPriority;
import net.minecraft.core.registries.BuiltInRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;

@Mixin(value = EncodingHelper.class, remap = false)
public abstract class AE2GeneralCircuitPriorityMixin {
    @Redirect(method = {"encodeProcessingRecipe", "encodeCraftingRecipe"}, at = @At(value = "INVOKE",
            target = "Lappeng/integration/modules/jeirei/EncodingHelper;getIngredientPriorities(Lappeng/menu/me/common/MEStorageMenu;Ljava/util/Comparator;)Ljava/util/Map;"),
            remap = false)
    private static Map<AEKey, Integer> superflatcore$preferCraftableGeneralCircuits(
            MEStorageMenu menu, Comparator<GridInventoryEntry> comparator) {
        // Calling the real method first preserves EAEP/JEI/EMI bookmark support.
        var priorities = EncodingHelper.getIngredientPriorities(menu, comparator);
        var craftableCircuits = new ArrayList<AEKey>();
        for (var entry : menu.getClientRepo().getAllEntries()) {
            if (entry.isCraftable() && entry.getWhat() instanceof AEItemKey itemKey) {
                var id = BuiltInRegistries.ITEM.getKey(itemKey.getItem());
                if (GeneralCircuitPriority.isGeneralCircuit(id.getNamespace(), id.getPath())) {
                    craftableCircuits.add(itemKey);
                }
            }
        }
        // Only ranks change: AE2 still checks each recipe's actual alternatives,
        // retains NBT and amounts, and merges processing inputs as usual.
        return GeneralCircuitPriority.prioritize(priorities, craftableCircuits);
    }
}
