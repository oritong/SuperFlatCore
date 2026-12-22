package com.oritong.superflatcore.client.ae2pattern;

import appeng.integration.modules.jeirei.EncodingHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.mojang.logging.LogUtils;
import com.oritong.superflatcore.SuperFlatCore;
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
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** Captures the transferred recipe category, including JEMI's JEI-backed recipes. */
public final class PatternRecipeContext implements IModPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final WeakHashMap<PatternEncodingTermMenu, Category> CONTEXTS = new WeakHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Method> BOOKMARK_LIST_METHODS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Method> ELEMENTS_METHODS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Method> TYPED_INGREDIENT_METHODS = new ConcurrentHashMap<>();
    private static boolean bookmarkErrorLogged;
    private static IJeiRuntime jei;
    public record Category(String id, String title) {
        public String search() { return PatternUploadSettings.get().resolve(id, title); }
    }

    @Override public ResourceLocation getPluginUid() { return SuperFlatCore.id("pattern_upload"); }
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
                Method getBookmarkList = cachedMethod(BOOKMARK_LIST_METHODS, overlay.getClass(), "getBookmarkList");
                Object list = getBookmarkList.invoke(overlay);
                Method getElements = cachedMethod(ELEMENTS_METHODS, list.getClass(), "getElements");
                var elements = (List<?>) getElements.invoke(list);
                var typed = new ArrayList<ITypedIngredient<?>>(elements.size());
                for (Object element : elements) {
                    Method getTyped = cachedMethod(TYPED_INGREDIENT_METHODS, element.getClass(), "getTypedIngredient");
                    typed.add((ITypedIngredient<?>) getTyped.invoke(element));
                }
                bookmarks = typed;
            } catch (ReflectiveOperationException error) {
                if (!bookmarkErrorLogged) {
                    bookmarkErrorLogged = true;
                    LOGGER.debug("JEI bookmark list API unavailable; skipping bookmark priority", error);
                }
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

    private static Method cachedMethod(ConcurrentHashMap<Class<?>, Method> cache, Class<?> type, String name)
            throws NoSuchMethodException {
        Method existing = cache.get(type);
        if (existing != null) {
            return existing;
        }
        Method resolved = type.getMethod(name);
        cache.put(type, resolved);
        return resolved;
    }

    private static <T> boolean contains(IRecipeManager manager, RecipeType<T> type, Object recipe) {
        return manager.createRecipeLookup(type).includeHidden().get()
                .anyMatch(candidate -> candidate == recipe || Objects.equals(candidate, recipe));
    }
}
