package com.oritong.superflatcore.integration.botania;

import com.oritong.chocomocha_core.api.client.TooltipBuilder;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import vazkii.botania.api.BotaniaForgeCapabilities;
import vazkii.botania.api.item.CoordBoundItem;
import vazkii.botania.common.block.dispenser.WandBehavior;
import vazkii.botania.common.item.WandOfTheForestItem;
import vazkii.botania.forge.CapabilityUtil;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class DominionWandBotaniaIntegration {
    private static final ResourceLocation DOMINION_WAND_ID = new ResourceLocation("ars_nouveau", "dominion_wand");
    private static final ResourceLocation BOTANIA_TWIG_WAND_ID = new ResourceLocation("botania", "twig_wand");
    private static final String DOMINION_WAND_LANG = "item.ars_nouveau.dominion_wand";
    private static final String ARS_DOMINION_TAG = "an_dominion_wand";
    private static final String ARS_STRICT_MODE_TAG = "mode";
    private static final Map<TickKey, Long> LAST_USE_ON_TICK = new ConcurrentHashMap<>();

    private static volatile Item cachedDominionWand;
    private static volatile Item cachedTwigWand;

    private DominionWandBotaniaIntegration() {}

    public static boolean isDominionWand(ItemStack stack) {
        return !stack.isEmpty() && isDominionWandItem(stack.getItem());
    }

    public static boolean isDominionWandItem(Item item) {
        Item dominion = cachedDominionWand;
        if (dominion == null) {
            dominion = ForgeRegistries.ITEMS.getValue(DOMINION_WAND_ID);
            if (dominion != null) {
                cachedDominionWand = dominion;
            }
        }
        return dominion != null && item == dominion;
    }

    public static InteractionResult useOn(UseOnContext context) {
        if (!isDominionWand(context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        markUseOn(context);
        return botaniaWandDelegate().useOn(context);
    }

    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canToggleBotaniaMode(player, stack)) {
            return InteractionResultHolder.pass(stack);
        }
        clearDominionStrictMode(stack);
        if (level.isClientSide) {
            WandOfTheForestItem.setBindMode(stack, !WandOfTheForestItem.getBindMode(stack));
        }
        return botaniaWandDelegate().use(level, player, hand);
    }

    public static void clearDominionStrictMode(ItemStack stack) {
        if (!isDominionWand(stack)) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ARS_DOMINION_TAG)) {
            return;
        }
        CompoundTag dominionTag = tag.getCompound(ARS_DOMINION_TAG);
        if (dominionTag.getBoolean(ARS_STRICT_MODE_TAG)) {
            dominionTag.putBoolean(ARS_STRICT_MODE_TAG, false);
            tag.put(ARS_DOMINION_TAG, dominionTag);
        }
    }

    public static Component getNameWithBotaniaMode(ItemStack stack, Component fallbackName) {
        MutableComponent name = stack.hasCustomHoverName()
                ? fallbackName.copy()
                : Component.translatable(DOMINION_WAND_LANG);
        return name.append(" (")
                .append(Component.translatable(WandOfTheForestItem.getModeString(stack))
                        .withStyle(ChatFormatting.DARK_GREEN))
                .append(")");
    }

    public static boolean canToggleBotaniaMode(Player player, ItemStack stack) {
        return isDominionWand(stack)
                && player.isSecondaryUseActive()
                && !wasUsedOnBlockThisTick(player)
                && isLookingAtAir(player);
    }

    public static boolean isLookingAtAir(Player player) {
        HitResult hitResult = player.pick(5.0D, 0.0F, false);
        return hitResult == null || hitResult.getType() == HitResult.Type.MISS;
    }

    public static void markUseOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && isDominionWand(context.getItemInHand())) {
            Level level = context.getLevel();
            LAST_USE_ON_TICK.put(new TickKey(level.isClientSide, player.getUUID()), level.getGameTime());
        }
    }

    public static boolean wasUsedOnBlockThisTick(Player player) {
        Level level = player.level();
        Long tick = LAST_USE_ON_TICK.get(new TickKey(level.isClientSide, player.getUUID()));
        return tick != null && tick == level.getGameTime();
    }

    public static void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (isDominionWand(stack)) {
            botaniaWandDelegate().inventoryTick(stack, level, entity, slot, selected);
        }
    }

    public static void appendBotaniaTooltip(ItemStack stack, List<Component> tooltip) {
        if (isDominionWand(stack)) {
            new TooltipBuilder()
                    .line(Component.translatable(WandOfTheForestItem.getModeString(stack))
                            .withStyle(ChatFormatting.DARK_GREEN))
                    .appendTo(tooltip);
        }
    }

    public static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            Item dominionWand = ForgeRegistries.ITEMS.getValue(DOMINION_WAND_ID);
            if (dominionWand != null) {
                cachedDominionWand = dominionWand;
                DispenserBlock.registerBehavior(dominionWand, new WandBehavior());
            }
            Item twigWand = ForgeRegistries.ITEMS.getValue(BOTANIA_TWIG_WAND_ID);
            if (twigWand instanceof WandOfTheForestItem) {
                cachedTwigWand = twigWand;
            }
        });
    }

    public static void attachCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (isDominionWand(stack)) {
            CoordBoundItem boundItem = new WandOfTheForestItem.CoordBoundItemImpl(stack);
            event.addCapability(SuperFlatCore.id("dominion_wand_coord_bound_item"),
                    CapabilityUtil.makeProvider(BotaniaForgeCapabilities.COORD_BOUND_ITEM, boundItem));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        LAST_USE_ON_TICK.remove(new TickKey(true, id));
        LAST_USE_ON_TICK.remove(new TickKey(false, id));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_USE_ON_TICK.keySet().removeIf(key -> !key.clientSide());
    }

    private static Item botaniaWandDelegate() {
        Item item = cachedTwigWand;
        if (item == null) {
            item = ForgeRegistries.ITEMS.getValue(BOTANIA_TWIG_WAND_ID);
            if (item instanceof WandOfTheForestItem) {
                cachedTwigWand = item;
            } else {
                throw new IllegalStateException("Botania twig wand is not registered");
            }
        }
        return item;
    }

    private record TickKey(boolean clientSide, UUID playerId) {}
}
