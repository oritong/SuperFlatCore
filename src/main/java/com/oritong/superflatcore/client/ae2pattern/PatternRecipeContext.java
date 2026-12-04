package com.oritong.superflatcore.client.ae2pattern;

import appeng.integration.modules.jeirei.EncodingHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.menu.me.items.PatternEncodingTermMenu;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.jemi.runtime.JemiBookmarkOverlay;
import dev.emi.emi.jemi.JemiUtil;
import dev.emi.emi.runtime.EmiFavorites;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Objects;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.WeakHashMap;

/** Captures the transferred recipe category, including JEMI's JEI-backed recipes. */
public final class PatternRecipeContext implements IModPlugin {
    private static final WeakHashMap<PatternEncodingTermMenu, Category> CONTEXTS = new WeakHashMap<>();
    private static IJeiRuntime jei;
    public record Category(String id, String title) {
        public String search() { return PatternUploadSettings.get().resolve(id, title); }
    }

    @Override public ResourceLocation getPluginUid() { return new ResourceLocation("superflatcore", "pattern_upload"); }
    @Override public void onRuntimeAvailable(IJeiRuntime runtime) { jei = runtime; }
    @Override public void onRuntimeUnavailable() { jei = null; CONTEXTS.clear(); }

    public static Category get(PatternEncodingTermMenu menu) { return CONTEXTS.get(menu); }
    public static void consume(PatternEncodingTermMenu menu) { CONTEXTS.remove(menu); }

    public static List<AEKey> bookmarkKeys() {
        if (jei == null) return List.of();
        List<? extends ITypedIngredient<?>> bookmarks;
        if (jei.getBookmarkOverlay() instanceof JemiBookmarkOverlay) {
            bookmarks = EmiFavorites.favorites.stream()
                    .flatMap(favorite -> favorite.getEmiStacks().stream())
                    .map(JemiUtil::getTyped).flatMap(Optional::stream).toList();
        } else {
            // The pack uses JEI 15.74, while compile-time APIs are 15.20.
            // Read only the new bookmark list API, without an unsafe overlay cast.
            try {
                Object overlay = jei.getBookmarkOverlay();
                Object list = overlay.getClass().getMethod("getBookmarkList").invoke(overlay);
                var elements = (List<?>) list.getClass().getMethod("getElements").invoke(list);
                var typed = new ArrayList<ITypedIngredient<?>>();
                for (Object element : elements) {
                    typed.add((ITypedIngredient<?>) element.getClass().getMethod("getTypedIngredient").invoke(element));
                }
                bookmarks = typed;
            } catch (ReflectiveOperationException error) {
                return List.of();
            }
        }
        var keys = new ArrayList<AEKey>();
        for (var bookmark : bookmarks) {
            bookmark.getIngredient(VanillaTypes.ITEM_STACK).ifPresent(stack -> {
                var key = AEItemKey.of(stack);
                if (key != null) keys.add(key);
            });
            bookmark.getIngredient(ForgeTypes.FLUID_STACK).ifPresent(stack -> {
                var key = AEFluidKey.of(stack);
                if (key != null) keys.add(key);
            });
        }
        return keys;
    }

    public static void captureEmi(PatternEncodingTermMenu menu, Recipe<?> recipe, EmiRecipe emi) {
        if (recipe != null && EncodingHelper.isSupportedCraftingRecipe(recipe)) {
            CONTEXTS.put(menu, new Category("crafting", "crafting"));
        } else {
            var category = emi.getCategory();
            CONTEXTS.put(menu, new Category(category.getId().toString(), category.getName().getString()));
        }
    }

    public static void captureJei(PatternEncodingTermMenu menu, Object recipe) {
        if (recipe instanceof Recipe<?> vanilla && EncodingHelper.isSupportedCraftingRecipe(vanilla)) {
            CONTEXTS.put(menu, new Category("crafting", "crafting"));
            return;
        }
        if (jei != null) {
            var manager = jei.getRecipeManager();
            var types = jei.getJeiHelpers().getAllRecipeTypes()
                    .filter(type -> type.getRecipeClass().isInstance(recipe)).toList();
            var type = types.size() == 1 ? types.get(0) : types.stream()
                    .filter(candidate -> contains(manager, candidate, recipe)).findFirst().orElse(null);
            if (type != null) {
                CONTEXTS.put(menu, new Category(type.getUid().toString(), manager.getRecipeCategory(type).getTitle().getString()));
                return;
            }
        }
        if (recipe instanceof Recipe<?> vanilla) {
            var id = BuiltInRegistries.RECIPE_TYPE.getKey(vanilla.getType());
            if (id != null) {
                CONTEXTS.put(menu, new Category(id.toString(), id.getPath()));
                return;
            }
        }
        CONTEXTS.remove(menu);
    }

    private static <T> boolean contains(IRecipeManager manager, RecipeType<T> type, Object recipe) {
        return manager.createRecipeLookup(type).includeHidden().get()
                .anyMatch(candidate -> candidate == recipe || Objects.equals(candidate, recipe));
    }
}
