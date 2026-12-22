package com.oritong.superflatcore.client.ae2pattern;

import appeng.client.gui.Icon;
import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.oritong.chocomocha_core.api.client.ClientHelper;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2pattern.PatternProvidersPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.integration.ae2pattern.EncodeAndUploadPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRules;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadService.ProviderEntry;
import com.oritong.superflatcore.network.SFNetwork;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.ref.WeakReference;
import java.util.List;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, value = Dist.CLIENT)
public final class PatternUploadClient {
    private static WeakReference<PatternEncodingTermMenu> cachedMenu = new WeakReference<>(null);
    private static List<ProviderEntry> cachedProviders = List.of();

    private PatternUploadClient() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!PatternUploadCompat.useFallback()
                || !(event.getScreen() instanceof PatternEncodingTermScreen<?> screen)) {
            return;
        }
        if (cachedMenu.get() != screen.getMenu()) {
            cachedMenu = new WeakReference<>(screen.getMenu());
            cachedProviders = List.of();
        }
        refresh(screen.getMenu());
        var bounds = new Rect2i(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize());
        var anchor = screen.getStyle().getWidget("encodePattern").resolve(bounds);
        var button = new IconButton(ignored -> {
            if (ClientHelper.isShiftDown()) {
                SFNetwork.sendToServer(new PatternUploadRequest(
                        screen.getMenu().containerId, PatternUploadRequest.Action.RETURN_LAST, 0));
            } else {
                var minecraft = Minecraft.getInstance();
                // Like AE2 sub-screens, preserve the open server container while
                // showing a picker; removing the terminal would close its menu.
                minecraft.screen = null;
                minecraft.setScreen(new PatternProviderScreen(screen));
            }
        }) {
            @Override
            protected Icon getIcon() {
                return Icon.ARROW_UP;
            }

            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                var label = Component.translatable(ClientHelper.isShiftDown()
                        ? "superflatcore.pattern_upload.return_last" : "superflatcore.pattern_upload.title");
                setMessage(label);
                // AE2 reads IconButton's ITooltip. Do not also register a
                // vanilla Tooltip: that renders a second box over the first.
                // Scale only the visual; the hitbox matches the 12-pixel button.
                RenderSystem.disableDepthTest();
                RenderSystem.enableBlend();
                graphics.pose().pushPose();
                graphics.pose().translate(getX(), getY(), 0);
                graphics.pose().scale(0.75F, 0.75F, 1);
                Icon.TOOLBAR_BUTTON_BACKGROUND.getBlitter().dest(0, 0).blit(graphics);
                getIcon().getBlitter().dest(0, 0).blit(graphics);
                graphics.pose().popPose();
                RenderSystem.enableDepthTest();
            }

            @Override
            public Rect2i getTooltipArea() {
                return new Rect2i(getX(), getY(), getWidth(), getHeight());
            }
        };
        button.setX(anchor.getX() - 13);
        button.setY(anchor.getY());
        button.setWidth(12);
        button.setHeight(12);
        event.addListener(button);
    }

    public static void receive(PatternProvidersPacket packet) {
        var player = ClientHelper.player().orElse(null);
        if (!PatternUploadCompat.useFallback() || player == null
                || !(player.containerMenu instanceof PatternEncodingTermMenu menu)
                || menu.containerId != packet.menuId()) return;
        cachedMenu = new WeakReference<>(menu);
        cachedProviders = packet.providers();
        if (Minecraft.getInstance().screen instanceof PatternProviderScreen screen
                && screen.menuId() == packet.menuId()) {
            screen.updateProviders(packet.providers());
        }
    }

    public static void refresh(PatternEncodingTermMenu menu) {
        SFNetwork.sendToServer(new PatternUploadRequest(menu.containerId, PatternUploadRequest.Action.LIST, 0));
    }

    public static void encode(PatternEncodingTermMenu menu) {
        if (!PatternUploadCompat.useFallback()) return;
        var category = PatternRecipeContext.get(menu);
        ProviderEntry unique = null;
        boolean shift = ClientHelper.isShiftDown();
        if (!shift && PatternUploadSettings.get().autoUpload()
                && category != null && cachedMenu.get() == menu) {
            unique = PatternUploadRules.uniqueMatch(cachedProviders, category.search(),
                    entry -> entry.name().getString(), entry -> Component.Serializer.toJson(entry.name()));
        }
        SFNetwork.sendToServer(new EncodeAndUploadPacket(menu.containerId, shift,
                unique == null ? "" : Component.Serializer.toJson(unique.name())));
        if (unique != null) PatternRecipeContext.consume(menu);
        refresh(menu);
    }
}
