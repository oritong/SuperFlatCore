package com.oritong.superflatcore.client.ae2stock;

import appeng.api.integrations.emi.EmiStackConverter;
import appeng.api.integrations.emi.EmiStackConverters;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AmountFormat;
import appeng.api.stacks.GenericStack;
import com.mojang.logging.LogUtils;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2stock.AE2StockCompat;
import com.oritong.superflatcore.integration.ae2stock.NetworkItemCache;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.runtime.EmiFavorite;
import dev.emi.emi.screen.EmiScreenManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Client rendering and EMI conversion for the Core fallback stock overlay. */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, value = Dist.CLIENT)
public final class NetworkStockOverlayClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_CACHED_KEYS = 4096;
    private static final String[] SUFFIXES = {"k", "M", "G", "T", "P", "E", "Z", "Y"};
    private static final Optional<AEKey> NO_KEY = Optional.empty();
    private static final Map<EmiIngredient, Optional<AEKey>> EMI_KEY_CACHE = new IdentityHashMap<>();

    private NetworkStockOverlayClient() {}

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        NetworkItemCache.INSTANCE.clear();
        EMI_KEY_CACHE.clear();
    }

    public static boolean isEnabled() {
        return AE2StockCompat.useFallback() && NetworkItemCache.INSTANCE.isConnected();
    }

    public static void renderSlot(GuiGraphics graphics, AEKey key, int x, int y) {
        long amount = NetworkItemCache.INSTANCE.getAmount(key);
        boolean craftable = NetworkItemCache.INSTANCE.isCraftable(key);
        if (amount <= 0 && !craftable) {
            return;
        }
        if (amount > 0) {
            drawAmount(graphics, formatAmount(key, amount), x, y);
            if (craftable) {
                drawCraftableMarker(graphics, x, y);
            }
        } else {
            drawAmount(graphics, "+", x, y);
        }
    }

    public static void renderEmi(GuiGraphics graphics, EmiScreenManager.ScreenSpace space, int startIndex) {
        if (!isEnabled()) {
            return;
        }
        List<? extends EmiIngredient> stacks = space.getStacks();
        int index = startIndex;
        outer:
        for (int row = 0; row < space.th; row++) {
            for (int column = 0; column < space.getWidth(row); column++) {
                if (index >= stacks.size()) {
                    break outer;
                }
                AEKey key = toKey(stacks.get(index++));
                if (key != null) {
                    renderSlot(graphics, key, space.getX(column, row) + 1, space.getY(column, row));
                }
            }
        }
    }

    private static AEKey toKey(EmiIngredient ingredient) {
        if (ingredient == null || ingredient.isEmpty()
                || ingredient instanceof EmiFavorite favorite && favorite.getRecipe() != null) {
            return null;
        }
        Optional<AEKey> cached = EMI_KEY_CACHE.get(ingredient);
        if (cached != null) {
            return cached.orElse(null);
        }
        List<EmiStack> stacks = ingredient.getEmiStacks();
        if (stacks.size() != 1) {
            cacheKey(ingredient, null);
            return null;
        }
        GenericStack converted = null;
        EmiStack first = stacks.get(0);
        for (EmiStackConverter converter : EmiStackConverters.getConverters()) {
            try {
                converted = converter.toGenericStack(first);
            } catch (RuntimeException ex) {
                LOGGER.debug("EMI stack converter failed for {}", first.getId(), ex);
            }
            if (converted != null) {
                break;
            }
        }
        if (converted == null) {
            converted = fallback(first);
        }
        AEKey key = converted == null ? null : converted.what();
        cacheKey(ingredient, key);
        return key;
    }

    private static void cacheKey(EmiIngredient ingredient, AEKey key) {
        if (EMI_KEY_CACHE.size() >= MAX_CACHED_KEYS) {
            EMI_KEY_CACHE.clear();
        }
        EMI_KEY_CACHE.put(ingredient, key == null ? NO_KEY : Optional.of(key));
    }

    private static GenericStack fallback(EmiStack stack) {
        try {
            ItemStack item = stack.getItemStack();
            if (item != null && !item.isEmpty()) {
                return GenericStack.fromItemStack(item);
            }
            if (stack.getKey() instanceof Fluid fluid && fluid != Fluids.EMPTY) {
                return GenericStack.fromFluidStack(new FluidStack(fluid, 1, stack.getNbt()));
            }
        } catch (RuntimeException ex) {
            LOGGER.debug("EMI fallback key conversion failed for {}", stack.getId(), ex);
        }
        return null;
    }

    private static String formatAmount(AEKey key, long amount) {
        if (key.getAmountPerUnit() <= 1) {
            if (amount < 1000) {
                return Long.toString(amount);
            }
            double value = amount;
            int index = 0;
            while (value >= 1000 && index < SUFFIXES.length) {
                value /= 1000;
                index++;
            }
            String valueText = value >= 100 || Math.abs(value - Math.round(value)) < 0.001
                    ? Long.toString(Math.round(value))
                    : String.format(Locale.ROOT, "%.2f", value);
            return valueText + SUFFIXES[index - 1];
        }
        String formatted = key.formatAmount(amount, AmountFormat.SLOT);
        return key.getUnitSymbol() == null || key.getUnitSymbol().isEmpty()
                ? formatted : formatted + key.getUnitSymbol();
    }

    private static void drawAmount(GuiGraphics graphics, String text, int x, int y) {
        var font = Minecraft.getInstance().font;
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 17, y + 16, 300);
        pose.scale(0.5F, 0.5F, 1.0F);
        graphics.drawString(font, text, -font.width(text), -7, 0xFFFFFFFF, true);
        pose.popPose();
    }

    private static void drawCraftableMarker(GuiGraphics graphics, int x, int y) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 301);
        pose.scale(0.5F, 0.5F, 0.5F);
        graphics.drawString(Minecraft.getInstance().font, "+", (x + 1) * 2, (y + 1) * 2, 0xFFFFFFFF, true);
        pose.popPose();
    }
}
