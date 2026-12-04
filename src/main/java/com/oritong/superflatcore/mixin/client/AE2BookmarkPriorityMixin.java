package com.oritong.superflatcore.mixin.client;

import appeng.api.stacks.AEKey;
import appeng.integration.modules.jeirei.EncodingHelper;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.MEStorageMenu;
import com.oritong.superflatcore.client.ae2pattern.PatternRecipeContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/** EAEP's bookmark preference when that mod is absent. */
@Mixin(value = EncodingHelper.class, remap = false)
public abstract class AE2BookmarkPriorityMixin {
    @Inject(method = "getIngredientPriorities", at = @At("RETURN"), cancellable = true, remap = false)
    private static void superflatcore$preferBookmarks(MEStorageMenu menu, Comparator<GridInventoryEntry> comparator,
                                                      CallbackInfoReturnable<Map<AEKey, Integer>> cir) {
        var bookmarks = PatternRecipeContext.bookmarkKeys();
        if (bookmarks.isEmpty()) return;
        var priorities = new HashMap<>(cir.getReturnValue());
        int priority = Integer.MAX_VALUE;
        var ranked = new HashSet<AEKey>();
        for (var key : bookmarks) {
            if (ranked.add(key)) priorities.put(key, priority--);
        }
        cir.setReturnValue(priorities);
    }
}
